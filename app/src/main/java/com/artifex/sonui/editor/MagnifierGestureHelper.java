package com.artifex.sonui.editor;

import static android.content.ContentValues.TAG;

import android.graphics.Point;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import com.artifex.solib.SOSelectionLimits;
import java.lang.reflect.Field;

/*
 * MagnifierGestureHelper
 * Encapsulates gesture detection, CircularMagnifierView overlay tracking,
 * anchor + moving endpoint text selection lifecycle, auto-scrolling near edges,
 * and smart double-tap (word selection / zoom) across PDF, DOC, and PPT viewers.
 */
public class MagnifierGestureHelper {

    private static final String TAG = "PDFSelection";

    private final DocView mDocView;
    private CircularMagnifierView mMagnifierView;
    private MagnifierDocViewInterface.SelectionCallback mSelectionCallback;

    private DocPageView mActiveSelectionPageView = null;
    private String mCurrentSelectedText = "";

    // Selection Anchor tracking for forward & backward drag across lines
    private Point mAnchorWordStart = null;
    private Point mAnchorWordEnd = null;
    private Point mAnchorTouchPagePt = null;
    private Boolean mLastDraggingBackward = null;

    // Auto-scroll tracking during selection drag near viewport edges
    private boolean mIsAutoScrolling = false;
    private int mAutoScrollVelocity = 0;

    private float mLastTouchX;
    private float mLastTouchY;
    private boolean mHasSelectedText = false;
    private boolean mPressing = false;
    private boolean mIsDraggingHandle = false;
    private boolean mIsEditingSelection = false;

    private final Handler mHandler = new Handler(Looper.getMainLooper());

    private final Runnable mHideMagnifierRunnable = new Runnable() {
        @Override
        public void run() {
            if (mMagnifierView != null) {
                mMagnifierView.hide();
            }
        }
    };

