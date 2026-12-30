package com.example.core.question

import com.example.core.common.ArabicNormalizer
import com.example.core.model.QuestionDefinition

enum class EvaluationStatus {
    CORRECT,
    INCORRECT,
    PARTIAL,
}

sealed interface QuestionResponse {
    data object Empty : QuestionResponse
    data class SingleOption(val optionId: String) : QuestionResponse
    data class MultipleOptions(val optionIds: Set<String>) : QuestionResponse
    data class TextAnswer(val text: String) : QuestionResponse
    data class MatchingAnswer(val pairMap: Map<String, String>) : QuestionResponse // left -> right
    data class OrderedList(val items: List<String>) : QuestionResponse
    data class WordBankAnswer(val selectedWords: List<String>) : QuestionResponse
    data class CategorizedAnswer(val itemToCategory: Map<String, String>) : QuestionResponse
    data class SelfAssessment(val knewIt: Boolean, val userNote: String = "") : QuestionResponse

    fun summaryString(): String = when (this) {
        Empty -> ""
        is SingleOption -> optionId
        is MultipleOptions -> optionIds.joinToString(",")
        is TextAnswer -> text
        is MatchingAnswer -> pairMap.entries.joinToString(" | ") { "${it.key}↔${it.value}" }
        is OrderedList -> items.joinToString(" ← ")
        is WordBankAnswer -> selectedWords.joinToString(" ")
        is CategorizedAnswer -> itemToCategory.entries.joinToString(" | ") { "${it.key}:${it.value}" }
        is SelfAssessment -> if (knewIt) "تذكّرتها" else "أحتاج مراجعتها"
    }
}

data class EvaluationResult(
    val status: EvaluationStatus,
    val score: Float, // 0f..1f
    val message: String,
    val explanation: String,
    val correctCount: Int = 0,
    val totalCount: Int = 1,
)

/**
 * Strictly decoupled evaluator registry.
 * Renderer collects QuestionResponse -> Evaluator computes EvaluationResult independently.
 */
object QuestionEvaluatorRegistry {

    fun evaluate(question: QuestionDefinition, response: QuestionResponse): EvaluationResult {
        val normalizedType = normalizeType(question.type)
        val rawResult = when {
            normalizedType == "multiple_choice" || question.evaluationMode == "multiSelect" || question.evaluationMode == "partialCredit" ->
                evaluateMultiSelect(question, response)
            normalizedType == "matching" ->
                evaluateMatching(question, response)
            normalizedType == "ordering" ->
                evaluateOrdering(question, response)
            normalizedType == "word_bank" || normalizedType == "drag_words" ->
                evaluateWordBank(question, response)
            normalizedType == "categorization" ->
                evaluateCategorization(question, response)
            normalizedType == "fill_blank" || normalizedType == "short_answer" || question.evaluationMode == "normalizedText" || question.evaluationMode == "multipleAcceptedAnswers" ->
                evaluateText(question, response)
            normalizedType == "flashcard" || normalizedType == "recall" ->
                evaluateSelfAssess(question, response)
            else ->
                evaluateExactMatch(question, response)
        }
        return rawResult
    }

    fun normalizeType(type: String): String = when (type) {
        "singleChoice", "word_to_meaning", "meaning_to_word" -> "single_choice"
        "multipleChoice" -> "multiple_choice"
        "trueFalse" -> "true_false"
        "pair_matching" -> "matching"
        "fillBlank" -> "fill_blank"
        "flashcard_reveal", "flashcard" -> "flashcard"
        "wordBank" -> "word_bank"
        "drag_the_words" -> "drag_words"
        "shortAnswer" -> "short_answer"
        "audioChoice" -> "audio_choice"
        else -> type
    }

    private fun evaluateExactMatch(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val selected = (r as? QuestionResponse.SingleOption)?.optionId ?: ""
        val correctIds = buildSet {
            if (q.correctAnswer.isNotBlank()) add(q.correctAnswer)
            addAll(q.options.filter { it.isCorrect }.map { it.id })
        }
        val ok = selected.isNotEmpty() && selected in correctIds
        val correctLabel = q.options.firstOrNull { it.id in correctIds }?.text ?: q.correctAnswer
        return EvaluationResult(
            status = if (ok) EvaluationStatus.CORRECT else EvaluationStatus.INCORRECT,
            score = if (ok) 1f else 0f,
            message = if (ok) {
                q.feedbackCorrect.ifBlank { "أحسنت، إجابة موفّقة!" }
            } else {
                q.feedbackIncorrect.ifBlank { "ليس بعد — الإجابة الصحيحة: $correctLabel" }
            },
            explanation = q.explanation,
            correctCount = if (ok) 1 else 0,
            totalCount = 1,
        )
    }

