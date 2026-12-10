package com.tibagni.logviewer.bugreport.parser

import com.tibagni.logviewer.bugreport.section.BugReportSection
import com.tibagni.logviewer.bugreport.section.SystemPropertiesSection

class SystemPropertiesSectionParser : BugReportSectionParser {

  companion object {
    private val SYS_PROP_LINE_REGEX = Regex("^\\s*(\\[[^]]+]):\\s*(\\[.*])\\s*$")
  }

  override val name = "SystemProperties"
  override fun parse(bugreportPath: String, bugReportText: String): BugReportSection? {

    val sysPropSection = DumpstateSectionReader.read(bugReportText, "SYSTEM PROPERTIES") ?: return null

    return SystemPropertiesSection(sysPropSection.lineSequence()
      .mapNotNull { SYS_PROP_LINE_REGEX.matchEntire(it) }
      .associate { it.groupValues[1] to it.groupValues[2] })
  }
}