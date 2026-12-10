package com.tibagni.logviewer.bugreport.section

class RawDumpstateSection(
  sectionName: String,
  val text: CharSequence,
  val startOffset: Int = -1,
  val endOffset: Int = -1
) : BugReportSection(sectionName)
