package com.tibagni.logviewer.bugreport

import com.tibagni.logviewer.AsyncPresenter
import com.tibagni.logviewer.MainView
import com.tibagni.logviewer.MainViewTab
import com.tibagni.logviewer.ServiceLocator
import com.tibagni.logviewer.annotation.VisibleForTesting
import com.tibagni.logviewer.bugreport.section.EmptyBugReportSection
import com.tibagni.logviewer.bugreport.section.ui.SectionPanel
import com.tibagni.logviewer.bugreport.section.ui.SectionPanelFactory
import com.tibagni.logviewer.bugreport.section.ui.RawDumpstateSectionPanel
import com.tibagni.logviewer.i18n.I18n
import com.tibagni.logviewer.logger.Logger
import com.tibagni.logviewer.util.StringUtils
import com.tibagni.logviewer.util.layout.GBConstraintsBuilder
import com.tibagni.logviewer.util.scaling.UIScaleUtils
import com.tibagni.logviewer.view.CardBorderUtils
import com.tibagni.logviewer.view.CommonIcons
import com.tibagni.logviewer.view.FileDrop
import com.tibagni.logviewer.view.FlatButton
import com.tibagni.logviewer.view.HintTextField
import com.tibagni.logviewer.view.whenTextChanges
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GraphicsEnvironment
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.*
import javax.swing.border.EmptyBorder

interface BugReportView : MainViewTab {
  fun onBugReportLoaded(bugreportPath: String, bugreportText: String)
  fun onBugReportClosed()
}

interface BugReportPresenterView : AsyncPresenter.AsyncPresenterView {
  fun showBugReport(bugReport: BugReport)
  fun showErrorMessage(message: String?)
}

/**
 * Bugreport tab view showing a sidebar of parsed bugreport sections on the left
 * and detailed section panels on the right within a split pane.
 */
class BugReportViewImpl(private val mainView: MainView) : BugReportView, BugReportPresenterView {
  override val contentPane: JPanel = JPanel()

  override val tabTitle: String
    get() = I18n.get(I18n.MAIN_TAB_BUG_REPORT)

  override val tabIcon: Icon
    get() = CommonIcons.bugReportTabIcon(UIScaleUtils.dip(16))

  @VisibleForTesting
  internal lateinit var sectionsList: JList<String>
  @VisibleForTesting
  internal lateinit var sectionsListModel: DefaultListModel<String>
  @VisibleForTesting
  internal lateinit var mainSplitPane: JSplitPane
  @VisibleForTesting
  internal lateinit var sidebarPanel: JPanel
  @VisibleForTesting
  internal lateinit var sidebarHeaderLabel: JLabel
  private lateinit var sectionFilter: HintTextField
  private lateinit var reportSearchPanel: ReportSearchPanel
  private lateinit var reportSearchPresenter: ReportSearchPresenter

  private val sectionPanels = mutableMapOf<String, SectionPanel>()
  private var bugReport: BugReport? = null
  private var currentlySelectedSection: String? = null

  private val presenter: BugReportPresenter

  @VisibleForTesting
  internal val emptyPane = JPanel()
  private lateinit var emptyCard: JPanel
  private lateinit var emptyTitle: JLabel
  private lateinit var emptyHint: JLabel
  private lateinit var emptyOpenBtn: FlatButton

  init {
    buildUi()
    presenter = BugReportPresenterImpl(this, ServiceLocator.bugReportRepository)
    reportSearchPresenter = ReportSearchPresenter(
      reportSearchPanel,
      ServiceLocator.bugReportRepository,
      uiExecutor = { SwingUtilities.invokeLater(it) }
    )
    sectionsList.addListSelectionListener { onSectionSelected() }
    updateEmptyStateText()
  }

