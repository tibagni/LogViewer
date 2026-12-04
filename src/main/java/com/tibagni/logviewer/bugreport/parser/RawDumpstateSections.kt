package com.tibagni.logviewer.bugreport.parser

import com.tibagni.logviewer.bugreport.section.RawDumpstateSection
import com.tibagni.logviewer.stringView

internal object RawDumpstateSections {
  fun read(text: String, existingNames: Set<String>): List<RawDumpstateSection> {
    val spans = mutableListOf<Span>()
    var sectionStart = 0
    var sectionName = "Report header"
    var serviceStart = -1
    var serviceName = ""

    fun add(name: String, start: Int, end: Int) {
      if (start >= end) return
      spans.add(Span(name, start, end))
    }

    var start = 0
    while (start < text.length) {
      val newline = text.indexOf('\n', start).let { if (it < 0) text.length else it }
      val end = if (newline > start && text[newline - 1] == '\r') newline - 1 else newline
      val isHeader = end - start >= 14 &&
        text.startsWith("------ ", start) && text.regionMatches(end - 7, " ------", 0, 7)
      val isService = text.startsWith("DUMP OF SERVICE ", start) && end > start && text[end - 1] == ':'
      if (isHeader) {
        val title = text.substring(start + 7, end - 7)
        if (!DURATION.matches(title)) {
          if (serviceStart >= 0) add(serviceName, serviceStart, start)
          add(sectionName, sectionStart, start)
          sectionName = title
          sectionStart = start
          serviceStart = -1
        }
      } else if (isService) {
        if (serviceStart >= 0) add(serviceName, serviceStart, start)
        serviceName = text.substring(start, end)
        serviceStart = start
      }
      start = if (newline == text.length) text.length else newline + 1
    }
    if (serviceStart >= 0) add(serviceName, serviceStart, text.length)
    add(sectionName, sectionStart, text.length)
    val names = existingNames.toMutableSet()
    return spans.sortedBy { it.start }.map { span ->
      val base = "Raw: ${span.name}"
      var unique = base
      var number = 2
      while (!names.add(unique)) unique = "$base (${number++})"
      RawDumpstateSection(unique, text.stringView(span.start, span.end), span.start, span.end)
    }
  }

  private data class Span(val name: String, val start: Int, val end: Int)
  private val DURATION = Regex("[0-9.]+s was the duration of '.*'")
}
