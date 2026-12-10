package com.tibagni.logviewer.bugreport.section.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import javax.swing.SwingUtilities
import javax.swing.table.TableRowSorter

class VitalsRowFilterTests {
  @Test
  fun dashboardFilterMatchesValuesAndRestoresRows() {
    SwingUtilities.invokeAndWait {
      val model = PropTableModel(
        arrayOf(arrayOf("MemTotal", "1024 kB"), arrayOf("MemFree", "256 kB"), arrayOf("Literal", "a.b")),
        arrayOf("Metric", "Value")
      )
      val sorter = TableRowSorter(model)
      assertEquals(3, sorter.viewRowCount)
      sorter.rowFilter = vitalsRowFilter("memfree")
      assertEquals(1, sorter.viewRowCount)
      assertEquals("MemFree", model.getValueAt(sorter.convertRowIndexToModel(0), 0))
      sorter.rowFilter = vitalsRowFilter("256")
      assertEquals(1, sorter.viewRowCount)
      sorter.rowFilter = vitalsRowFilter(".")
      assertEquals(1, sorter.viewRowCount)
      assertEquals("Literal", model.getValueAt(sorter.convertRowIndexToModel(0), 0))
      sorter.rowFilter = vitalsRowFilter("missing")
      assertEquals(0, sorter.viewRowCount)
      sorter.rowFilter = vitalsRowFilter("")
      assertEquals(3, sorter.viewRowCount)
    }
  }

  @Test
  fun sameFilterCanBeAppliedToDashboardAndSummary() {
    SwingUtilities.invokeAndWait {
      val columns = arrayOf("Metric", "Value")
      val dashboard = TableRowSorter(PropTableModel(
        arrayOf(arrayOf("MemFree", "256 kB"), arrayOf("MemTotal", "1024 kB")), columns
      ))
      val summary = TableRowSorter(PropTableModel(
        arrayOf(arrayOf("Free", "256 kB"), arrayOf("Total", "1024 kB")), columns
      ))
      val filter = vitalsRowFilter("256")
      dashboard.rowFilter = filter
      summary.rowFilter = filter
      assertEquals(1, dashboard.viewRowCount)
      assertEquals(1, summary.viewRowCount)
      dashboard.rowFilter = vitalsRowFilter("")
      summary.rowFilter = vitalsRowFilter("")
      assertEquals(2, dashboard.viewRowCount)
      assertEquals(2, summary.viewRowCount)
    }
  }
}
