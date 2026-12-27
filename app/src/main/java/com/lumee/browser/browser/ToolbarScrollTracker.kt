package com.lumee.browser.browser

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Pure scroll-direction & hysteresis state machine for auto-hiding browser toolbars.
 *
 * - Always keeps toolbars visible when `scrollY <= topZonePx`.
 * - Ignores sub-threshold micro-movements (`abs(delta) < minDeltaPx`).
 * - Requires deliberate downward scroll (`hideThresholdPx`) before hiding, and deliberate
 *   upward scroll (`showThresholdPx`) before showing, preventing flicker and oscillation.
 */
class ToolbarScrollStateMachine(
    private val topZonePx: Int,
    private val hideThresholdPx: Int,
    private val showThresholdPx: Int,
    private val minDeltaPx: Int
) {
    private var lastScrollY: Int = 0
    private var accumulatedDelta: Int = 0
    private var hasSeenScroll: Boolean = false

    var isToolbarVisible: Boolean = true
        private set

    fun onScrollChanged(scrollY: Int): Boolean {
        val clampedY = scrollY.coerceAtLeast(0)
        if (!hasSeenScroll) {
            hasSeenScroll = true
            lastScrollY = clampedY
            if (clampedY <= topZonePx) {
                isToolbarVisible = true
                accumulatedDelta = 0
            }
            return isToolbarVisible
        }

        if (clampedY <= topZonePx) {
            lastScrollY = clampedY
            accumulatedDelta = 0
            isToolbarVisible = true
            return true
        }

        val delta = clampedY - lastScrollY
        lastScrollY = clampedY

        if (abs(delta) < minDeltaPx) {
            return isToolbarVisible
        }

        if (delta > 0) {
            if (accumulatedDelta < 0) accumulatedDelta = 0
            accumulatedDelta += delta
            if (accumulatedDelta >= hideThresholdPx && clampedY > hideThresholdPx) {
                isToolbarVisible = false
                accumulatedDelta = 0
            }
        } else {
            if (accumulatedDelta > 0) accumulatedDelta = 0
            accumulatedDelta += delta
            if (accumulatedDelta <= -showThresholdPx) {
                isToolbarVisible = true
                accumulatedDelta = 0
            }
        }

        return isToolbarVisible
    }

    fun forceShowAndReset() {
        isToolbarVisible = true
        lastScrollY = 0
        accumulatedDelta = 0
        hasSeenScroll = false
    }

    fun showPreservingPosition() {
        isToolbarVisible = true
        accumulatedDelta = 0
    }
}

/**
 * Pure Pull-to-Refresh gesture state machine ensuring refresh ONLY engages when:
 * 1. Pull-to-Refresh is enabled and page is not already loading or blocked by UI/IME.
 * 2. Document scrollY is at the exact top edge (`<= topTolerancePx`).
 * 3. GeckoView InputResultDetail confirms neither webpage content nor a nested top scroller
 *    consumed the gesture (`!handledByContent && !canScrollTop`).
 * 4. The user performs a single-pointer vertical downward pull past slop and trigger thresholds.
 */
