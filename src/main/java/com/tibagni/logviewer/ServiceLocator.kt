package com.tibagni.logviewer

import com.tibagni.logviewer.adb.AdbLogStreamer
import com.tibagni.logviewer.adb.AdbLogStreamerImpl
import com.tibagni.logviewer.adb.AdbManager
import com.tibagni.logviewer.adb.AdbManagerImpl
import com.tibagni.logviewer.adb.AdbTerminalLauncher
import com.tibagni.logviewer.bugreport.BugReportRepository
import com.tibagni.logviewer.bugreport.BugReportRepositoryImpl
import com.tibagni.logviewer.bugreport.parser.*
import com.tibagni.logviewer.bugreport.section.VitalsSection
import com.tibagni.logviewer.filter.FilterDuplicateUtils
import com.tibagni.logviewer.filter.FilterDuplicateUtilsImpl
import com.tibagni.logviewer.live.LiveLogsRepository
import com.tibagni.logviewer.live.LiveLogsRepositoryImpl
import com.tibagni.logviewer.preferences.LogViewerPreferences
import com.tibagni.logviewer.preferences.LogViewerPreferencesImpl
import com.tibagni.logviewer.shortcuts.ShortcutManager
import com.tibagni.logviewer.theme.LogViewerThemeManager

object ServiceLocator {
  val themeManager: LogViewerThemeManager = LogViewerThemeManager
  val logViewerPrefs: LogViewerPreferences = LogViewerPreferencesImpl
  val shortcutManager: ShortcutManager by lazy { ShortcutManager(logViewerPrefs) }
  val logsRepository: LogsRepository by lazy { LogsRepositoryImpl() }
  val myLogsRepository: MyLogsRepository by lazy {MyLogsRepositoryImpl()}
  val filtersRepository: FiltersRepository by lazy { FiltersRepositoryImpl() }
  val filterDuplicateUtils: FilterDuplicateUtils by lazy { FilterDuplicateUtilsImpl() }
  val adbTerminalLauncher: AdbTerminalLauncher by lazy { AdbTerminalLauncher.create() }
  val adbManager: AdbManager by lazy { AdbManagerImpl() }
  val adbLogStreamer: AdbLogStreamer by lazy { AdbLogStreamerImpl() }
  val liveLogsRepository: LiveLogsRepository by lazy {
    LiveLogsRepositoryImpl()
  }
  val bugReportRepository: BugReportRepository by lazy {
    BugReportRepositoryImpl(
      BugReportParserImpl(
        listOf(
          BugreportInfoSectionParser(),
          SystemPropertiesSectionParser(),
          VitalsSectionParser(VitalsSection.Kind.MEMORY),
          VitalsSectionParser(VitalsSection.Kind.CPU),
          VitalsSectionParser(VitalsSection.Kind.KERNEL),
          ApplicationPackagesSectionParser(),
          SystemHiddenPackagesSectionParser(),
          CarrierConfigSectionParser(),
          SubscriptionsSectionParser(),
          PlainTextContentParser()
        )
      )
    )
  }
}