package com.example

import com.example.data.analysis.PatternSyncEngine
import com.example.data.model.DrawColor
import com.example.data.model.DrawEntry
import com.example.data.model.GameMode
import com.example.data.model.SizePrediction
import com.example.data.network.WingoApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternEngineTest {

    @Test
    fun zigZagPatternDetected_andTargetsWithinRecommendedBand() {
        val sampleDigits = listOf(8, 2, 7, 1, 9, 3, 6, 0, 8, 4)
        val draws = sampleDigits.mapIndexed { idx, digit ->
            DrawEntry(
                issueNumber = (20261216100010510L - idx).toString(),
                digit = digit,
                colorLabel = DrawColor.fromDigit(digit),
                sizeLabel = SizePrediction.fromDigit(digit),
                gameMode = GameMode.WINGO_1M
            )
        }

        val report = PatternSyncEngine.analyze(draws, GameMode.WINGO_1M)
        assertNotNull(report)
        report!!
        assertTrue(report.zigZagDetected)
        assertEquals("20261216100010511", report.nextIssueNumber)
        assertEquals(2, report.targetDigits.size)
        val range = if (report.recommendedSize == SizePrediction.BIG) 5..9 else 0..4
        assertTrue(report.targetDigits.all { it in range })
    }

    @Test
    fun parseHistoryResponse_extractsWingoJsonCorrectly() {
        val mockApiJson = """
            {
              "code": 0,
              "msg": "Succeed",
              "data": {
                "list": [
                  {"issueNumber": "20261216100010512", "number": "7", "colour": "green"},
                  {"issueNumber": "20261216100010511", "number": "0", "colour": "red,violet"}
                ]
              }
            }
        """.trimIndent()

        val client = WingoApiClient()
        val parsed = client.parseHistoryResponse(mockApiJson, GameMode.WINGO_1M)
        assertEquals(2, parsed.size)
        assertEquals(7, parsed[0].digit)
        assertEquals(DrawColor.GREEN, parsed[0].colorLabel)
        assertEquals(SizePrediction.BIG, parsed[0].sizeLabel)
        assertEquals(0, parsed[1].digit)
        assertEquals(DrawColor.VIOLET, parsed[1].colorLabel)
        assertEquals(SizePrediction.SMALL, parsed[1].sizeLabel)
    }
}
