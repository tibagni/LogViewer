package com.tibagni.logviewer.bugreport.parser

import com.tibagni.logviewer.bugreport.section.SectionNames
import com.tibagni.logviewer.bugreport.section.VitalsSection

class VitalsSectionParser(private val kind: VitalsSection.Kind) : BugReportSectionParser {
  override val name: String = when (kind) {
    VitalsSection.Kind.MEMORY -> SectionNames.MEMORY
    VitalsSection.Kind.CPU -> SectionNames.CPU
    VitalsSection.Kind.KERNEL -> SectionNames.KERNEL
  }

  override fun parse(bugreportPath: String, bugReportText: String): VitalsSection? {
    val header = when (kind) {
      VitalsSection.Kind.MEMORY -> "MEMORY INFO"
      VitalsSection.Kind.CPU -> "CPU INFO"
      VitalsSection.Kind.KERNEL -> "KERNEL LOG"
    }
    val raw = DumpstateSectionReader.read(bugReportText, header) ?: return null
    val lines = raw.lineSequence()
    return when (kind) {
      VitalsSection.Kind.MEMORY -> {
        val entries = lines.mapNotNull {
          val match = Regex("^\\s*([^:]+):\\s*(.*?)\\s*$").matchEntire(it) ?: return@mapNotNull null
          match.groupValues[1].trim() to match.groupValues[2]
        }.toList()
        VitalsSection(name, kind, raw, emptyList(), listOf("Metric", "Value"),
          entries.map { listOf(it.first, it.second) })
      }
      VitalsSection.Kind.CPU -> parseCpu(raw)
      VitalsSection.Kind.KERNEL -> {
        val logcat = Regex("^(\\d\\d-\\d\\d\\s+\\d\\d:\\d\\d:\\d\\d\\.\\d+)\\s+\\S+\\s+\\d+\\s+\\d+\\s+([VDIWEF])\\s+(.*)$")
        val dmesg = Regex("^\\[\\s*([\\d.]+)]\\s*(.*)$")
        val rows = lines.filter { it.isNotBlank() }.map { line ->
          val log = logcat.matchEntire(line)
          val kernel = if (log == null) dmesg.matchEntire(line) else null
          when {
            log != null -> listOf(log.groupValues[1], log.groupValues[2], log.groupValues[3], line)
            kernel != null -> listOf(kernel.groupValues[1], "", kernel.groupValues[2], line)
            else -> listOf("", "", line, line)
          }
        }.toList()
        VitalsSection(name, kind, raw, listOf("Lines" to rows.size.toString()),
          listOf("Time", "Level", "Message", "Original"), rows)
      }
    }
  }

  private fun parseCpu(raw: CharSequence): VitalsSection {
    val lines = raw.lineSequence().toList()
    val headerIndex = lines.indexOfFirst { Regex("^\\s*PID\\s+").containsMatchIn(it) }
    val summary = (if (headerIndex >= 0) lines.take(headerIndex) else lines)
      .filter { it.isNotBlank() }.map { "CPU" to it.trim() }
    if (headerIndex < 0) return VitalsSection(name, kind, raw, summary, emptyList(), emptyList())
    val columns = lines[headerIndex].replace("[", " ").replace("]", " ")
      .trim().split(Regex("\\s+"))
    val rows = lines.drop(headerIndex + 1).mapNotNull { line ->
      val fields = line.trim().split(Regex("\\s+"), limit = columns.size)
      if (fields.size == columns.size && fields.first().toIntOrNull() != null) fields else null
    }
    return VitalsSection(name, kind, raw, summary, columns, rows)
  }
}
