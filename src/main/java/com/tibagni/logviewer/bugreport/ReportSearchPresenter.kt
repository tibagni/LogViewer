package com.tibagni.logviewer.bugreport

import com.tibagni.logviewer.logger.Logger
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicLong
import javax.swing.SwingUtilities

internal interface ReportSearchView {
  fun showSearchInstruction()
  fun showSearchLoading()
  fun showSearchResults(matches: ReportSearchMatches)
  fun showSearchError(message: String?)
}

internal class ReportSearchPresenter(
  private val view: ReportSearchView,
  private val repository: BugReportRepository,
  private val executor: ExecutorService = Executors.newSingleThreadExecutor(),
  private val uiExecutor: Executor = Executor { SwingUtilities.invokeLater(it) }
) {
  private val generation = AtomicLong()
  private var task: Future<*>? = null

  fun search(query: String) {
    cancel()
    val report = repository.bugReport
    if (report == null || query.isEmpty()) {
      view.showSearchInstruction()
      return
    }
    val current = generation.get()
    view.showSearchLoading()
    task = executor.submit {
      try {
        val matches = ReportSearch.find(report, query) {
          Thread.currentThread().isInterrupted || generation.get() != current
        }
        uiExecutor.execute {
          if (generation.get() == current) view.showSearchResults(matches)
        }
      } catch (e: Exception) {
        Logger.error("Failed to search bugreport", e)
        uiExecutor.execute {
          if (generation.get() == current) view.showSearchError(e.message)
        }
      }
    }
  }

  fun cancel() {
    generation.incrementAndGet()
    task?.cancel(true)
    task = null
  }

  fun finish() {
    cancel()
    executor.shutdownNow()
  }
}
