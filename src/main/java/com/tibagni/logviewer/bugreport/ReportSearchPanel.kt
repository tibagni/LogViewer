package com.tibagni.logviewer.bugreport

import com.tibagni.logviewer.i18n.I18n
import com.tibagni.logviewer.view.HintTextField
import java.awt.BorderLayout
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.AbstractListModel
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.ListSelectionModel

internal class ReportSearchPanel(
  private val searchRequested: (String) -> Unit,
  private val openResult: (ReportSearchResult) -> Unit
) : JPanel(BorderLayout()), ReportSearchView {
  private val queryField = HintTextField(I18n.get(I18n.BUGREPORT_SEARCH_REPORT))
  private val searchButton = JButton(I18n.get(I18n.BUGREPORT_SEARCH_BUTTON))
  private val results = JList<String>()
  private val status = JLabel(I18n.get(I18n.BUGREPORT_SEARCH_NO_REPORT))
  private var matches: ReportSearchMatches? = null

  init {
    val controls = JPanel(BorderLayout())
    controls.add(queryField, BorderLayout.CENTER)
    controls.add(searchButton, BorderLayout.EAST)
    add(controls, BorderLayout.NORTH)
    results.selectionMode = ListSelectionModel.SINGLE_SELECTION
    results.addListSelectionListener {
      if (!it.valueIsAdjusting && results.selectedIndex >= 0) {
        matches?.let { current -> openResult(current[results.selectedIndex]) }
      }
    }
    results.addMouseListener(object : MouseAdapter() {
      override fun mouseClicked(e: MouseEvent) {
        val index = results.locationToIndex(e.point)
        if (e.clickCount == 2 && index >= 0 && results.getCellBounds(index, index).contains(e.point)) {
          matches?.let { openResult(it[index]) }
        }
      }
    })
    results.addKeyListener(object : KeyAdapter() {
      override fun keyPressed(e: KeyEvent) {
        if (e.keyCode == KeyEvent.VK_ENTER && results.selectedIndex >= 0) {
          matches?.let { openResult(it[results.selectedIndex]) }
          e.consume()
        }
      }
    })
    add(JScrollPane(results), BorderLayout.CENTER)
    add(status, BorderLayout.SOUTH)
    searchButton.addActionListener { searchRequested(queryField.text) }
    queryField.addActionListener { searchRequested(queryField.text) }
    setReportAvailable(false)
  }

  fun setReportAvailable(available: Boolean) {
    matches = null
    results.setListData(emptyArray())
    queryField.text = ""
    queryField.isEnabled = available
    searchButton.isEnabled = available
    status.text = I18n.get(if (!available) I18n.BUGREPORT_SEARCH_NO_REPORT else I18n.BUGREPORT_SEARCH_INSTRUCTION)
  }

  private fun clearResults() {
    matches = null
    results.setListData(emptyArray())
  }

  override fun showSearchInstruction() {
    clearResults()
    status.text = I18n.get(I18n.BUGREPORT_SEARCH_INSTRUCTION)
  }

  override fun showSearchLoading() {
    clearResults()
    status.text = I18n.get(I18n.COMMON_LOADING)
  }

  override fun showSearchResults(matches: ReportSearchMatches) {
    this.matches = matches
    results.model = object : AbstractListModel<String>() {
      override fun getSize(): Int = matches.size
      override fun getElementAt(index: Int): String {
        val result = matches[index]
        return "${result.section?.sectionName ?: ""} [${result.line}] ${result.preview}"
      }
    }
    status.text = I18n.format(I18n.BUGREPORT_SEARCH_RESULTS, matches.size)
  }

  override fun showSearchError(message: String?) {
    status.text = "${I18n.get(I18n.COMMON_ERROR)}: $message"
  }
}
