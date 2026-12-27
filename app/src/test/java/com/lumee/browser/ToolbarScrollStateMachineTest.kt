package com.lumee.browser

import com.lumee.browser.browser.PullToRefreshGestureTracker
import com.lumee.browser.browser.ToolbarScrollStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolbarScrollStateMachineTest {

    private fun createStateMachine() = ToolbarScrollStateMachine(
        topZonePx = 24,
        hideThresholdPx = 56,
        showThresholdPx = 36,
        minDeltaPx = 6
    )

    private fun createPullTracker() = PullToRefreshGestureTracker(
        topTolerancePx = 4f,
        touchSlopPx = 20f,
        triggerThresholdPx = 150f
    )

    @Test
    fun scrollDownPastThresholdHidesToolbarAndScrollUpPastHysteresisShowsToolbar() {
        val tracker = createStateMachine()
        assertTrue(tracker.isToolbarVisible)

        assertTrue(tracker.onScrollChanged(scrollY = 30))
        assertFalse(tracker.onScrollChanged(scrollY = 100))
        assertFalse(tracker.isToolbarVisible)

        assertFalse(tracker.onScrollChanged(scrollY = 85))
        assertFalse(tracker.onScrollChanged(scrollY = 75))

        assertTrue(tracker.onScrollChanged(scrollY = 40))
        assertTrue(tracker.isToolbarVisible)
    }

    @Test
    fun microJitterBelowMinDeltaDoesNotFlipToolbarState() {
        val tracker = createStateMachine()

        assertTrue(tracker.onScrollChanged(scrollY = 40))
        assertTrue(tracker.onScrollChanged(scrollY = 60))
        assertTrue(tracker.onScrollChanged(scrollY = 64))
        assertTrue(tracker.onScrollChanged(scrollY = 62))
        assertTrue(tracker.isToolbarVisible)
    }

    @Test
    fun reachingWebpageTopAlwaysShowsToolbar() {
        val tracker = createStateMachine()

        tracker.onScrollChanged(scrollY = 30)
        tracker.onScrollChanged(scrollY = 140)
        assertFalse(tracker.isToolbarVisible)

        assertTrue(tracker.onScrollChanged(scrollY = 20))
        assertTrue(tracker.isToolbarVisible)

        assertTrue(tracker.onScrollChanged(scrollY = 0))
        assertTrue(tracker.isToolbarVisible)
    }

    @Test
    fun shortWebpageDoesNotHideToolbar() {
        val tracker = createStateMachine()

        assertTrue(tracker.onScrollChanged(scrollY = 10))
        assertTrue(tracker.onScrollChanged(scrollY = 35))
        assertTrue(tracker.onScrollChanged(scrollY = 50))
        assertTrue(tracker.isToolbarVisible)
    }

    @Test
    fun forceShowAndShowPreservingPositionRestoreToolbarVisibility() {
        val tracker = createStateMachine()

        tracker.onScrollChanged(scrollY = 30)
        tracker.onScrollChanged(scrollY = 160)
        assertFalse(tracker.isToolbarVisible)

        tracker.showPreservingPosition()
        assertTrue(tracker.isToolbarVisible)

        tracker.onScrollChanged(scrollY = 250)
        assertFalse(tracker.isToolbarVisible)

        tracker.forceShowAndReset()
        assertTrue(tracker.isToolbarVisible)
        assertTrue(tracker.onScrollChanged(scrollY = 120))
    }

    @Test
    fun pullToRefreshTriggersOnlyAtPageTopAfterThresholdRelease() {
        val pull = createPullTracker()
        pull.onGestureStart(
            x = 200f,
            y = 100f,
            documentScrollY = 0f,
            enabled = true,
            isLoading = false,
            isBlockedByUiOrIme = false
        )
        pull.onGeckoInputDetail(handledContent = false, scrollableTop = false)

        // Initial small move below touch slop should not engage yet
        assertFalse(pull.onMove(x = 200f, y = 112f, documentScrollY = 0f))
        assertFalse(pull.isEngaged)

        // Pull downward past slop & threshold
        assertTrue(pull.onMove(x = 200f, y = 150f, documentScrollY = 0f))
        assertTrue(pull.onMove(x = 200f, y = 290f, documentScrollY = 0f))
        assertTrue(pull.pullProgress >= 1f)

        assertTrue(pull.onRelease(cancelled = false))
    }

    @Test
    fun pullToRefreshBlockedInPageMiddleOrWhenContentOrNestedScrollerHandlesTouch() {
        val midPage = createPullTracker()
        midPage.onGestureStart(200f, 100f, documentScrollY = 320f, enabled = true, isLoading = false, isBlockedByUiOrIme = false)
        assertFalse(midPage.onMove(200f, 340f, documentScrollY = 320f))
        assertFalse(midPage.onRelease(cancelled = false))

        val nestedScroll = createPullTracker()
        nestedScroll.onGestureStart(200f, 100f, documentScrollY = 0f, enabled = true, isLoading = false, isBlockedByUiOrIme = false)
        nestedScroll.onGeckoInputDetail(handledContent = false, scrollableTop = true)
        assertFalse(nestedScroll.onMove(200f, 320f, documentScrollY = 0f))
        assertFalse(nestedScroll.onRelease(cancelled = false))

        val inputFieldOrJs = createPullTracker()
        inputFieldOrJs.onGestureStart(200f, 100f, documentScrollY = 0f, enabled = true, isLoading = false, isBlockedByUiOrIme = false)
        inputFieldOrJs.onGeckoInputDetail(handledContent = true, scrollableTop = false)
        assertFalse(inputFieldOrJs.onMove(200f, 320f, documentScrollY = 0f))
        assertFalse(inputFieldOrJs.onRelease(cancelled = false))
    }

    @Test
    fun pullToRefreshRejectsActiveLoadImeBlockMultiTouchAndSubThresholdRelease() {
        val whileLoading = createPullTracker()
        whileLoading.onGestureStart(200f, 100f, documentScrollY = 0f, enabled = true, isLoading = true, isBlockedByUiOrIme = false)
        assertFalse(whileLoading.onMove(200f, 320f, documentScrollY = 0f))
        assertFalse(whileLoading.onRelease(cancelled = false))

        val whileImeVisible = createPullTracker()
        whileImeVisible.onGestureStart(200f, 100f, documentScrollY = 0f, enabled = true, isLoading = false, isBlockedByUiOrIme = true)
        assertFalse(whileImeVisible.onMove(200f, 320f, documentScrollY = 0f))

        val pinchZoom = createPullTracker()
        pinchZoom.onGestureStart(200f, 100f, documentScrollY = 0f, enabled = true, isLoading = false, isBlockedByUiOrIme = false)
        assertTrue(pinchZoom.onMove(200f, 200f, documentScrollY = 0f))
        pinchZoom.onPointerCountChanged(2)
        assertFalse(pinchZoom.isEngaged)
        assertEquals(0f, pinchZoom.pullProgress, 0.001f)
        assertFalse(pinchZoom.onRelease(cancelled = false))

        val subThreshold = createPullTracker()
        subThreshold.onGestureStart(200f, 100f, documentScrollY = 0f, enabled = true, isLoading = false, isBlockedByUiOrIme = false)
        assertTrue(subThreshold.onMove(200f, 180f, documentScrollY = 0f))
        assertTrue(subThreshold.pullProgress < 1f)
        assertFalse(subThreshold.onRelease(cancelled = false))
    }
}
