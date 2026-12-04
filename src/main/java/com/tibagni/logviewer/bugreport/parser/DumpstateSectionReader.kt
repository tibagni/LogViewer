package com.tibagni.logviewer.bugreport.parser

import com.tibagni.logviewer.stringView

internal object DumpstateSectionReader {
  private val boundary = Regex("(?m)^------ .+ ------\\r?$")

  fun read(text: String, name: String): CharSequence? {
    val header = Regex("(?m)^------ ${Regex.escape(name)}(?: \\([^\\r\\n]*\\))? ------\\r?$")
      .find(text) ?: return null
    val start = if (header.range.last + 1 < text.length && text[header.range.last + 1] == '\n') {
      header.range.last + 2
    } else {
      header.range.last + 1
    }
    val end = boundary.find(text, start)?.range?.first ?: text.length
    return text.stringView(start, end)
  }
}