class PullToRefreshGestureTracker(
    private val topTolerancePx: Float = 4f,
    private val touchSlopPx: Float = 24f,
    private val triggerThresholdPx: Float = 180f
) {
    private var startX = 0f
    private var startY = 0f
    private var trackingGesture = false
    private var rejectedForGesture = false

    var isEngaged: Boolean = false
        private set

    var pullProgress: Float = 0f
        private set

    var handledByContent: Boolean = false
        private set

    var canScrollTop: Boolean = false
        private set

    var hasInputDetail: Boolean = false
        private set

    fun onGestureStart(
        x: Float,
        y: Float,
        documentScrollY: Float,
        enabled: Boolean,
        isLoading: Boolean,
        isBlockedByUiOrIme: Boolean
    ) {
        startX = x
        startY = y
        isEngaged = false
        pullProgress = 0f
        handledByContent = false
        canScrollTop = false
        hasInputDetail = false

        val canBeginAtTop = enabled &&
            !isLoading &&
            !isBlockedByUiOrIme &&
            documentScrollY <= topTolerancePx

        trackingGesture = canBeginAtTop
        rejectedForGesture = !canBeginAtTop
    }

    fun onGeckoInputDetail(handledContent: Boolean, scrollableTop: Boolean) {
        hasInputDetail = true
        handledByContent = handledContent
        canScrollTop = scrollableTop
        if (handledContent || scrollableTop) {
            cancelGesture()
        }
    }

    fun onPointerCountChanged(pointerCount: Int) {
        if (pointerCount > 1) {
            cancelGesture()
        }
    }

    /**
     * Evaluates movement and returns true once the gesture has actively engaged Pull-to-Refresh.
     */
    fun onMove(x: Float, y: Float, documentScrollY: Float): Boolean {
        if (!trackingGesture || rejectedForGesture) {
            return false
        }
        if (documentScrollY > topTolerancePx || handledByContent || canScrollTop) {
            cancelGesture()
            return false
        }

        val dx = x - startX
        val dy = y - startY

        if (!isEngaged) {
            val absDx = abs(dx)
            val absDy = abs(dy)
            // Require clear downward drag past touch slop; reject upward or horizontal gestures.
            if (dy < -touchSlopPx * 0.6f || (absDx > touchSlopPx && absDx > absDy * 0.85f)) {
                cancelGesture()
                return false
            }
            if (dy > touchSlopPx && dy > absDx * 1.35f) {
                if (hasInputDetail && (handledByContent || canScrollTop)) {
                    cancelGesture()
                    return false
                }
                isEngaged = true
                startY = y - touchSlopPx
            }
        }

        if (isEngaged) {
            val effectiveDy = (y - startY).coerceAtLeast(0f)
            pullProgress = (effectiveDy / triggerThresholdPx).coerceIn(0f, 1.35f)
            if (effectiveDy <= 0f) {
                pullProgress = 0f
            }
        }
        return isEngaged
    }

    /**
     * Ends the gesture and returns true ONLY if engaged and pulled past the release threshold.
     */
    fun onRelease(cancelled: Boolean): Boolean {
        val shouldRefresh = !cancelled &&
            trackingGesture &&
            !rejectedForGesture &&
            isEngaged &&
            !handledByContent &&
            !canScrollTop &&
            pullProgress >= 1.0f

        resetState()
        return shouldRefresh
    }

    fun cancelGesture() {
        trackingGesture = false
        rejectedForGesture = true
        isEngaged = false
        pullProgress = 0f
    }

    private fun resetState() {
        trackingGesture = false
        rejectedForGesture = false
        isEngaged = false
        pullProgress = 0f
        handledByContent = false
        canScrollTop = false
        hasInputDetail = false
    }
}

@Singleton
class ToolbarScrollController @Inject constructor(
    @ApplicationContext context: Context
) {
    private val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    private val stateMachine = ToolbarScrollStateMachine(
        topZonePx = (24f * density).toInt(),
        hideThresholdPx = (48f * density).toInt(),
        showThresholdPx = (28f * density).toInt(),
        minDeltaPx = (4f * density).toInt().coerceAtLeast(4)
    )

    private val _isToolbarVisible = MutableStateFlow(true)
    val isToolbarVisible: StateFlow<Boolean> = _isToolbarVisible.asStateFlow()

    private val _currentScrollY = MutableStateFlow(0f)
    val currentScrollY: StateFlow<Float> = _currentScrollY.asStateFlow()

    fun onWebScrollChanged(scrollY: Int) {
        _currentScrollY.value = scrollY.coerceAtLeast(0).toFloat()
        val next = stateMachine.onScrollChanged(scrollY)
        if (_isToolbarVisible.value != next) {
            _isToolbarVisible.value = next
        }
    }

    fun onCompositorScrollChanged(scrollY: Float, isUserInteraction: Boolean) {
        val clamped = scrollY.coerceAtLeast(0f)
        _currentScrollY.value = clamped
        if (isUserInteraction || clamped <= 4f) {
            val next = stateMachine.onScrollChanged(clamped.toInt())
            if (_isToolbarVisible.value != next) {
                _isToolbarVisible.value = next
            }
        }
    }

    fun forceShowAndReset() {
        stateMachine.forceShowAndReset()
        _currentScrollY.value = 0f
        _isToolbarVisible.value = true
    }

    fun showWithoutReset() {
        stateMachine.showPreservingPosition()
        _isToolbarVisible.value = true
    }
}
