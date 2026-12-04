package com.tibagni.logviewer.bugreport.section.ui

import com.tibagni.logviewer.bugreport.section.RawDumpstateSection
import com.tibagni.logviewer.i18n.I18n
import com.tibagni.logviewer.logger.Logger
import com.tibagni.logviewer.util.layout.GBConstraintsBuilder
import java.awt.BorderLayout
import java.awt.Font
import java.awt.GridBagConstraints
import java.util.concurrent.ExecutionException
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTable
import javax.swing.SwingWorker
import javax.swing.table.AbstractTableModel

class RawDumpstateSectionPanel(private val section: RawDumpstateSection) :
  SectionPanel(section.sectionName, true) {
  internal val table = JTable()
  private val status = JLabel()
  private var worker: SwingWorker<IntArray, Unit>? = null
  private var targetOffset: Int? = null

  init {
    table.autoResizeMode = JTable.AUTO_RESIZE_OFF
    table.fillsViewportHeight = true
    table.font = Font(Font.MONOSPACED, Font.PLAIN, table.font.size)
    table.tableHeader = null
    val content = JPanel(BorderLayout())
    content.add(JScrollPane(table), BorderLayout.CENTER)
    content.add(status, BorderLayout.SOUTH)
    add(content, GBConstraintsBuilder().withGridx(1).withGridy(2)
      .withWeightx(1.0).withWeighty(1.0).withFill(GridBagConstraints.BOTH).build())
    onSearch("")
  }

  public override fun onSearch(searchText: String) {
    worker?.cancel(true)
    status.text = I18n.get(I18n.COMMON_LOADING)
    val next = object : SwingWorker<IntArray, Unit>() {
      override fun doInBackground(): IntArray =
        RawLineIndex.find(section.text, searchText) { isCancelled }

      override fun done() {
        if (isCancelled || worker !== this) return
        try {
          val ranges = get()
          table.model = RawLineTableModel(section.text, ranges)
          var longest = 0
          for (i in ranges.indices step 2) longest = maxOf(longest, ranges[i + 1] - ranges[i])
          val width = longest.toLong() * table.getFontMetrics(table.font).charWidth('W') * 2 + 20
          table.columnModel.getColumn(0).preferredWidth = width.coerceIn(1000, Int.MAX_VALUE.toLong()).toInt()
          targetOffset?.let { offset ->
            val row = (ranges.indices step 2).indexOfFirst { ranges[it] <= offset && offset <= ranges[it + 1] }
            if (row >= 0) {
              table.setRowSelectionInterval(row, row)
              table.scrollRectToVisible(table.getCellRect(row, 0, true))
            }
          }
          targetOffset = null
          status.text = ""
        } catch (e: ExecutionException) {
          Logger.error("Failed to display raw bugreport section", e.cause ?: e)
          status.text = "${I18n.get(I18n.COMMON_ERROR)}: ${e.cause?.message ?: e.message}"
        } catch (e: InterruptedException) {
          Thread.currentThread().interrupt()
          Logger.error("Interrupted while displaying raw bugreport section", e)
          status.text = "${I18n.get(I18n.COMMON_ERROR)}: ${e.message}"
        }

      }
    }
    worker = next
    next.execute()
  }

  fun openAtOffset(offset: Int) {
    setSearchTextSilently("")
    targetOffset = offset
    onSearch("")
  }

  override fun addNotify() {
    super.addNotify()
    if (worker?.isCancelled == true) onSearch(searchField?.text ?: "")
  }

  override fun removeNotify() {
    if (worker?.isDone == false) worker?.cancel(true)
    super.removeNotify()
  }
}

internal object RawLineIndex {
  fun find(text: CharSequence, query: String, cancelled: () -> Boolean = { false }): IntArray {
    var ranges = IntArray(1024)
    var count = 0
    var start = 0
    while (start < text.length && !cancelled()) {
      var end = start
      while (end < text.length && text[end] != '\n') {
        if ((end and 0x3fff) == 0 && cancelled()) return IntArray(0)
        end++
      }
      val contentEnd = if (end > start && text[end - 1] == '\r') end - 1 else end
      if (query.isEmpty() || contains(text, start, contentEnd, query)) {
        if (count + 2 > ranges.size) ranges = ranges.copyOf(ranges.size * 2)
        ranges[count++] = start
        ranges[count++] = contentEnd
      }
      start = end + 1
    }
    return ranges.copyOf(count)
  }

  private fun contains(text: CharSequence, start: Int, end: Int, query: String): Boolean {
    for (i in start..end - query.length) {
      var j = 0
      while (j < query.length && text[i + j].equals(query[j], ignoreCase = true)) j++
      if (j == query.length) return true
    }
    return false
  }
}

internal class RawLineTableModel(private val text: CharSequence, private val ranges: IntArray) : AbstractTableModel() {
  override fun getRowCount(): Int = ranges.size / 2
  override fun getColumnCount(): Int = 1
  override fun getValueAt(rowIndex: Int, columnIndex: Int): Any =
    text.subSequence(ranges[rowIndex * 2], ranges[rowIndex * 2 + 1]).toString()
}
