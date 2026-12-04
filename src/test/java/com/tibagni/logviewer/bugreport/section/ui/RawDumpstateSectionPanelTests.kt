package com.tibagni.logviewer.bugreport.section.ui

import com.tibagni.logviewer.bugreport.section.RawDumpstateSection
import com.tibagni.logviewer.stringView
import org.junit.Assert.*
import org.junit.Test
import javax.swing.SwingUtilities

class RawDumpstateSectionPanelTests {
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
  fun panelLoadsAndSearchesRawLines() {
    lateinit var panel: RawDumpstateSectionPanel
    SwingUtilities.invokeAndWait {
      val section = RawDumpstateSection("Raw: Test", "first\nsecond match\nthird")
      panel = SectionPanelFactory.createPanelFor(section.sectionName, section) as RawDumpstateSectionPanel
    }
    waitForRows(panel, 3)
    SwingUtilities.invokeAndWait { panel.onSearch("MATCH") }
    waitForRows(panel, 1)
    SwingUtilities.invokeAndWait { assertEquals("second match", panel.table.getValueAt(0, 0)) }
  }

  private fun waitForRows(panel: RawDumpstateSectionPanel, expected: Int) {
    val deadline = System.nanoTime() + 5_000_000_000L
    var found = false
    while (!found && System.nanoTime() < deadline) {
      SwingUtilities.invokeAndWait { found = panel.table.rowCount == expected }
      if (!found) Thread.sleep(10)
    }
    assertTrue("Expected $expected rows", found)
  }
}
