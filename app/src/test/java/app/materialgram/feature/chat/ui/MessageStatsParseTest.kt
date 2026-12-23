package app.materialgram.feature.chat.ui

import dev.g000sha256.tdl.dto.StatisticalGraphAsync
import dev.g000sha256.tdl.dto.StatisticalGraphData
import dev.g000sha256.tdl.dto.StatisticalGraphError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageStatsParseTest {
    @Test
    fun parsesColumnsAndNames() {
        val json = """
            {
              "columns": [
                ["x", 1000, 2000, 3000],
                ["views", 10, 20, 30],
                ["shares", 1, 2, 3]
              ],
              "names": {"views": "Views", "shares": "Shares"}
            }
        """.trimIndent()
        val series = parseStatisticalGraph(StatisticalGraphData(json, ""))
        assertEquals(2, series.size)
        assertEquals("Views", series[0].label)
        assertEquals(listOf(10.0, 20.0, 30.0), series[0].values)
        assertEquals(listOf(1000L, 2000L, 3000L), series[0].x)
        assertEquals("Shares", series[1].label)
        assertEquals(listOf(1.0, 2.0, 3.0), series[1].values)
    }

    @Test
    fun fallsBackToColumnLabelAndIndexes() {
        val json = """{"columns": [["views", 5, 7]]}"""
        val series = parseStatisticalGraph(StatisticalGraphData(json, ""))
        assertEquals(1, series.size)
        assertEquals("views", series[0].label)
        assertEquals(listOf(0L, 1L), series[0].x)
    }

    @Test
    fun ignoresAsyncErrorAndBrokenGraphs() {
        assertTrue(parseStatisticalGraph(StatisticalGraphAsync("token")).isEmpty())
        assertTrue(parseStatisticalGraph(StatisticalGraphError("boom")).isEmpty())
        assertTrue(parseStatisticalGraph(StatisticalGraphData("not json", "")).isEmpty())
        assertTrue(parseStatisticalGraph(StatisticalGraphData("{}", "")).isEmpty())
        assertTrue(parseStatisticalGraph(null).isEmpty())
    }
}
