package com.tibagni.logviewer.bugreport.parser

import com.tibagni.logviewer.ProgressReporter
import com.tibagni.logviewer.bugreport.section.RawDumpstateSection
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito.mock

class RawDumpstateSectionsTests {
  @Test
  fun readsHeadersServicesDurationsAndRepeatedSections() {
    val text = "Bugreport format version: 2.0\r\n" +
      "------ DUMPSYS CRITICAL (/system/bin/dumpsys) ------\r\n" +
      "DUMP OF SERVICE activity:\r\nfirst\r\n" +
      "DUMP OF SERVICE activity:\r\nsecond\r\n" +
      "------ 1.156s was the duration of 'DUMPSYS CRITICAL' ------\r\n" +
      "------ OTHER ------\r\nlast"
    val sections = RawDumpstateSections.read(text, setOf("Raw: OTHER"))
    assertEquals(
      listOf("Raw: Report header", "Raw: DUMPSYS CRITICAL (/system/bin/dumpsys)",
        "Raw: DUMP OF SERVICE activity:", "Raw: DUMP OF SERVICE activity: (2)", "Raw: OTHER (2)"),
      sections.map { it.sectionName }
    )
    assertTrue(sections[1].text.toString().contains("first\r\n"))
    assertTrue(sections[1].text.toString().contains("second\r\n"))
    assertFalse(sections[2].text.toString().contains("second"))
    assertTrue(sections[3].text.toString().contains("was the duration"))
    assertTrue(sections.last().text.toString().endsWith("last"))
  }

  @Test
  fun parserIncludesRawTextWithoutRecognizedHeaders() {
    val report = BugReportParserImpl(emptyList())
      .parseBugReport("path", "header\nunrecognized content", mock(ProgressReporter::class.java))
    val raw = report.sections.single() as RawDumpstateSection
    assertEquals("header\nunrecognized content", raw.text.toString())
  }

  @Test
  fun repeatedHeadersKeepDistinctContents() {
    val text = "------ SAME ------\none\n------ SAME ------\ntwo"
    val sections = RawDumpstateSections.read(text, emptySet())
    assertEquals(listOf("Raw: SAME", "Raw: SAME (2)"), sections.map { it.sectionName })
    assertTrue(sections[0].text.toString().endsWith("one\n"))
    assertTrue(sections[1].text.toString().endsWith("two"))
    assertTrue(RawDumpstateSections.read("", emptySet()).isEmpty())
  }
}
