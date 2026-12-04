package com.tibagni.logviewer.bugreport.section.ui

import com.tibagni.logviewer.bugreport.section.VitalsSection
import org.junit.Assert.assertEquals
import org.junit.Test
import javax.swing.SwingUtilities

class VitalsSectionPanelTests {
  @Test
  fun dashboardFiltersAndRestoresRows() {
    SwingUtilities.invokeAndWait {
      val section = VitalsSection("Memory", VitalsSection.Kind.MEMORY, "raw", emptyList(),
        listOf("Metric", "Value"), listOf(listOf("MemTotal", "1024 kB"), listOf("MemFree", "256 kB")))
      val panel = VitalsSectionPanel(section)
      assertEquals(2, panel.table.rowCount)
      panel.onSearch("256")
      assertEquals(1, panel.table.rowCount)
      panel.onSearch("")
      assertEquals(2, panel.table.rowCount)
    }
  }
}
