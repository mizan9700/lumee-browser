package com.lumee.browser.ui.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.lumee.browser.browser.PullToRefreshGestureTracker
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.PanZoomController

/**
 * Custom GeckoView subclass using `onTouchEventForDetailResult` so a touch stream is
 * dispatched once to GeckoView while inspecting PanZoomController's InputResultDetail
 * (handled-by-content & scrollable-top flags) for safe Pull-to-Refresh gating.
 */
@SuppressLint("ViewConstructor")
private class LumeeGeckoView(
    context: Context,
    private val onInputDetail: (handledByContent: Boolean, canScrollTop: Boolean) -> Unit
) : GeckoView(context) {

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (session == null) return false
        onTouchEventForDetailResult(event).then<Void>(
            { detail ->
                if (detail != null) {
                    val handledContent =
                        detail.handledResult() == PanZoomController.INPUT_RESULT_HANDLED_CONTENT
                    val canScrollTop =
                        (detail.scrollableDirections() and PanZoomController.SCROLLABLE_FLAG_TOP) != 0
                    onInputDetail(handledContent, canScrollTop)
                }
                null
            },
            { null }
        )
        return true
    }
}

private class PullToRefreshGeckoContainer(
    context: Context,
    onRefreshTriggered: () -> Unit,
    onPullProgressChanged: (Float, Boolean) -> Unit
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density.coerceAtLeast(1f)
    private val touchSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(8f * density)

    val gestureTracker = PullToRefreshGestureTracker(
        topTolerancePx = 4f * density,
        touchSlopPx = touchSlopPx,
        triggerThresholdPx = 88f * density
    )

    var pullEnabled: Boolean = true
    var isLoadingPage: Boolean = false
    var isBlockedByUiOrIme: Boolean = false
    var scrollYProvider: () -> Float = { 0f }
    var refreshCallback: () -> Unit = onRefreshTriggered
    var pullProgressCallback: (Float, Boolean) -> Unit = onPullProgressChanged

    val geckoView: LumeeGeckoView = LumeeGeckoView(context) { handledContent, canScrollTop ->
        gestureTracker.onGeckoInputDetail(handledContent, canScrollTop)
        if (!gestureTracker.isEngaged) {
            pullProgressCallback(0f, false)
        }
    }.apply {
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        isFocusable = true
        isFocusableInTouchMode = true
    }

    private var sentCancelToChild = false

    init {
        addView(geckoView)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gestureTracker.onPointerCountChanged(ev.pointerCount)
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            sentCancelToChild = false
            gestureTracker.onGestureStart(
                x = ev.x,
                y = ev.y,
                documentScrollY = scrollYProvider(),
                enabled = pullEnabled,
                isLoading = isLoadingPage,
                isBlockedByUiOrIme = isBlockedByUiOrIme
            )
            pullProgressCallback(0f, false)
        }
        val handled = super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            if (!gestureTracker.isEngaged) {
                gestureTracker.cancelGesture()
                pullProgressCallback(0f, false)
            }
        }
        return handled
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (ev.pointerCount > 1 || isLoadingPage || !pullEnabled || isBlockedByUiOrIme) {
                    gestureTracker.cancelGesture()
                    pullProgressCallback(0f, false)
                    return false
                }
                val engaged = gestureTracker.onMove(ev.x, ev.y, scrollYProvider())
                if (engaged) {
                    pullProgressCallback(gestureTracker.pullProgress, true)
                    if (!sentCancelToChild) {
                        sentCancelToChild = true
                        val cancelEvent = MotionEvent.obtain(ev).apply {
                            action = MotionEvent.ACTION_CANCEL
                        }
                        geckoView.dispatchTouchEvent(cancelEvent)
                        cancelEvent.recycle()
                    }
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                gestureTracker.cancelGesture()
                pullProgressCallback(0f, false)
                sentCancelToChild = false
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                gestureTracker.onPointerCountChanged(event.pointerCount)
                val engaged = gestureTracker.onMove(event.x, event.y, scrollYProvider())
                pullProgressCallback(gestureTracker.pullProgress, engaged)
                return true
            }
            MotionEvent.ACTION_UP -> {
                val triggered = gestureTracker.onRelease(cancelled = false)
                pullProgressCallback(0f, false)
                sentCancelToChild = false
                if (triggered) {
                    refreshCallback()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                gestureTracker.onRelease(cancelled = true)
                pullProgressCallback(0f, false)
                sentCancelToChild = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

@Composable
fun GeckoViewHost(
    tabId: String,
    isLoading: Boolean,
    pullToRefreshEnabled: Boolean,
    isBlockedByUiOrIme: Boolean,
    scrollYProvider: () -> Float,
    sessionProvider: (String) -> GeckoSession?,
    onCapturePreview: (String, Bitmap) -> Unit,
    onPullProgressChanged: (Float, Boolean) -> Unit,
    onPullToRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCapture by rememberUpdatedState(onCapturePreview)
    val latestScrollY by rememberUpdatedState(scrollYProvider)
    val latestProgress by rememberUpdatedState(onPullProgressChanged)
    val latestRefresh by rememberUpdatedState(onPullToRefresh)
    var attachedTabId by remember { mutableStateOf<String?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            PullToRefreshGeckoContainer(
                context = context,
                onRefreshTriggered = { latestRefresh() },
                onPullProgressChanged = { fraction, pulling -> latestProgress(fraction, pulling) }
            )
        },
        update = { container ->
            container.pullEnabled = pullToRefreshEnabled
            container.isLoadingPage = isLoading
            container.isBlockedByUiOrIme = isBlockedByUiOrIme
            container.scrollYProvider = { latestScrollY() }
            container.refreshCallback = { latestRefresh() }
            container.pullProgressCallback = { fraction, pulling -> latestProgress(fraction, pulling) }

            val geckoView = container.geckoView
            val targetSession = sessionProvider(tabId)
            if (targetSession != null && geckoView.session !== targetSession) {
                val previousTabId = attachedTabId
                if (geckoView.session != null && previousTabId != null) {
                    runCatching {
                        geckoView.capturePixels().then<Void>(
                            { bitmap ->
                                if (bitmap != null) {
                                    latestCapture(previousTabId, bitmap)
                                }
                                null
                            },
                            { null }
                        )
                    }
                }
                if (geckoView.session != null) {
                    geckoView.releaseSession()
                }
                geckoView.setSession(targetSession)
                targetSession.setActive(true)
                attachedTabId = tabId
            }
        },
        onRelease = { container ->
            val geckoView = container.geckoView
            val previousTabId = attachedTabId
            if (geckoView.session != null && previousTabId != null) {
                runCatching {
                    geckoView.capturePixels().then<Void>(
                        { bitmap ->
                            if (bitmap != null) {
                                latestCapture(previousTabId, bitmap)
                            }
                            null
                        },
                        { null }
                    )
                }
                geckoView.releaseSession()
            }
            attachedTabId = null
        }
    )
}