    private fun evaluateMultiSelect(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val selected = (r as? QuestionResponse.MultipleOptions)?.optionIds ?: emptySet()
        val expected = q.answerKeys.toSet().ifEmpty {
            q.options.filter { it.isCorrect }.map { it.id }.toSet()
        }
        if (expected.isEmpty()) {
            return EvaluationResult(EvaluationStatus.CORRECT, 1f, q.feedbackCorrect, q.explanation)
        }
        val hits = selected.intersect(expected).size
        val wrongPicks = (selected - expected).size
        return when {
            hits == expected.size && wrongPicks == 0 -> EvaluationResult(
                status = EvaluationStatus.CORRECT,
                score = 1f,
                message = q.feedbackCorrect.ifBlank { "ممتاز، اخترت جميع الإجابات الصحيحة!" },
                explanation = q.explanation,
                correctCount = hits,
                totalCount = expected.size,
            )
            hits > 0 -> {
                val partialScore = ((hits - wrongPicks * 0.5f) / expected.size).coerceIn(0.1f, 0.9f)
                EvaluationResult(
                    status = EvaluationStatus.PARTIAL,
                    score = partialScore,
                    message = q.feedbackPartial.ifBlank {
                        "إجابة جزئية: أصبت في $hits من ${expected.size}."
                    },
                    explanation = q.explanation,
                    correctCount = hits,
                    totalCount = expected.size,
                )
            }
            else -> EvaluationResult(
                status = EvaluationStatus.INCORRECT,
                score = 0f,
                message = q.feedbackIncorrect.ifBlank { "لم تصب الإجابات الصحيحة هذه المرة." },
                explanation = q.explanation,
                correctCount = 0,
                totalCount = expected.size,
            )
        }
    }

    private fun evaluateMatching(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val pairs = (r as? QuestionResponse.MatchingAnswer)?.pairMap ?: emptyMap()
        val total = q.matchingPairs.size.coerceAtLeast(1)
        val correct = q.matchingPairs.count { p -> pairs[p.left] == p.right }
        val ratio = correct.toFloat() / total.toFloat()
        return when {
            correct == q.matchingPairs.size -> EvaluationResult(
                status = EvaluationStatus.CORRECT,
                score = 1f,
                message = q.feedbackCorrect.ifBlank { "رائع! جميع المطابقات صحيحة." },
                explanation = q.explanation,
                correctCount = correct,
                totalCount = total,
            )
            correct > 0 -> EvaluationResult(
                status = EvaluationStatus.PARTIAL,
                score = ratio,
                message = q.feedbackPartial.ifBlank { "أصبت في $correct من $total مطابقات." },
                explanation = q.explanation,
                correctCount = correct,
                totalCount = total,
            )
            else -> EvaluationResult(
                status = EvaluationStatus.INCORRECT,
                score = 0f,
                message = q.feedbackIncorrect.ifBlank { "حاول مراجعة معاني الكلمات والمطابقة مجدداً." },
                explanation = q.explanation,
                correctCount = 0,
                totalCount = total,
            )
        }
    }

    private fun evaluateOrdering(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val userOrder = (r as? QuestionResponse.OrderedList)?.items ?: emptyList()
        val expected = q.orderingItems
        val total = expected.size.coerceAtLeast(1)
        val correctPositions = expected.indices.count { i ->
            userOrder.getOrNull(i) == expected[i]
        }
        val ratio = correctPositions.toFloat() / total.toFloat()
        return when {
            userOrder == expected -> EvaluationResult(
                status = EvaluationStatus.CORRECT,
                score = 1f,
                message = q.feedbackCorrect.ifBlank { "ترتيب صحيح ومتقن!" },
                explanation = q.explanation,
                correctCount = total,
                totalCount = total,
            )
            correctPositions > 0 -> EvaluationResult(
                status = EvaluationStatus.PARTIAL,
                score = ratio,
                message = q.feedbackPartial.ifBlank { "رتّبت $correctPositions من $total عناصر في موضعها الصحيح." },
                explanation = q.explanation,
                correctCount = correctPositions,
                totalCount = total,
            )
            else -> EvaluationResult(
                status = EvaluationStatus.INCORRECT,
                score = 0f,
                message = q.feedbackIncorrect.ifBlank { "راجع تسلسل المعاني والآيات." },
                explanation = q.explanation,
                correctCount = 0,
                totalCount = total,
            )
        }
    }