    private final Runnable mAutoScrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!mIsAutoScrolling || !mPressing || mActiveSelectionPageView == null) {
                mIsAutoScrolling = false;
                return;
            }

            if (mDocView != null && mAutoScrollVelocity != 0) {
                mDocView.scrollBy(0, mAutoScrollVelocity);
                // Update active selection endpoint using finger position with newly scrolled coordinates
                updateSelectionEndpoint(mLastTouchX, mLastTouchY);
                if (mMagnifierView != null && mMagnifierView.isShowing()) {
                    mMagnifierView.updatePosition(mLastTouchX, mLastTouchY);
                }
                mHandler.postDelayed(this, 25);
            } else {
                mIsAutoScrolling = false;
            }
        }
    };

    public MagnifierGestureHelper(DocView docView) {
        this.mDocView = docView;
    }

    public void setEditingSelection(boolean editing) {
        this.mIsEditingSelection = editing;
    }

    public boolean isEditingSelection() {
        return mIsEditingSelection;
    }

    public void setMagnifierView(CircularMagnifierView magnifierView) {
        this.mMagnifierView = magnifierView;
        if (this.mMagnifierView != null) {
            this.mMagnifierView.setTargetView(mDocView);
        }
    }

    public CircularMagnifierView getMagnifierView() {
        return this.mMagnifierView;
    }

    public void setSelectionCallback(MagnifierDocViewInterface.SelectionCallback callback) {
        this.mSelectionCallback = callback;
    }

    public float getLastTouchX() {
        return mLastTouchX;
    }

    public float getLastTouchY() {
        return mLastTouchY;
    }

    /*
     * Selection Lifecycle Rule 1:
     * Clears any active selection on the document and page view before starting a new selection,
     * ensuring stale highlights or handles do not linger.
     */
    public void clearActiveSelection() {
        clearActiveSelection(false);
    }

    public void clearActiveSelection(boolean force) {
        if (mIsEditingSelection && !force) {
            return;
        }

        stopAutoScroll();

        try {
            if (mDocView.getDoc() != null) {
                mDocView.getDoc().clearSelection();
            }
        } catch (Exception ignored) {}

        if (mActiveSelectionPageView != null && mActiveSelectionPageView.getPage() != null) {
            try {
                mActiveSelectionPageView.getPage().select(0, 0.0, 0.0);
            } catch (Exception ignored) {}
        }

        mActiveSelectionPageView = null;
        mCurrentSelectedText = "";
        mHasSelectedText = false;
        mAnchorWordStart = null;
        mAnchorWordEnd = null;
        mAnchorTouchPagePt = null;
        mLastDraggingBackward = null;

        try {
            mDocView.onSelectionChanged();
        } catch (Exception ignored) {}

        invalidateVisiblePages();

        if (mSelectionCallback != null) {
            mSelectionCallback.onSelectionDismissRequested();
        }
    }

    /*
     * Auto-Scroll near viewport edges during selection dragging
     */
    private void checkAutoScroll(float touchY) {
        if (mDocView == null) return;
        int viewHeight = mDocView.getHeight();
        if (viewHeight <= 0) return;

        float density = mDocView.getContext().getResources().getDisplayMetrics().density;
        float edgeZone = 48.0f * density; // 48dp threshold near top/bottom edges

        if (touchY < edgeZone) {
            // Near top edge -> auto-scroll UP
            float factor = (edgeZone - touchY) / edgeZone;
            mAutoScrollVelocity = -Math.max(4, Math.round(factor * 18.0f * density));
            startAutoScroll();
        } else if (touchY > viewHeight - edgeZone) {
            // Near bottom edge -> auto-scroll DOWN
            float factor = (touchY - (viewHeight - edgeZone)) / edgeZone;
            mAutoScrollVelocity = Math.max(4, Math.round(factor * 18.0f * density));
            startAutoScroll();
        } else {
            stopAutoScroll();
        }
    }

    private void startAutoScroll() {
        if (!mIsAutoScrolling) {
            mIsAutoScrolling = true;
            mHandler.post(mAutoScrollRunnable);
        }
    }

    private void stopAutoScroll() {
        mIsAutoScrolling = false;
        mAutoScrollVelocity = 0;
        mHandler.removeCallbacks(mAutoScrollRunnable);
    }

    /*
     * onLongPress:
     * 1. Clear previous selection (stale highlight protection).
     * 2. Set fixed selection anchor on touched word/character (mode 2).
     * 3. Display CircularMagnifierView loupe centered over touch point.
     * 4. Hide floating toolbar while dragging.
     */
    public void onLongPress(MotionEvent event) {
        if (mDocView instanceof DocPdfView && ((DocPdfView) mDocView).getDrawMode()) {
            return;
        }

        stopAutoScroll();
        mHandler.removeCallbacks(mHideMagnifierRunnable);

        // Enforce selection lifecycle rule: clear previous selection before applying new selection
        clearActiveSelection(true);

        mLastTouchX = event.getX();
        mLastTouchY = event.getY();
        mHasSelectedText = false;
        mPressing = false;

        Point screenPt = mDocView.eventToScreen(event.getX(), event.getY());
        DocPageView pageView = mDocView.findPageViewContainingPoint(screenPt.x, screenPt.y, false);

        if (pageView != null && pageView.getPage() != null) {
            try {
                Point pagePt = pageView.screenToPage(screenPt.x, screenPt.y);

                // Mode 2 selects word at point across PDF, Word, PowerPoint, and Text
                pageView.getPage().select(2, (double) pagePt.x, (double) pagePt.y);
                mDocView.onSelectionChanged();
                invalidateVisiblePages();

                // Check whether valid selectable text was detected at the touched point
                SOSelectionLimits limits = pageView.selectionLimits();
                if (limits == null) {
                    limits = mDocView.getSelectionLimits();
                }
                String text = pageView.getSelectedText();
                if (text == null || text.trim().isEmpty()) {
                    text = getSelectedText();
                }

                boolean textDetected = false;
                if (limits != null && limits.getIsActive() && !limits.getIsCaret()) {
                    textDetected = true;
                } else if (text != null && !text.trim().isEmpty()) {
                    textDetected = true;
                } else if (mDocView.getDoc() != null && mDocView.getDoc().getSelectionCanBeCopied()) {
                    textDetected = true;
                }

                if (textDetected) {
                    // Valid selectable text detected! Show magnifier and lock active drag mode
                    mActiveSelectionPageView = pageView;
                    Utilities.hideKeyboard(mDocView.getContext());
                    mPressing = true;
                    mHasSelectedText = true;
                    mCurrentSelectedText = (text != null) ? text.trim() : "";
                    mAnchorTouchPagePt = new Point(pagePt.x, pagePt.y);

                    RectF box = (limits != null) ? limits.getBox() : null;
                    if (box != null && box.width() > 0 && box.height() > 0) {
                        mAnchorWordStart = new Point((int) box.left, (int) box.top);
                        mAnchorWordEnd = new Point((int) box.right, (int) box.bottom);
                    } else if (limits != null && limits.getStart() != null && limits.getEnd() != null) {
                        int minX = (int) Math.min(limits.getStart().x, limits.getEnd().x);
                        int maxX = (int) Math.max(limits.getStart().x, limits.getEnd().x);
                        int minY = (int) Math.min(limits.getStart().y, limits.getEnd().y);
                        int maxY = (int) Math.max(limits.getStart().y, limits.getEnd().y);
                        mAnchorWordStart = new Point(minX, minY);
                        mAnchorWordEnd = new Point(maxX, maxY);
                    } else {
                        mAnchorWordStart = new Point(pagePt.x - 15, pagePt.y);
                        mAnchorWordEnd = new Point(pagePt.x + 15, pagePt.y);
                    }
                    mLastDraggingBackward = null;

                    if (mMagnifierView != null) {
                        mMagnifierView.show(event.getX(), event.getY());
                    }

                    if (mSelectionCallback != null) {
                        mSelectionCallback.onSelectionStarted();
                    }
                    Log.d(TAG, "onLongPress text detected on page " + pageView.getPageNumber() + ": \"" + mCurrentSelectedText + "\"");
                } else {
                    // No text detected (empty margin, blank slide/page area, or non-text region)
                    Log.d(TAG, "onLongPress: No text detected at touch point (" + event.getX() + ", " + event.getY() + ")");
                    clearActiveSelection();
                    mPressing = false;
                    mHasSelectedText = false;
                    mActiveSelectionPageView = null;
                    if (mMagnifierView != null) {
                        mMagnifierView.hide();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                clearActiveSelection();
                mPressing = false;
                mHasSelectedText = false;
                mActiveSelectionPageView = null;
                if (mMagnifierView != null) {
                    mMagnifierView.hide();
                }
            }
        }
    }

    /*
     * onLongPressMoving:
     * 1. Updates magnifier loupe position smoothly.
     * 2. Checks viewport edge zone for auto-scrolling.
     * 3. Treats the finger's converted document position as the moving active endpoint
     *    (supporting forward and backward dragging across lines smoothly).
     */
    public void onLongPressMoving(MotionEvent event) {
        if (!mPressing) {
            return;
        }

        mLastTouchX = event.getX();
        mLastTouchY = event.getY();

        if (mMagnifierView != null && mMagnifierView.isShowing()) {
            mMagnifierView.updatePosition(event.getX(), event.getY());
        }

        // Auto-scroll when dragging near top/bottom viewport edges
        checkAutoScroll(event.getY());

        // Update active moving selection endpoint
        updateSelectionEndpoint(event.getX(), event.getY());
    }

    /*
     * updateSelectionEndpoint:
     * Converts touch point to page space, clamps to page bounds to avoid dropping selection
     * at margins, and extends selection (mode 1) supporting forward and backward dragging.
     */
    private void updateSelectionEndpoint(float touchX, float touchY) {
        if (mActiveSelectionPageView == null || mActiveSelectionPageView.getPage() == null) {
            Point screenPt = mDocView.eventToScreen(touchX, touchY);
            mActiveSelectionPageView = mDocView.findPageViewContainingPoint(screenPt.x, screenPt.y, false);
            if (mActiveSelectionPageView == null || mActiveSelectionPageView.getPage() == null) {
                return;
            }
        }

        try {
            DocPageView pageView = mActiveSelectionPageView;
            Point screenPt = mDocView.eventToScreen(touchX, touchY);
            Point pagePt = pageView.screenToPage(screenPt.x, screenPt.y);

            // Clamp to page bounds so dragging past margins does not jump or drop selection
            int pageWidth = 0;
            int pageHeight = 0;
            if (pageView.getPage() != null) {
                try {
                    Point pSize = pageView.getPage().sizeAtZoom(1.0D);
                    if (pSize != null) {
                        pageWidth = pSize.x;
                        pageHeight = pSize.y;
                    }
                } catch (Exception ignored) {}
            }
            if (pageWidth <= 0) {
                Point pageSize = pageView.getSize();
                if (pageSize != null && pageView.getFactor() > 0) {
                    pageWidth = (int) (pageSize.x / pageView.getFactor());
                    pageHeight = (int) (pageSize.y / pageView.getFactor());
                }
            }
            if (pageWidth > 0) pagePt.x = Math.max(0, Math.min(pagePt.x, pageWidth));
            if (pageHeight > 0) pagePt.y = Math.max(0, Math.min(pagePt.y, pageHeight));

            if (mAnchorWordStart == null || mAnchorWordEnd == null) {
                pageView.getPage().select(1, (double) pagePt.x, (double) pagePt.y);
                mDocView.onSelectionChanged();
                invalidateVisiblePages();
                mHasSelectedText = true;
                return;
            }

            int wordLeftX = Math.min(mAnchorWordStart.x, mAnchorWordEnd.x);
            int wordRightX = Math.max(mAnchorWordStart.x, mAnchorWordEnd.x);
            int lineTopY = Math.min(mAnchorWordStart.y, mAnchorWordEnd.y);
            int lineBottomY = Math.max(mAnchorWordStart.y, mAnchorWordEnd.y);
            int lineMidY = (lineTopY + lineBottomY) / 2;
            int lineTolerance = Math.max(18, (int) ((lineBottomY - lineTopY) * 0.8f));

            boolean isDraggingBackward = false;
            Point targetPt = new Point(pagePt.x, pagePt.y);

            if (pagePt.y < lineTopY - lineTolerance) {
                // Dragging UP across lines:
                isDraggingBackward = true;
                targetPt.x = Math.min(pagePt.x, 8);
                targetPt.y = pagePt.y;
            } else if (pagePt.y > lineBottomY + lineTolerance) {
                // Dragging DOWN across lines:
                isDraggingBackward = false;
                int lineEndSnapX = (pageWidth > 0) ? (pageWidth - 8) : Math.max(pagePt.x, wordRightX + 300);
                targetPt.x = Math.max(pagePt.x, lineEndSnapX);
                targetPt.y = pagePt.y;
            } else {
                // On the SAME line (moving left or right from middle of word/line):
                int anchorTouchX = (mAnchorTouchPagePt != null) ? mAnchorTouchPagePt.x : ((wordLeftX + wordRightX) / 2);

                if (pagePt.x < wordLeftX) {
                    // Finger moved to the LEFT of the anchor word:
                    // Smoothly extends selection to the left under finger
                    isDraggingBackward = true;
                    targetPt.x = pagePt.x;
                    targetPt.y = lineMidY;
                } else if (pagePt.x > wordRightX) {
                    // Finger moved to the RIGHT of the anchor word:
                    // Smoothly extends selection to the right under finger
                    isDraggingBackward = false;
                    targetPt.x = pagePt.x;
                    targetPt.y = lineMidY;
                } else {
                    // Finger is STILL INSIDE the anchor word:
                    // Maintain selection of the whole anchor word without collapsing or dropping
                    isDraggingBackward = (pagePt.x < anchorTouchX);
                    targetPt.x = isDraggingBackward ? wordLeftX : wordRightX;
                    targetPt.y = lineMidY;
                }
            }

            // Determine appropriate anchor point on the anchor word:
            // - When dragging backward (left / up): anchor is at the RIGHT edge of the anchor word
            //   so selection includes everything from the target endpoint up to wordRightX.
            // - When dragging forward (right / down): anchor is at the LEFT edge of the anchor word
            //   so selection includes everything from wordLeftX up to the target endpoint.
            Point anchorPt = isDraggingBackward
                    ? new Point(wordRightX, lineMidY)
                    : new Point(wordLeftX, lineMidY);

            // Synchronize anchor in page engine when direction changes
            if (mLastDraggingBackward == null || mLastDraggingBackward != isDraggingBackward) {
                mLastDraggingBackward = isDraggingBackward;

                if (pageView.getPage() instanceof com.artifex.solib.e) {
                    try {
                        Field nField = com.artifex.solib.e.class.getDeclaredField("n");
                        nField.setAccessible(true);
                        nField.set(pageView.getPage(), new Point(anchorPt.x, anchorPt.y));
                    } catch (Throwable ignored) {}
                } else {
                    try {
                        // Mode 0 sets start selection anchor in SOPage (Word, PPT, TXT)
                        pageView.getPage().select(0, (double) anchorPt.x, (double) anchorPt.y);
                    } catch (Throwable ignored) {}
                }
            }

            // Mode 1 extends selection to current active endpoint
            pageView.getPage().select(1, (double) targetPt.x, (double) targetPt.y);
            mDocView.onSelectionChanged();
            invalidateVisiblePages();
            mHasSelectedText = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /*
     * onLongPressRelease:
     * 1. Stops auto-scrolling immediately.
     * 2. Dismisses magnifier loupe immediately.
     * 3. Locks endpoint at current valid boundary while keeping start/end handles active.
     * 4. Verifies selected text and notifies callback to reveal floating action toolbar.
     */
    public void onLongPressRelease() {
        stopAutoScroll();
        mHandler.removeCallbacks(mHideMagnifierRunnable);
        if (mMagnifierView != null) {
            mMagnifierView.hide();
        }
        if (!mPressing) {
            return;
        }
        mPressing = false;

        // Lock endpoint at current valid selection boundary
        try {
            mDocView.onSelectionChanged();
            invalidateVisiblePages();
        } catch (Exception ignored) {}

        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                boolean hasSelection = false;
                try {
                    SOSelectionLimits limits = mDocView.getSelectionLimits();
                    if (limits != null && limits.getIsActive() && !limits.getIsCaret()) {
                        hasSelection = true;
                    } else if (mDocView.getDoc() != null && mDocView.getDoc().getSelectionCanBeCopied()) {
                        hasSelection = true;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                String text = getSelectedText();
                Log.d(TAG, "onLongPressRelease: hasSelection=" + hasSelection + ", text=\"" + text + "\"");
                if (mSelectionCallback != null) {
                    mSelectionCallback.onSelectionFinished(hasSelection, mLastTouchX, mLastTouchY, text);
                }
            }
        }, 100);
    }

    /*
     * doDoubleTap:
     * Unified double-tap handling across PDF, DOC, and PPT:
     * 1. Clears any previous stale selection before applying new selection.
     * 2. Hit-tests the touched page point for selectable text.
     *    - If text hit: selects word/block, shows brief magnifier loupe (800ms), and shows floating toolbar.
     *    - If no text hit (empty margin / background / image): executes Smart Zoom.
     * 3. Guards gesture state transitions so double-tap never conflicts with active long-press or drag.
     */
    public void doDoubleTap(float x, float y) {
        mHandler.removeCallbacks(mHideMagnifierRunnable);
        mPressing = false;

        // Selection lifecycle rule: clear previous selection first
        clearActiveSelection(true);

        mLastTouchX = x;
        mLastTouchY = y;

        Point screenPt = mDocView.eventToScreen(x, y);
        DocPageView pageView = mDocView.findPageViewContainingPoint(screenPt.x, screenPt.y, false);

        boolean wordSelected = false;
        if (pageView != null && pageView.getPage() != null) {
            try {
                Point pagePt = pageView.screenToPage(screenPt.x, screenPt.y);
                // Mode 2 selects word/block at point
                pageView.getPage().select(2, (double) pagePt.x, (double) pagePt.y);
                mDocView.onSelectionChanged();
                invalidateVisiblePages();

                SOSelectionLimits limits = pageView.selectionLimits();
                if (limits == null) {
                    limits = mDocView.getSelectionLimits();
                }
                String text = pageView.getSelectedText();
                if (text == null || text.trim().isEmpty()) {
                    text = getSelectedText();
                }

                boolean textDetected = false;
                if (limits != null && limits.getIsActive() && !limits.getIsCaret()) {
                    textDetected = true;
                } else if (text != null && !text.trim().isEmpty()) {
                    textDetected = true;
                } else if (mDocView.getDoc() != null && mDocView.getDoc().getSelectionCanBeCopied()) {
                    textDetected = true;
                }

                if (textDetected) {
                    wordSelected = true;
                    mActiveSelectionPageView = pageView;
                    mCurrentSelectedText = (text != null && !text.trim().isEmpty()) ? text.trim() : "";
                    mHasSelectedText = true;
                    RectF box = (limits != null) ? limits.getBox() : null;
                    if (box != null && box.width() > 0 && box.height() > 0) {
                        mAnchorWordStart = new Point((int) box.left, (int) box.top);
                        mAnchorWordEnd = new Point((int) box.right, (int) box.bottom);
                    } else if (limits != null && limits.getStart() != null && limits.getEnd() != null) {
                        int minX = (int) Math.min(limits.getStart().x, limits.getEnd().x);
                        int maxX = (int) Math.max(limits.getStart().x, limits.getEnd().x);
                        int minY = (int) Math.min(limits.getStart().y, limits.getEnd().y);
                        int maxY = (int) Math.max(limits.getStart().y, limits.getEnd().y);
                        mAnchorWordStart = new Point(minX, minY);
                        mAnchorWordEnd = new Point(maxX, maxY);
                    } else {
                        mAnchorWordStart = new Point(pagePt.x - 15, pagePt.y);
                        mAnchorWordEnd = new Point(pagePt.x + 15, pagePt.y);
                    }
                    mLastDraggingBackward = null;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (wordSelected) {
            // Text hit: show magnifier loupe over word for 800ms, then reveal toolbar
            if (mMagnifierView != null) {
                mMagnifierView.show(x, y);
                mHandler.postDelayed(mHideMagnifierRunnable, 800);
            }

            mHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    Log.d(TAG, "doDoubleTap word selected: \"" + mCurrentSelectedText + "\"");
                    if (mSelectionCallback != null) {
                        mSelectionCallback.onSelectionFinished(true, mLastTouchX, mLastTouchY, mCurrentSelectedText);
                    }
                }
            }, 150);
        } else {
            // No text hit: execute Smart Zoom
            Log.d(TAG, "doDoubleTap no text hit -> Smart Zoom at (" + x + ", " + y + ")");
            performSmartZoom(x, y);
        }
    }

    /*
     * performSmartZoom:
     * Smart zoom toggles smoothly between fit scale (1.0x) and reading scale (2.0x-2.5x)
     * centered at the double-tap coordinate (x, y).
     */
    public void performSmartZoom(float x, float y) {
        clearActiveSelection();
        if (mMagnifierView != null) {
            mMagnifierView.hide();
        }

        float currentScale = mDocView.getScale();
        if (currentScale <= 0f) {
            currentScale = 1.0f;
        }

        float max = mDocView.maxScale();
        // Always zoom in on double‑tap, up to the maximum allowed scale
        float targetScale = Math.min(max, currentScale * 1.8f);

        try {
            float scaleFactor = targetScale / currentScale;
            int oldScrollX = mDocView.getScrollX();
            int oldScrollY = mDocView.getScrollY();
            int newScrollX = Math.max(0, (int) ((oldScrollX + x) * scaleFactor - x));
            int newScrollY = Math.max(0, (int) ((oldScrollY + y) * scaleFactor - y));

            mDocView.setScale(targetScale);
            mDocView.scaleChildren();
            mDocView.scrollTo(newScrollX, newScrollY);
            mDocView.requestLayout();
            invalidateVisiblePages();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isPressing() {
        return mPressing;
    }

    public boolean isDraggingHandle() {
        return mIsDraggingHandle;
    }

    /*
     * onTouchEvent:
     * When mPressing is true (selection drag is active):
     * 1. Keeps parent containers from intercepting horizontal thumb movement.
     * 2. Processes and consumes ACTION_MOVE to update selection smoothly without scroll hand-off.
     * 3. Catches ACTION_UP / ACTION_CANCEL to lock selection and reveal floating toolbar.
     */
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getAction() & MotionEvent.ACTION_MASK;
        if (mPressing) {
            // Keep parent containers from stealing touch events during text selection
            if (mDocView != null && mDocView.getParent() != null) {
                mDocView.getParent().requestDisallowInterceptTouchEvent(true);
            }

            if (action == MotionEvent.ACTION_MOVE) {
                onLongPressMoving(event);
                return true; // Consume MOVE so DocView/GestureDetector does not trigger scroll/pan
            }

            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (mDocView != null && mDocView.getParent() != null) {
                    mDocView.getParent().requestDisallowInterceptTouchEvent(false);
                }
                onLongPressRelease();
                return true; // Consume release event
            }
            return true;
        }
        return false;
    }

    /*
     * Selection Handle Dragging:
     * - onStartDrag: shows magnifier over handle position, hides floating toolbar.
     * - onDrag: updates magnifier position, syncs selection in real-time.
     * - onEndDrag: hides magnifier, updates floating action toolbar with verified text.
     */
    public void onStartDrag(DragHandle handle) {
        mIsDraggingHandle = true;
        stopAutoScroll();
        if (handle != null && handle.isSelectionKind()) {
            SOSelectionLimits limits = mDocView.getSelectionLimits();
            String text = getSelectedText();
            boolean hasSelection = (limits != null && limits.getIsActive() && !limits.getIsCaret())
                    || (text != null && !text.trim().isEmpty());
            if (hasSelection) {
                if (mSelectionCallback != null) {
                    mSelectionCallback.onSelectionStarted();
                }
                if (mMagnifierView != null) {
                    Point pos = handle.getPosition();
                    mMagnifierView.show(pos.x, pos.y);
                }
            }
        }
    }

    public void onDrag(DragHandle handle) {
        if (handle != null && handle.isSelectionKind()) {
            if (mMagnifierView != null && mMagnifierView.isShowing()) {
                Point pos = handle.getPosition();
                mMagnifierView.updatePosition(pos.x, pos.y);
            }
            mDocView.onSelectionChanged();
            invalidateVisiblePages();
        }
    }

    public void onEndDrag(final DragHandle handle) {
        mIsDraggingHandle = false;
        stopAutoScroll();
        if (handle != null && handle.isSelectionKind()) {
            if (mMagnifierView != null) {
                mMagnifierView.hide();
            }
            final Point pos = handle.getPosition();
            mDocView.onSelectionChanged();
            invalidateVisiblePages();

            mHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    boolean hasSelection = false;
                    try {
                        SOSelectionLimits limits = mDocView.getSelectionLimits();
                        if (limits != null && limits.getIsActive() && !limits.getIsCaret()) {
                            hasSelection = true;
                        } else if (mDocView.getDoc() != null && mDocView.getDoc().getSelectionCanBeCopied()) {
                            hasSelection = true;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    String text = getSelectedText();
                    Log.d(TAG, "onEndDrag: hasSelection=" + hasSelection + ", text=\"" + text + "\"");
                    if (mSelectionCallback != null) {
                        mSelectionCallback.onSelectionFinished(hasSelection, pos.x, pos.y, text);
                    }
                }
            }, 100);
        }
    }

    /*
     * Scale / Scroll / Tap Dismissals:
     * Guards gesture transitions so zooming or panning never leaves stale magnifiers or toolbars.
     */
    public boolean onScaleBegin(ScaleGestureDetector detector) {
        stopAutoScroll();
        if (mMagnifierView != null) {
            mMagnifierView.hide();
        }
        if (mSelectionCallback != null) {
            mSelectionCallback.onSelectionDismissRequested();
        }
        return false;
    }

    public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
        if (!mPressing && !mIsDraggingHandle) {
            stopAutoScroll();
            if (mMagnifierView != null && mMagnifierView.isShowing()) {
                mMagnifierView.hide();
            }
            if (mSelectionCallback != null) {
                mSelectionCallback.onSelectionDismissRequested();
            }
        }
        return false;
    }

    public void doSingleTap(float x, float y) {
        stopAutoScroll();
        if (mIsEditingSelection) {
            // Accidental single tap while editing: keep selection highlight intact
            if (mMagnifierView != null) {
                mMagnifierView.hide();
            }
            return;
        }

        boolean hadSelection = mHasSelectedText
                || (mActiveSelectionPageView != null)
                || (mCurrentSelectedText != null && !mCurrentSelectedText.trim().isEmpty());

        clearActiveSelection();
        if (mMagnifierView != null) {
            mMagnifierView.hide();
        }
        if (mSelectionCallback != null) {
            mSelectionCallback.onSelectionDismissRequested();
            if (!hadSelection) {
                mSelectionCallback.onSingleTap();
            }
        }
    }

    public void onSelectionChanged() {
        invalidateVisiblePages();
        SOSelectionLimits limits = mDocView.getSelectionLimits();
        boolean hasSelection = limits != null && limits.getIsActive() && !limits.getIsCaret();
        if (!hasSelection) {
            if (!mIsEditingSelection) {
                mActiveSelectionPageView = null;
                mCurrentSelectedText = "";
                if (mSelectionCallback != null) {
                    mSelectionCallback.onSelectionDismissRequested();
                }
            }
        }
    }

    public DocPageView getSelectedPageView() {
        if (mActiveSelectionPageView != null) {
            SOSelectionLimits limits = mActiveSelectionPageView.selectionLimits();
            if (limits != null && limits.getIsActive() && !limits.getIsCaret()) {
                return mActiveSelectionPageView;
            }
        }
        for (int i = 0; i < mDocView.getChildCount(); i++) {
            View child = mDocView.getChildAt(i);
            if (child instanceof DocPageView) {
                DocPageView pv = (DocPageView) child;
                SOSelectionLimits limits = pv.selectionLimits();
                if (limits != null && limits.getIsActive() && !limits.getIsCaret()) {
                    mActiveSelectionPageView = pv;
                    return pv;
                }
            }
        }
        return null;
    }

    public String getSelectedText() {
        DocPageView pageView = getSelectedPageView();
        if (pageView != null) {
            String text = pageView.getSelectedText();
            if (text != null && !text.trim().isEmpty()) {
                mCurrentSelectedText = text.trim();
                return mCurrentSelectedText;
            }
        }
        if (mDocView != null && mDocView.getDoc() != null) {
            try {
                String text = mDocView.getDoc().getSelectionAsText();
                if (text != null && !text.trim().isEmpty()) {
                    mCurrentSelectedText = text.trim();
                    return mCurrentSelectedText;
                }
                mDocView.getDoc().selectionCopyToClip();
                text = mDocView.getDoc().getClipboardAsText();
                if (text != null && !text.trim().isEmpty()) {
                    mCurrentSelectedText = text.trim();
                    return mCurrentSelectedText;
                }
            } catch (Exception ignored) {}
        }
        return mCurrentSelectedText != null ? mCurrentSelectedText : "";
    }

    public void invalidateVisiblePages() {
        for (int i = 0; i < mDocView.getChildCount(); i++) {
            View child = mDocView.getChildAt(i);
            if (child instanceof DocPageView) {
                child.invalidate();
            }
        }
        mDocView.invalidate();
    }
}
