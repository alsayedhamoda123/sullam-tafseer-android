package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.content.ContentPackParserAndValidator
import com.example.core.content.PackValidationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SullamPackRobolectricTest {

    @Test
    fun `built in juz amma vocab pack parses cleanly with 37 units`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = context.assets.open("content/course_juz_amma_vocab_level1.json").use { it.readBytes() }
        val result = ContentPackParserAndValidator.parsePackBytes(
            bytes = bytes,
            fileName = "course_juz_amma_vocab_level1.json",
            isBuiltIn = true,
        )
        assertTrue("Expected Juz Amma pack to parse without error: ${result.exceptionOrNull()}", result.isSuccess)
        val pack = result.getOrThrow()
        assertEquals(1, pack.courses.size)
        val totalUnits = pack.courses.first().units.size
        assertEquals("Expected 37 Surahs/units in Juz Amma pack", 37, totalUnits)
        val totalLessons = pack.courses.first().units.sumOf { it.lessons.size }
        assertTrue("Expected >= 100 lessons in Juz Amma pack, got $totalLessons", totalLessons >= 100)
        assertTrue("Expected extracted knowledge items from quran_word_focus", pack.knowledgeItems.isNotEmpty())
    }

    @Test
    fun `parser rejects unsupported schema version cleanly`() {
        val invalidJson = """
            {
              "schemaVersion": 99,
              "packId": "future-pack",
              "title": "حزمة مستقبلية",
              "courses": []
            }
        """.trimIndent()
        val result = ContentPackParserAndValidator.parsePackBytes(
            bytes = invalidJson.toByteArray(Charsets.UTF_8),
            fileName = "future.json",
        )
        assertTrue("Expected failure on unsupported schemaVersion", result.isFailure)
        assertTrue(result.exceptionOrNull() is PackValidationException)
    }

    @Test
    fun `parser tolerates unknown block type with warning instead of crashing`() {
        val futureBlockJson = """
            {
              "schemaVersion": 1,
              "packId": "warn-pack",
              "title": "حزمة باختبار توافق",
              "courses": [
                {
                  "id": "c1",
                  "title": "كورس تجريبي",
                  "units": [
                    {
                      "id": "u1",
                      "title": "وحدة",
                      "lessons": [
                        {
                          "id": "l1",
                          "title": "درس",
                          "pages": [
                            {
                              "id": "p1",
                              "type": "lesson",
                              "title": "صفحة",
                              "blocks": [
                                {
                                  "id": "b1",
                                  "order": 1,
                                  "type": "future_interactive_block"
                                }
                              ]
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val result = ContentPackParserAndValidator.parsePackBytes(
            bytes = futureBlockJson.toByteArray(Charsets.UTF_8),
            fileName = "warn.json",
        )
        assertTrue("Unknown block must not crash parser", result.isSuccess)
        val pack = result.getOrThrow()
        assertTrue("Expected warning for unknown block type", pack.warnings.isNotEmpty())
    }
}
