package com.example

import com.example.core.common.ArabicNormalizer
import com.example.core.model.CategorizationItem
import com.example.core.model.MatchingPair
import com.example.core.model.QuestionDefinition
import com.example.core.model.QuestionOption
import com.example.core.question.EvaluationStatus
import com.example.core.question.QuestionEvaluatorRegistry
import com.example.core.question.QuestionResponse
import com.example.core.designsystem.theme.ThemePalettes
import com.example.core.review.FsrsReviewScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SullamCoreUnitTest {

    @Test
    fun `arabic normalizer strips diacritics unifies hamza and ta marbuta`() {
        val raw = "إِنَّمَا الصَّلَاةُ هُدًى وَرَحْمَةٌ"
        val normalized = ArabicNormalizer.normalize(raw)
        assertEquals("انما الصلاه هدي ورحمه", normalized)
    }

    @Test
    fun `arabic normalizer matches accepted answers tolerantly`() {
        assertTrue(ArabicNormalizer.matchesAny("المالك", listOf("الملك", "المالك")))
        assertTrue(ArabicNormalizer.matchesAny("هِدَايَه", listOf("هداية")))
        assertTrue(ArabicNormalizer.matchesAny("الصّراطُ", listOf("الصراط")))
        assertFalse(ArabicNormalizer.matchesAny("الليل", listOf("الضحى")))
    }

    @Test
    fun `evaluator grades single choice and true false accurately`() {
        val q = QuestionDefinition(
            id = "q1",
            type = "single_choice",
            prompt = "معنى الصمد",
            options = listOf(
                QuestionOption("a", "السيد المقصود في الحوائج", isCorrect = true),
                QuestionOption("b", "الممتنع عن السفر", isCorrect = false),
            ),
            correctAnswer = "a",
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(q, QuestionResponse.SingleOption("a")).status,
        )
        assertEquals(
            EvaluationStatus.INCORRECT,
            QuestionEvaluatorRegistry.evaluate(q, QuestionResponse.SingleOption("b")).status,
        )
    }

    @Test
    fun `evaluator supports partial credit for multi select matching ordering and categorization`() {
        val multi = QuestionDefinition(
            id = "q2",
            type = "multiple_choice",
            prompt = "اختر",
            evaluationMode = "partialCredit",
            answerKeys = listOf("a", "b"),
            options = listOf(
                QuestionOption("a", "1", true),
                QuestionOption("b", "2", true),
                QuestionOption("c", "3", false),
            ),
        )
        val multiPartial = QuestionEvaluatorRegistry.evaluate(multi, QuestionResponse.MultipleOptions(setOf("a")))
        assertEquals(EvaluationStatus.PARTIAL, multiPartial.status)
        assertTrue(multiPartial.score in 0.1f..0.9f)

        val matching = QuestionDefinition(
            id = "q3",
            type = "matching",
            prompt = "طابق",
            matchingPairs = listOf(
                MatchingPair("m1", "الضحى", "وقت ارتفاع الشمس"),
                MatchingPair("m2", "سجى", "سكن وهدأ"),
            ),
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(
                matching,
                QuestionResponse.MatchingAnswer(mapOf("الضحى" to "وقت ارتفاع الشمس", "سجى" to "سكن وهدأ")),
            ).status,
        )
        assertEquals(
            EvaluationStatus.PARTIAL,
            QuestionEvaluatorRegistry.evaluate(
                matching,
                QuestionResponse.MatchingAnswer(mapOf("الضحى" to "وقت ارتفاع الشمس", "سجى" to "خطأ")),
            ).status,
        )

        val ordering = QuestionDefinition(
            id = "q4",
            type = "ordering",
            prompt = "رتب",
            orderingItems = listOf("الأولى", "الثانية", "الثالثة"),
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(
                ordering,
                QuestionResponse.OrderedList(listOf("الأولى", "الثانية", "الثالثة")),
            ).status,
        )
        assertEquals(
            EvaluationStatus.PARTIAL,
            QuestionEvaluatorRegistry.evaluate(
                ordering,
                QuestionResponse.OrderedList(listOf("الأولى", "الثالثة", "الثانية")),
            ).status,
        )

        val cat = QuestionDefinition(
            id = "q5",
            type = "categorization",
            prompt = "صنف",
            categories = listOf("رحمة", "عدل"),
            categoryItems = listOf(
                CategorizationItem("i1", "الرحيم", "رحمة"),
                CategorizationItem("i2", "يوم الدين", "عدل"),
            ),
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(
                cat,
                QuestionResponse.CategorizedAnswer(mapOf("i1" to "رحمة", "i2" to "عدل")),
            ).status,
        )
    }

    @Test
    fun `evaluator handles word bank normalized text and self assess`() {
        val wb = QuestionDefinition(
            id = "q6",
            type = "word_bank",
            prompt = "أكمل",
            blankAnswers = listOf("الحمد", "لله"),
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(wb, QuestionResponse.WordBankAnswer(listOf("الحَمدُ", "لله"))).status,
        )

        val shortQ = QuestionDefinition(
            id = "q7",
            type = "short_answer",
            prompt = "اكتب",
            evaluationMode = "normalizedText",
            acceptedValues = listOf("إياك نعبد"),
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(shortQ, QuestionResponse.TextAnswer("اياك نعبد")).status,
        )

        val recall = QuestionDefinition(
            id = "q8",
            type = "recall",
            prompt = "تذكر",
        )
        assertEquals(
            EvaluationStatus.CORRECT,
            QuestionEvaluatorRegistry.evaluate(recall, QuestionResponse.SelfAssessment(knewIt = true)).status,
        )
        assertEquals(
            EvaluationStatus.INCORRECT,
            QuestionEvaluatorRegistry.evaluate(recall, QuestionResponse.SelfAssessment(knewIt = false)).status,
        )
    }

    @Test
    fun `fsrs scheduler increases intervals for good and easy and resets on again`() {
        val now = 1_700_000_000_000L
        val firstGood = FsrsReviewScheduler.schedule(null, FsrsReviewScheduler.Rating.GOOD, now)
        val firstEasy = FsrsReviewScheduler.schedule(null, FsrsReviewScheduler.Rating.EASY, now)
        val firstAgain = FsrsReviewScheduler.schedule(null, FsrsReviewScheduler.Rating.AGAIN, now)

        assertTrue(firstEasy.intervalDays > firstGood.intervalDays)
        assertEquals(0, firstAgain.intervalDays)
        assertEquals(1, firstAgain.nextState.lapses)

        val secondGood = FsrsReviewScheduler.schedule(firstGood.nextState, FsrsReviewScheduler.Rating.GOOD, now)
        assertTrue(secondGood.nextState.stability > firstGood.nextState.stability)
        assertTrue(secondGood.intervalDays > firstGood.intervalDays)

        val relapsed = FsrsReviewScheduler.schedule(secondGood.nextState, FsrsReviewScheduler.Rating.AGAIN, now)
        assertEquals(0, relapsed.intervalDays)
        assertTrue(relapsed.nextState.stability < secondGood.nextState.stability)
        assertEquals(1, relapsed.nextState.lapses)

        val rNow = FsrsReviewScheduler.retrievability(firstGood.nextState.stability, 0.0)
        val rLater = FsrsReviewScheduler.retrievability(firstGood.nextState.stability, 5.0)
        assertEquals(1.0, rNow, 0.001)
        assertTrue(rLater < rNow)
    }

    @Test
    fun `theme palettes include all 14 themes with burgundy mushaf pair`() {
        assertEquals(14, ThemePalettes.all.size)
        assertEquals(7, ThemePalettes.all.count { it.isDark })
        assertEquals(7, ThemePalettes.all.count { !it.isDark })
        assertTrue(ThemePalettes.all.any { it.id == "burgundy_mushaf" && !it.isDark })
        assertTrue(ThemePalettes.all.any { it.id == "burgundy_night" && it.isDark })
    }
}