  /**
   * Updates empty state card presentation, headings, and open button visibility
   * depending on whether a bug report is loaded or if all sections are deselected.
   */
  private fun updateEmptyStateText() {
    if (!::emptyTitle.isInitialized) return
    if (bugReport == null) {
      emptyTitle.text = I18n.get(I18n.BUGREPORT_EMPTY_CARD_TITLE)
      emptyHint.text = StringUtils.wrapHtml(I18n.get(I18n.BUGREPORT_EMPTY_CARD_HINT))
      emptyOpenBtn.isVisible = true
    } else {
      emptyTitle.text = I18n.get(I18n.BUGREPORT_NO_SECTION_SELECTED)
      emptyHint.text = StringUtils.wrapHtml(I18n.get(I18n.BUGREPORT_SELECT_SECTION_HINT))
      emptyOpenBtn.isVisible = false
    }
    if (::emptyCard.isInitialized) {
      emptyCard.revalidate()
      emptyCard.repaint()
    }
  }

  override fun onBugReportLoaded(bugreportPath: String, bugreportText: String) {
    reportSearchPresenter.cancel()
    reportSearchPanel.setReportAvailable(false)
    presenter.loadBugReport(bugreportPath, bugreportText)
  }

  override fun onBugReportClosed() {
    presenter.closeBugReport()
    reportSearchPresenter.cancel()
    reportSearchPanel.setReportAvailable(false)
    sectionsListModel.clear()
    sectionPanels.clear()
    this.bugReport = null
    currentlySelectedSection = null
    updateEmptyStateText()
    mainSplitPane.rightComponent = emptyPane
  }

  override fun onThemeChanged() {
    // Force panels to be recreated since theme changed
    sectionPanels.clear()
    sidebarHeaderLabel.icon = CommonIcons.viewListIcon(UIScaleUtils.dip(16))
    sectionsList.cellRenderer = SectionListCellRenderer()
    if (::emptyCard.isInitialized) {
      emptyCard.border = CardBorderUtils.createCardBorder(
        insets = Insets(
          UIScaleUtils.dip(20),
          UIScaleUtils.dip(28),
          UIScaleUtils.dip(20),
          UIScaleUtils.dip(28)
        )
      )
      emptyHint.foreground = CardBorderUtils.resolveSecondaryLabelColor()
      emptyOpenBtn.updateUI()
    }
    contentPane.revalidate()
    contentPane.repaint()
  }

  override fun showBugReport(bugReport: BugReport) {
    sectionsList.clearSelection()
    sectionPanels.clear()
    currentlySelectedSection = null
    this.bugReport = bugReport
    reportSearchPresenter.cancel()
    reportSearchPanel.setReportAvailable(true)
    refreshSectionList()
  }

  private fun refreshSectionList() {
    val selectedName = sectionsList.selectedValue
    val names = bugReport?.sections?.map { it.sectionName }
      ?.filter { it.contains(sectionFilter.text, ignoreCase = true) } ?: emptyList()
    sectionsListModel.clear()
    names.forEach { sectionsListModel.addElement(it) }
    if (selectedName != null && selectedName in names) {
      sectionsList.setSelectedValue(selectedName, true)
    } else if (names.isNotEmpty()) {
      sectionsList.selectedIndex = 0
    }
  }

  @VisibleForTesting
  internal fun filterSections(query: String) {
    sectionFilter.text = query
  }

  private fun openSearchResult(result: ReportSearchResult) {
    val section = result.section ?: return
    if (sectionFilter.text.isNotEmpty()) sectionFilter.text = ""
    sectionsList.setSelectedValue(section.sectionName, true)
    (sectionPanels[section.sectionName] as? RawDumpstateSectionPanel)
      ?.openAtOffset(result.offset - section.startOffset)
  }

  override fun showStartLoading() = mainView.showStartLoading("BR")

  override fun showLoadingProgress(progress: Int, note: String?) =
    mainView.showLoadingProgress("BR", progress, note)

  override fun finishLoading() = mainView.finishLoading("BR")

  override fun requestFinish(doFinish: () -> Unit) {
    reportSearchPresenter.finish()
    presenter.finishing()
    doFinish()
  }