    private fun evaluateWordBank(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val selected = (r as? QuestionResponse.WordBankAnswer)?.selectedWords ?: emptyList()
        val expected = q.blankAnswers.ifEmpty { q.acceptedValues }
        val total = expected.size.coerceAtLeast(1)
        val correct = expected.indices.count { idx ->
            val u = selected.getOrNull(idx) ?: return@count false
            ArabicNormalizer.normalize(u) == ArabicNormalizer.normalize(expected[idx])
        }
        val ratio = correct.toFloat() / total.toFloat()
        return when {
            correct == expected.size && expected.isNotEmpty() -> EvaluationResult(
                status = EvaluationStatus.CORRECT,
                score = 1f,
                message = q.feedbackCorrect.ifBlank { "أحسنت، اكتملت العبارة بدقة!" },
                explanation = q.explanation,
                correctCount = correct,
                totalCount = total,
            )
            correct > 0 -> EvaluationResult(
                status = EvaluationStatus.PARTIAL,
                score = ratio,
                message = q.feedbackPartial.ifBlank { "أصبت في $correct من $total فراغات." },
                explanation = q.explanation,
                correctCount = correct,
                totalCount = total,
            )
            else -> EvaluationResult(
                status = EvaluationStatus.INCORRECT,
                score = 0f,
                message = q.feedbackIncorrect.ifBlank {
                    "الإجابة الصحيحة: ${expected.joinToString(" ، ")}"
                },
                explanation = q.explanation,
                correctCount = 0,
                totalCount = total,
            )
        }
    }

    private fun evaluateCategorization(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val map = (r as? QuestionResponse.CategorizedAnswer)?.itemToCategory ?: emptyMap()
        val total = q.categoryItems.size.coerceAtLeast(1)
        val correct = q.categoryItems.count { item -> map[item.id] == item.category }
        val ratio = correct.toFloat() / total.toFloat()
        return when {
            correct == q.categoryItems.size && q.categoryItems.isNotEmpty() -> EvaluationResult(
                status = EvaluationStatus.CORRECT,
                score = 1f,
                message = q.feedbackCorrect.ifBlank { "تصنيف دقيق، بارك الله فيك!" },
                explanation = q.explanation,
                correctCount = correct,
                totalCount = total,
            )
            correct > 0 -> EvaluationResult(
                status = EvaluationStatus.PARTIAL,
                score = ratio,
                message = q.feedbackPartial.ifBlank { "صنّفت $correct من $total عناصر بشكل صحيح." },
                explanation = q.explanation,
                correctCount = correct,
                totalCount = total,
            )
            else -> EvaluationResult(
                status = EvaluationStatus.INCORRECT,
                score = 0f,
                message = q.feedbackIncorrect.ifBlank { "أعد النظر في تصنيف الكلمات والمعاني." },
                explanation = q.explanation,
                correctCount = 0,
                totalCount = total,
            )
        }
    }

    private fun evaluateText(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val userText = (r as? QuestionResponse.TextAnswer)?.text ?: ""
        val accepted = q.acceptedValues.ifEmpty {
            if (q.correctAnswer.isNotBlank()) listOf(q.correctAnswer) else emptyList()
        }
        val ok = ArabicNormalizer.matchesAny(userText, accepted)
        return EvaluationResult(
            status = if (ok) EvaluationStatus.CORRECT else EvaluationStatus.INCORRECT,
            score = if (ok) 1f else 0f,
            message = if (ok) {
                q.feedbackCorrect.ifBlank { "أحسنت، إجابة صحيحة!" }
            } else {
                q.feedbackIncorrect.ifBlank { "الإجابة الصحيحة: ${accepted.firstOrNull() ?: ""}" }
            },
            explanation = q.explanation,
            correctCount = if (ok) 1 else 0,
            totalCount = 1,
        )
    }

    private fun evaluateSelfAssess(q: QuestionDefinition, r: QuestionResponse): EvaluationResult {
        val self = r as? QuestionResponse.SelfAssessment
        val knew = self?.knewIt == true
        return EvaluationResult(
            status = if (knew) EvaluationStatus.CORRECT else EvaluationStatus.INCORRECT,
            score = if (knew) 1f else 0f,
            message = if (knew) {
                q.feedbackCorrect.ifBlank { "ممتاز، سيزداد ثبات هذه المفردة في المراجعة." }
            } else {
                q.feedbackIncorrect.ifBlank { "لا بأس، ستعود إليك هذه المفردة في مراجعتك القريبة." }
            },
            explanation = q.explanation,
            correctCount = if (knew) 1 else 0,
            totalCount = 1,
        )
    }
}
