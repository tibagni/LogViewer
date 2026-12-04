package com.tibagni.logviewer.bugreport.section.ui

import com.tibagni.logviewer.bugreport.section.VitalsSection
import com.tibagni.logviewer.i18n.I18n
import com.tibagni.logviewer.util.layout.GBConstraintsBuilder
import java.awt.BorderLayout
import java.awt.GridBagConstraints
import javax.swing.*
import javax.swing.table.TableRowSorter
import java.util.regex.Pattern

class VitalsSectionPanel(private val section: VitalsSection) : SectionPanel(section.sectionName, true) {
  internal val table = JTable()
  internal val summaryTable = JTable()
  private val tabs = JTabbedPane()
  private val rawArea = JTextArea()
  private val rowSorter: TableRowSorter<PropTableModel>
  private var summarySorter: TableRowSorter<PropTableModel>? = null
  private var query = ""
  private var rawLoaded = false

  init {
    val model = PropTableModel(
      section.rows.map { it.toTypedArray() }.toTypedArray(),
      section.columns.toTypedArray()
    )
    table.model = model
    rowSorter = TableRowSorter(model)
    table.rowSorter = rowSorter
    table.autoResizeMode = JTable.AUTO_RESIZE_OFF
    table.fillsViewportHeight = true

    val dashboard = JPanel(BorderLayout())
    if (section.summary.isNotEmpty()) {
      val summaryModel = PropTableModel(
        section.summary.map { arrayOf(it.first, it.second) }.toTypedArray(),
        arrayOf(I18n.get(I18n.BUGREPORT_METRIC), I18n.get(I18n.BUGREPORT_VALUE))
      )
      summaryTable.model = summaryModel
      summarySorter = TableRowSorter(summaryModel)
      summaryTable.rowSorter = summarySorter
      val summaryScroll = JScrollPane(summaryTable)
      summaryScroll.preferredSize = java.awt.Dimension(400, minOf(160, (section.summary.size + 1) * 24))
      dashboard.add(summaryScroll, BorderLayout.NORTH)
    }
    dashboard.add(JScrollPane(table), BorderLayout.CENTER)
    tabs.addTab(I18n.get(I18n.BUGREPORT_DASHBOARD), dashboard)
    rawArea.isEditable = false
    rawArea.font = java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, rawArea.font.size)
    tabs.addTab(I18n.get(I18n.BUGREPORT_RAW_SECTION), JScrollPane(rawArea))
    tabs.addChangeListener {
      if (tabs.selectedIndex == 1) updateRaw()
    }
    add(tabs, GBConstraintsBuilder().withGridx(1).withGridy(2)
      .withWeightx(1.0).withWeighty(1.0).withFill(GridBagConstraints.BOTH).build())
  }

  public override fun onSearch(searchText: String) {
    query = searchText
    rawLoaded = false
    val filter: RowFilter<PropTableModel, Int>? = if (query.isEmpty()) null else
      RowFilter.regexFilter("(?i)" + Pattern.quote(query))
    rowSorter.rowFilter = filter
    summarySorter?.rowFilter = filter
    if (tabs.selectedIndex == 1) updateRaw()
  }

  private fun updateRaw() {
    if (rawLoaded) return
    rawArea.text = if (query.isEmpty()) section.rawText.toString() else
      section.rawText.lineSequence().filter { it.contains(query, ignoreCase = true) }.joinToString("\n")
    rawArea.caretPosition = 0
    rawLoaded = true
  }
}