  private fun onSectionSelected() {
    val selected = sectionsList.selectedIndex

    if (selected < 0) {
      // If there is nothing selected on sections list, show empty pane
      currentlySelectedSection = null
      updateEmptyStateText()
      mainSplitPane.rightComponent = emptyPane
      return
    }

    val sectionName = sectionsListModel[selected]
    if (sectionName != currentlySelectedSection) {
      currentlySelectedSection = sectionName
      swapSectionPanel(sectionName)
    }
  }

  /**
   * Swaps the right component of [mainSplitPane] to the panel corresponding to
   * [sectionName], instantiating the [SectionPanel] lazily if needed.
   *
   * @param sectionName the name of the parsed bugreport section to display.
   */
  private fun swapSectionPanel(sectionName: String) {
    bugReport?.let {
      if (sectionName !in sectionPanels) {
        val section = it.sectionsMap[sectionName] ?: EmptyBugReportSection
        sectionPanels[sectionName] = SectionPanelFactory.createPanelFor(sectionName, section)
      }

      val dividerLocation = mainSplitPane.dividerLocation
      val isFirstSwap = (mainSplitPane.rightComponent == emptyPane)

      mainSplitPane.rightComponent = sectionPanels[sectionName]

      if (!isFirstSwap) {
        mainSplitPane.dividerLocation = dividerLocation
      }
    }
  }

  override fun showErrorMessage(message: String?) {
    JOptionPane.showMessageDialog(
      contentPane,
      message,
      I18n.get(I18n.COMMON_ERROR),
      JOptionPane.ERROR_MESSAGE
    )
  }

