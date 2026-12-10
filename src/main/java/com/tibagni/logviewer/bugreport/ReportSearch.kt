package com.tibagni.logviewer.bugreport

import com.tibagni.logviewer.bugreport.section.RawDumpstateSection
import java.util.TreeSet

internal data class ReportSearchResult(val section: RawDumpstateSection?, val offset: Int, val line: Int, val preview: String)

internal class ReportSearchMatches(
  private val text: String,
  private val sections: List<RawDumpstateSection>,
  private val entries: IntArray
) {
  val size: Int get() = entries.size / 5

  operator fun get(index: Int): ReportSearchResult {
    val i = index * 5
    val start = entries[i]
    val end = entries[i + 1]
    val previewStart = maxOf(start, entries[i + 4] - 100)
    val previewEnd = minOf(end, previewStart + 300)
    return ReportSearchResult(
      sections.getOrNull(entries[i + 2]), start, entries[i + 3],
      (if (previewStart > start) "..." else "") + text.substring(previewStart, previewEnd) +
        if (previewEnd < end) "..." else ""
    )
  }
}

internal object ReportSearch {
  private data class Event(val offset: Int, val index: Int, val start: Boolean)

  fun find(report: BugReport, query: String, cancelled: () -> Boolean = { false }): ReportSearchMatches {
    val sections = report.sections.filterIsInstance<RawDumpstateSection>()
      .filter { it.startOffset >= 0 && it.endOffset <= report.rawText.length && it.endOffset > it.startOffset }
    val events = sections.flatMapIndexed { index, section ->
      listOf(Event(section.startOffset, index, true), Event(section.endOffset, index, false))
    }.sortedWith(compareBy<Event> { it.offset }.thenBy { it.start })
    val active = TreeSet<Int>(compareBy<Int> { sections[it].startOffset }.thenBy { it })
    var eventIndex = 0
    var ranges = IntArray(4096)
    var size = 0
    var start = 0
    var line = 1
    val text = report.rawText
    if (query.isEmpty()) return ReportSearchMatches(text, sections, IntArray(0))
    while (start < text.length && !cancelled()) {
      while (eventIndex < events.size && events[eventIndex].offset <= start) {
        val event = events[eventIndex++]
        if (event.start) active.add(event.index) else active.remove(event.index)
      }
      var end = start
      while (end < text.length && text[end] != '\n') {
        if ((end and 0x3fff) == 0 && cancelled()) return ReportSearchMatches(text, sections, IntArray(0))
        end++
      }
      val contentEnd = if (end > start && text[end - 1] == '\r') end - 1 else end
      var match = start
      while (match + query.length <= contentEnd) {
        if ((match and 0x3fff) == 0 && cancelled()) return ReportSearchMatches(text, sections, IntArray(0))
        if (text.regionMatches(match, query, 0, query.length, ignoreCase = true)) break
        match++
      }
      if (match + query.length <= contentEnd) {
        if (size + 5 > ranges.size) ranges = ranges.copyOf(ranges.size * 2)
        ranges[size++] = start
        ranges[size++] = contentEnd
        ranges[size++] = if (active.isEmpty()) -1 else active.last()
        ranges[size++] = line
        ranges[size++] = match
      }
      start = end + 1
      line++
    }
    return ReportSearchMatches(text, sections, ranges.copyOf(size))
  }
}
