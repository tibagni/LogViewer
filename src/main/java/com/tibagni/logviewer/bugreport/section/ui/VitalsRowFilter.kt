package com.tibagni.logviewer.bugreport.section.ui

import java.util.regex.Pattern
import javax.swing.RowFilter

internal fun vitalsRowFilter(query: String): RowFilter<PropTableModel, Int>? =
  if (query.isEmpty()) null else RowFilter.regexFilter("(?i)" + Pattern.quote(query))
