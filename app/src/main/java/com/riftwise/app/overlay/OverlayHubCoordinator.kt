package com.riftwise.app.overlay

import com.riftwise.app.data.model.OverlayHubTab
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

enum class LiveCaptureConsumer {
  MAIN_ACTIVITY,
  OVERLAY_HUB,
}

data class OverlayHubUiState(
  val isServiceRunning: Boolean = false,
  val isExpanded: Boolean = false,
  val isHiddenToNotification: Boolean = false,
  val isBubbleQuickMenuOpen: Boolean = false,
  val isHiddenForCleanCapture: Boolean = false,
  val activeTab: OverlayHubTab = OverlayHubTab.SCAN,
  val isTuningDrawerOpen: Boolean = false,
  val statusMessage: String? = null,
)

interface OverlayVisibilityDelegate {
  fun setHiddenForCleanCapture(hidden: Boolean, onFrameCleared: () -> Unit)

  fun revealAfterCleanCapture(openTab: OverlayHubTab?)
}

/**
 * Coordinates Floating Bubble / Corner Card Overlay lifecycle, curated 3-tab routing, single-owner
 * Live Coach frame consumption, and countdown Zero-Occlusion capture hiding/restoration.
 */
class OverlayHubCoordinator {
  private val _state = MutableStateFlow(OverlayHubUiState())
  val state: StateFlow<OverlayHubUiState> = _state.asStateFlow()

  private val _liveConsumer = MutableStateFlow(LiveCaptureConsumer.MAIN_ACTIVITY)
  val liveConsumer: StateFlow<LiveCaptureConsumer> = _liveConsumer.asStateFlow()

  @Volatile private var visibilityDelegate: OverlayVisibilityDelegate? = null
  @Volatile private var wasExpandedBeforeCapture: Boolean = false

  fun attachServiceDelegate(delegate: OverlayVisibilityDelegate?) {
    visibilityDelegate = delegate
  }

  fun setServiceRunning(running: Boolean) {
    _state.update {
      it.copy(
        isServiceRunning = running,
        isExpanded = if (running) it.isExpanded else false,
        isHiddenToNotification = if (running) it.isHiddenToNotification else false,
        isBubbleQuickMenuOpen = if (running) it.isBubbleQuickMenuOpen else false,
        isHiddenForCleanCapture = false,
        isTuningDrawerOpen = if (running) it.isTuningDrawerOpen else false,
      )
    }
    if (!running) {
      _liveConsumer.value = LiveCaptureConsumer.MAIN_ACTIVITY
    }
  }

  fun setExpanded(expanded: Boolean, tab: OverlayHubTab? = null) {
    _state.update {
      it.copy(
        isExpanded = expanded,
        isHiddenToNotification = if (expanded) false else it.isHiddenToNotification,
        isBubbleQuickMenuOpen = if (expanded) false else it.isBubbleQuickMenuOpen,
        isTuningDrawerOpen = if (!expanded) false else it.isTuningDrawerOpen,
        activeTab = tab ?: it.activeTab,
      )
    }
  }

  /**
   * Hides the Bubble and Hub windows from screen while keeping OverlayHubService and its
   * Notification alive in the background.
   */
  fun hideToNotification() {
    _state.update { current ->
      if (!current.isServiceRunning) return@update current
      current.copy(
        isHiddenToNotification = true,
        isExpanded = false,
        isBubbleQuickMenuOpen = false,
        isTuningDrawerOpen = false,
      )
    }
  }

  /**
   * Restores the Bubble (or expanded Hub) from Notification tap or main app action.
   */
  fun restoreBubbleFromNotification(expand: Boolean = false, tab: OverlayHubTab? = null) {
    _state.update { current ->
      current.copy(
        isHiddenToNotification = false,
        isExpanded = expand,
        isBubbleQuickMenuOpen = false,
        isTuningDrawerOpen = if (!expand) false else current.isTuningDrawerOpen,
        activeTab = tab ?: current.activeTab,
      )
    }
  }

  /**
   * Automatically wakes the Bubble back onto screen when new Draft/Scan or Coach results arrive
   * while OverlayHubService is running in the background.
   */
  fun wakeBubbleForNewResult(tab: OverlayHubTab? = null, expandCard: Boolean = false) {
    _state.update { current ->
      if (!current.isServiceRunning) return@update current
      current.copy(
        isHiddenToNotification = false,
        isExpanded = if (expandCard) true else current.isExpanded,
        isBubbleQuickMenuOpen = false,
        activeTab = tab ?: current.activeTab,
      )
    }
  }

  fun selectTab(tab: OverlayHubTab) {
    _state.update {
      it.copy(
        activeTab = tab,
        isTuningDrawerOpen = false,
      )
    }
  }

  fun setTuningDrawerOpen(open: Boolean) {
    _state.update { it.copy(isTuningDrawerOpen = open) }
  }

  fun setBubbleQuickMenuOpen(open: Boolean) {
    _state.update { it.copy(isBubbleQuickMenuOpen = open) }
  }

  fun setStatusMessage(message: String?) {
    _state.update { it.copy(statusMessage = message) }
  }

  fun setLiveConsumer(consumer: LiveCaptureConsumer) {
    _liveConsumer.value = consumer
  }

  /**
   * Hides both Bubble and Corner Card prior to MediaProjection grabbing the framebuffer so the
   * app never screenshots or occludes its own target Wild Rift screen.
   */
  suspend fun hideForCleanCapture() {
    wasExpandedBeforeCapture = _state.value.isExpanded
    _state.update {
      it.copy(
        isHiddenForCleanCapture = true,
        isBubbleQuickMenuOpen = false,
        isTuningDrawerOpen = false,
      )
    }
    val delegate = visibilityDelegate
    if (delegate != null) {
      val ack = CompletableDeferred<Unit>()
      delegate.setHiddenForCleanCapture(true) { ack.complete(Unit) }
      withTimeoutOrNull(220L) { ack.await() }
    }
  }

  /**
   * Restores Bubble / Corner Card visibility after MediaProjection acquires its frame, opening
   * the scan or AI Coach tab automatically on completion.
   */
  fun restoreAfterCleanCapture(revealTab: OverlayHubTab? = null) {
    val shouldRevealTab =
      if (wasExpandedBeforeCapture || revealTab != null) revealTab ?: _state.value.activeTab else null
    _state.update {
      it.copy(
        isHiddenForCleanCapture = false,
        isHiddenToNotification = false,
        isExpanded = shouldRevealTab != null || wasExpandedBeforeCapture,
        activeTab = shouldRevealTab ?: it.activeTab,
      )
    }
    visibilityDelegate?.revealAfterCleanCapture(shouldRevealTab)
  }
}
