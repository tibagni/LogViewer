package com.tibagni.logviewer.bugreport.section

class VitalsSection(
  sectionName: String,
  val kind: Kind,
  val rawText: CharSequence,
  val summary: List<Pair<String, String>>,
  val columns: List<String>,
  val rows: List<List<String>>
) : BugReportSection(sectionName) {
  enum class Kind { MEMORY, CPU, KERNEL }
}
