package com.tibagni.logviewer.bugreport.parser

import com.tibagni.logviewer.bugreport.section.SystemPropertiesSection
import com.tibagni.logviewer.bugreport.section.VitalsSection
import org.junit.Assert.*
import org.junit.Test

class VitalsSectionParserTests {
  @Test
  fun memoryEndsAtNextSectionAndPreservesRawText() {
    val text = "------ MEMORY INFO (/proc/meminfo) ------\r\n" +
      "MemTotal: 1024 kB\r\nMemFree: 256 kB\r\nunrecognized\r\n" +
      "------ CPU INFO (top) ------\r\nnot memory\r\n"
    val section = VitalsSectionParser(VitalsSection.Kind.MEMORY).parse("", text)!!
    assertEquals(listOf(listOf("MemTotal", "1024 kB"), listOf("MemFree", "256 kB")), section.rows)
    assertTrue(section.rawText.toString().contains("unrecognized"))
    assertFalse(section.rawText.toString().contains("not memory"))
  }

  @Test
  fun cpuParsesTopColumnsAndKeepsUnknownLines() {
    val text = "------ CPU INFO (top) ------\nThreads: 2 total\n" +
      " PID TID USER PR NI[%CPU]S VIRT RES PCY CMD NAME\n" +
      " 42 43 system 20 0 12.5 R 1G 20M fg main system_server\nother line\n"
    val section = VitalsSectionParser(VitalsSection.Kind.CPU).parse("", text)!!
    assertEquals(listOf("PID", "TID", "USER", "PR", "NI", "%CPU", "S", "VIRT", "RES", "PCY", "CMD", "NAME"), section.columns)
    assertEquals("12.5", section.rows.single()[5])
    assertTrue(section.rawText.toString().contains("other line"))
    assertEquals("Threads: 2 total", section.summary.single().second)
  }

  @Test
  fun kernelHandlesLogcatDmesgAndUnrecognizedLines() {
    val text = "------ KERNEL LOG (dmesg) ------\n" +
      "12-02 11:34:45.123 root 1 1 W tag: warning\n[  1.234] booted\nunknown\n" +
      "------ 0.1s was the duration of 'KERNEL LOG' ------\n"
    val section = VitalsSectionParser(VitalsSection.Kind.KERNEL).parse("", text)!!
    assertEquals(listOf("12-02 11:34:45.123", "W", "tag: warning"), section.rows[0].take(3))
    assertEquals(listOf("1.234", "", "booted"), section.rows[1].take(3))
    assertEquals("unknown", section.rows[2][2])
    assertEquals(3, section.rows.size)
  }

  @Test
  fun missingSectionsAndPropertiesWithColonAndEmptyValues() {
    assertNull(VitalsSectionParser(VitalsSection.Kind.CPU).parse("", "no section"))
    val text = "------ SYSTEM PROPERTIES (getprop) ------\n[empty]: []\n[url]: [a:b:c]\n"
    val section = SystemPropertiesSectionParser().parse("", text) as SystemPropertiesSection
    assertEquals("[]", section.configs["[empty]"])
    assertEquals("[a:b:c]", section.configs["[url]"])
  }
}