  private fun buildUi() {
    sectionsListModel = DefaultListModel()
    sectionsList = JList(sectionsListModel).apply {
      cellRenderer = SectionListCellRenderer()
      selectionMode = ListSelectionModel.SINGLE_SELECTION
    }

    val headerPanel = JPanel(BorderLayout()).apply {
      border = EmptyBorder(
        UIScaleUtils.dip(10),
        UIScaleUtils.dip(12),
        UIScaleUtils.dip(8),
        UIScaleUtils.dip(12)
      )
      sidebarHeaderLabel = JLabel(I18n.get(I18n.BUGREPORT_SECTIONS_TITLE)).apply {
        icon = CommonIcons.viewListIcon(UIScaleUtils.dip(16))
        iconTextGap = UIScaleUtils.dip(6)
        font = font.deriveFont(Font.BOLD, UIScaleUtils.dip(13).toFloat())
      }
      add(sidebarHeaderLabel, BorderLayout.WEST)
    }
    sectionFilter = HintTextField(I18n.get(I18n.BUGREPORT_SECTION_FILTER)).apply {
      whenTextChanges { refreshSectionList() }
    }
    val scrollPane = JScrollPane(sectionsList).apply {
      border = BorderFactory.createEmptyBorder()
      viewportBorder = null
      verticalScrollBar.unitIncrement = 16
    }

    val sectionsPane = JPanel(BorderLayout()).apply {
      add(sectionFilter, BorderLayout.NORTH)
      add(scrollPane, BorderLayout.CENTER)
    }
    reportSearchPanel = ReportSearchPanel({ reportSearchPresenter.search(it) }, ::openSearchResult)
    val sidebarTabs = JTabbedPane().apply {
      addTab(I18n.get(I18n.BUGREPORT_SECTIONS_TITLE), sectionsPane)
      addTab(I18n.get(I18n.BUGREPORT_SEARCH_REPORT), reportSearchPanel)
    }
    sidebarPanel = JPanel(BorderLayout()).apply {
      add(headerPanel, BorderLayout.NORTH)
      add(sidebarTabs, BorderLayout.CENTER)
      minimumSize = Dimension(UIScaleUtils.dip(180), UIScaleUtils.dip(150))
      preferredSize = Dimension(UIScaleUtils.dip(220), UIScaleUtils.dip(400))
    }

    contentPane.layout = GridBagLayout()
    mainSplitPane = JSplitPane().apply {
      dividerSize = UIScaleUtils.dip(5)
      isOneTouchExpandable = true
      resizeWeight = 0.15
    }

    contentPane.add(
      mainSplitPane,
      GBConstraintsBuilder()
        .withGridx(0)
        .withGridy(0)
        .withWeightx(1.0)
        .withWeighty(1.0)
        .withFill(GridBagConstraints.BOTH)
        .build()
    )

    emptyPane.layout = GridBagLayout()

    emptyTitle = JLabel(I18n.get(I18n.BUGREPORT_EMPTY_CARD_TITLE)).apply {
      font = font.deriveFont(Font.BOLD, UIScaleUtils.dip(15).toFloat())
      alignmentX = Component.CENTER_ALIGNMENT
      border = EmptyBorder(UIScaleUtils.dip(12), 0, UIScaleUtils.dip(6), 0)
    }

    emptyHint = JLabel(StringUtils.wrapHtml(I18n.get(I18n.BUGREPORT_EMPTY_CARD_HINT))).apply {
      foreground = CardBorderUtils.resolveSecondaryLabelColor()
      alignmentX = Component.CENTER_ALIGNMENT
    }

    emptyOpenBtn = FlatButton(I18n.get(I18n.BUGREPORT_EMPTY_CARD_BTN_OPEN)).apply {
      icon = CommonIcons.folderIcon(UIScaleUtils.dip(14))
      iconTextGap = UIScaleUtils.dip(6)
      cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
      alignmentX = Component.CENTER_ALIGNMENT
      addActionListener { mainView.openLogs() }
    }

    emptyCard = JPanel().apply {
      layout = BoxLayout(this, BoxLayout.Y_AXIS)
      isOpaque = false
      border = CardBorderUtils.createCardBorder(
        insets = Insets(
          UIScaleUtils.dip(20),
          UIScaleUtils.dip(28),
          UIScaleUtils.dip(20),
          UIScaleUtils.dip(28)
        )
      )

      val emptyIcon = JLabel(CommonIcons.bugReportTabIcon(UIScaleUtils.dip(48))).apply {
        alignmentX = Component.CENTER_ALIGNMENT
      }

      val btnPanel = JPanel(FlowLayout(FlowLayout.CENTER, 0, 0)).apply {
        isOpaque = false
        border = EmptyBorder(UIScaleUtils.dip(14), 0, 0, 0)
        alignmentX = Component.CENTER_ALIGNMENT
        add(emptyOpenBtn)
      }

      add(emptyIcon)
      add(emptyTitle)
      add(emptyHint)
      add(btnPanel as Component)
    }

    emptyPane.add(
      emptyCard,
      GBConstraintsBuilder()
        .withGridx(0)
        .withGridy(0)
        .withAnchor(GridBagConstraints.CENTER)
        .build()
    )

    if (!GraphicsEnvironment.isHeadless()) {
      FileDrop(Logger.getDebugStream(), emptyPane, true) { files ->
        mainView.loadLogs(files)
      }
      FileDrop(Logger.getDebugStream(), sidebarPanel, true) { files ->
        mainView.loadLogs(files)
      }
    }

    mainSplitPane.leftComponent = sidebarPanel
    mainSplitPane.rightComponent = emptyPane
  }
}

/**
 * Modern list cell renderer for bugreport sections with file document vector icons
 * and consistent spacing.
 */
private class SectionListCellRenderer : DefaultListCellRenderer() {
  private val fileIcon = CommonIcons.fileDocumentIcon(UIScaleUtils.dip(15))
  private val cellBorder = EmptyBorder(
    UIScaleUtils.dip(6),
    UIScaleUtils.dip(10),
    UIScaleUtils.dip(6),
    UIScaleUtils.dip(10)
  )

  override fun getListCellRendererComponent(
    list: JList<*>?,
    value: Any?,
    index: Int,
    isSelected: Boolean,
    cellHasFocus: Boolean
  ): Component {
    val component = super.getListCellRendererComponent(
      list,
      value,
      index,
      isSelected,
      cellHasFocus
    )
    if (component is JLabel) {
      component.icon = fileIcon
      component.border = cellBorder
    }
    return component
  }
}
