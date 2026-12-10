package com.tibagni.logviewer.bugreport

import com.tibagni.logviewer.ProgressReporter
import com.tibagni.logviewer.bugreport.parser.BugReportParserImpl
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito.mock
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.Executor
import org.mockito.Mockito.`when`

class ReportSearchTests {
  private val text = "Bugreport format version: 2.0\r\n" +
    "------ DUMPSYS ------\r\n" +
    "parent NEEDLE\r\n" +
    "DUMP OF SERVICE activity:\r\n" +
    "first needle\r\n" +
    "DUMP OF SERVICE activity:\r\n" +
    "second NEEDLE\r\n" +
    "------ OTHER ------\r\n" +
    "last needle"

  private fun report(): BugReport = BugReportParserImpl(emptyList())
    .parseBugReport("report", text, mock(ProgressReporter::class.java))

  @Test
  fun findsEachLineOnceAndChoosesMostSpecificSection() {
    val matches = ReportSearch.find(report(), "needle")
    assertEquals(4, matches.size)
    assertEquals(listOf(3, 5, 7, 9), (0 until matches.size).map { matches[it].line })
    assertEquals(
      listOf("Raw: DUMPSYS", "Raw: DUMP OF SERVICE activity:",
        "Raw: DUMP OF SERVICE activity: (2)", "Raw: OTHER"),
      (0 until matches.size).map { matches[it].section?.sectionName }
    )
    assertEquals("first needle", matches[1].preview)
    assertEquals("first needle", text.substring(matches[1].offset).substringBefore('\r'))
    assertEquals(0, ReportSearch.find(report(), "").size)
    assertEquals(0, ReportSearch.find(report(), "needle") { true }.size)
  }

  @Test
  fun previewShowsMatchesLateInLongLines() {
    val longText = "------ DATA ------\n" + "x".repeat(1000) + "needle" + "z".repeat(500)
    val report = BugReportParserImpl(emptyList())
      .parseBugReport("report", longText, mock(ProgressReporter::class.java))
    val match = ReportSearch.find(report, "needle")[0]
    assertTrue(match.preview.contains("needle"))
    assertTrue(match.preview.startsWith("..."))
    assertTrue(match.preview.endsWith("..."))
  }

  @Test
  fun presenterSearchesAndIgnoresResultsAfterCancellation() {
    val repository = mock(BugReportRepository::class.java)
    val report = report()
    `when`(repository.bugReport).thenReturn(report)
    val queued = java.util.concurrent.LinkedBlockingQueue<Runnable>()
    val executor = Executors.newSingleThreadExecutor()
    var results = -1
    val view = object : ReportSearchView {
      override fun showSearchInstruction() {}
      override fun showSearchLoading() {}
      override fun showSearchResults(matches: ReportSearchMatches) { results = matches.size }
      override fun showSearchError(message: String?) { fail(message) }
    }
    val presenter = ReportSearchPresenter(view, repository, executor, Executor { queued.put(it) })
    try {
      presenter.search("needle")
      val first = queued.poll(5, TimeUnit.SECONDS)
      assertNotNull(first)
      presenter.cancel()
      first.run()
      assertEquals(-1, results)
      presenter.search("needle")
      val second = queued.poll(5, TimeUnit.SECONDS)
      assertNotNull(second)
      second.run()
      assertEquals(4, results)
    } finally {
      presenter.finish()
    }
  }
}
