package com.tibagni.logviewer.bugreport.section.ui

import com.tibagni.logviewer.stringView
import org.junit.Assert.*
import org.junit.Test

class RawLineIndexTests {
  @Test
  fun indexesAndFiltersLinesWithoutCopyingSection() {
    val source = "prefixAlpha\r\n\nbeta Needle\nfinalSuffix"
    val text = source.stringView(6, source.length - 6)
    val all = RawLineTableModel(text, RawLineIndex.find(text, ""))
    assertEquals(4, all.rowCount)
    assertEquals("Alpha", all.getValueAt(0, 0))
    assertEquals("", all.getValueAt(1, 0))
    assertEquals("final", all.getValueAt(3, 0))
    val matches = RawLineTableModel(text, RawLineIndex.find(text, "nEEdle"))
    assertEquals(1, matches.rowCount)
    assertEquals("beta Needle", matches.getValueAt(0, 0))
    assertEquals(0, RawLineIndex.find(text, "not found").size)
    assertEquals(0, RawLineIndex.find(text, "", { true }).size)
  }

  @Test
  fun handlesEmptyAndTrailingLines() {
    assertArrayEquals(intArrayOf(), RawLineIndex.find("", ""))
    val text = "first\n\nlast\n"
    val model = RawLineTableModel(text, RawLineIndex.find(text, ""))
    assertEquals(3, model.rowCount)
    assertEquals("", model.getValueAt(1, 0))
    assertEquals("last", model.getValueAt(2, 0))
    assertEquals(0, RawLineIndex.find(text, "first\n").size)
  }

  @Test
  fun indexesMoreLinesThanTheInitialCapacity() {
    val text = (0 until 600).joinToString("\n") { "line $it" }
    val model = RawLineTableModel(text, RawLineIndex.find(text, ""))
    assertEquals(600, model.rowCount)
    assertEquals("line 599", model.getValueAt(599, 0))
  }

  @Test
  fun cancelsDuringLongLineScan() {
    var checks = 0
    val ranges = RawLineIndex.find("a".repeat(50_000), "") { ++checks == 3 }
    assertArrayEquals(intArrayOf(), ranges)
    assertEquals(3, checks)
  }
}
