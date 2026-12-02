package com.arkay.gkinhindi.photopick.internal.ui.widget;

import android.content.Context;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.view.GestureDetectorCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

/*
 * START OF NEW CODE: DragSelectTouchListener
 * Why we use this:
 * This listener handles drag-to-select (selection brush) gestures across RecyclerView grid items.
 * When a user long-presses an image, it activates continuous brush selection mode. As the user
 * drags their finger across images, items under the touch path are selected continuously.
 * It also supports smooth auto-scrolling when dragging near top or bottom edges of the list.
 */
public class DragSelectTouchListener implements RecyclerView.OnItemTouchListener {

    public interface OnDragSelectListener {
        /**
         * Called when an item position is brushed over by the drag gesture.
         *
         * @param position Adapter position of the item to select.
         */
        void onSelectIndex(int position);
    }

    private static final int DEFAULT_AUTO_SCROLL_DISTANCE_DP = 16;
    private static final int DEFAULT_AUTO_SCROLL_HOTSPOT_DP = 50;

    private final OnDragSelectListener mSelectListener;
    private final GestureDetectorCompat mGestureDetector;
    private RecyclerView mRecyclerView;

    private boolean mIsActive = false;
    private int mLastPosition = RecyclerView.NO_POSITION;
    private float mLastX = -1f;
    private float mLastY = -1f;

    private final int mAutoScrollThreshold;
    private final int mMaxScrollDistance;
    private int mScrollDistance = 0;
    private boolean mIsAutoScrolling = false;
    private final float mDensity;

    private final Runnable mAutoScrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!mIsActive || mRecyclerView == null) {
                mIsAutoScrolling = false;
                return;
            }

            if (mScrollDistance != 0) {
                mRecyclerView.scrollBy(0, mScrollDistance);
                if (mLastX >= 0 && mLastY >= 0) {
                    processTouch(mLastX, mLastY);
                }
                ViewCompat.postOnAnimation(mRecyclerView, this);
            } else {
                mIsAutoScrolling = false;
            }
        }
    };

    public DragSelectTouchListener(Context context, OnDragSelectListener selectListener) {
        this.mSelectListener = selectListener;
        this.mDensity = context.getResources().getDisplayMetrics().density;
        this.mAutoScrollThreshold = (int) (DEFAULT_AUTO_SCROLL_HOTSPOT_DP * mDensity + 0.5f);
        this.mMaxScrollDistance = (int) (DEFAULT_AUTO_SCROLL_DISTANCE_DP * mDensity + 0.5f);

        this.mGestureDetector = new GestureDetectorCompat(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public void onLongPress(@NonNull MotionEvent e) {
                if (mRecyclerView == null || mIsActive) {
                    return;
                }

                View child = mRecyclerView.findChildViewUnder(e.getX(), e.getY());
                if (child != null) {
                    int position = mRecyclerView.getChildAdapterPosition(child);
                    if (position != RecyclerView.NO_POSITION) {
                        startDragSelection(position);
                    }
                }
            }
        });
    }

    /**
     * Activates drag selection mode starting at the specified adapter position.
     */
    public void startDragSelection(int initialPosition) {
        if (mIsActive) {
            return;
        }

        mIsActive = true;
        mLastPosition = initialPosition;

        if (mSelectListener != null && initialPosition != RecyclerView.NO_POSITION) {
            mSelectListener.onSelectIndex(initialPosition);
        }

        if (mRecyclerView != null) {
            mRecyclerView.getParent().requestDisallowInterceptTouchEvent(true);
            mRecyclerView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
    }

    public boolean isDragSelectActive() {
        return mIsActive;
    }

    public void stopDragSelection() {
        mIsActive = false;
        mLastPosition = RecyclerView.NO_POSITION;
        mLastX = -1f;
        mLastY = -1f;
        mScrollDistance = 0;

        if (mRecyclerView != null) {
            mRecyclerView.removeCallbacks(mAutoScrollRunnable);
        }
        mIsAutoScrolling = false;
    }

    @Override
    public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        this.mRecyclerView = rv;

        if (!mIsActive) {
            mGestureDetector.onTouchEvent(e);
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                mLastX = e.getX();
                mLastY = e.getY();
            }
            return mIsActive;
        }

        return true;
    }

    @Override
    public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        this.mRecyclerView = rv;

        if (!mIsActive) {
            return;
        }

        int action = e.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_MOVE:
                // Process historical points for maximum smoothness on high-refresh-rate displays
                int historySize = e.getHistorySize();
                for (int h = 0; h < historySize; h++) {
                    processTouch(e.getHistoricalX(h), e.getHistoricalY(h));
                }
                processTouch(e.getX(), e.getY());
                handleAutoScroll(e.getY());
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                stopDragSelection();
                break;

            default:
                break;
        }
    }

    @Override
    public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {
        // No-op
    }

    /**
     * Processes touch coordinates, selecting items that lie directly on the brush trajectory.
     */
    private void processTouch(float x, float y) {
        if (!mIsActive || mRecyclerView == null) {
            return;
        }

        // Interpolate along movement vector if the finger moved significantly between frames
        if (mLastX >= 0 && mLastY >= 0) {
            float dx = x - mLastX;
            float dy = y - mLastY;
            float distance = (float) Math.hypot(dx, dy);
            float stepDistance = 20.0f * mDensity; // sample every 20dp along the brush stroke

            if (distance > stepDistance) {
                int steps = (int) (distance / stepDistance);
                for (int s = 1; s <= steps; s++) {
                    float ix = mLastX + dx * (s / (float) steps);
                    float iy = mLastY + dy * (s / (float) steps);
                    checkAndSelectItemAt(ix, iy);
                }
            }
        }

        checkAndSelectItemAt(x, y);
        mLastX = x;
        mLastY = y;
    }

    private void checkAndSelectItemAt(float x, float y) {
        if (mRecyclerView == null) {
            return;
        }

        View child = mRecyclerView.findChildViewUnder(x, y);
        if (child != null) {
            int position = mRecyclerView.getChildAdapterPosition(child);
            if (position != RecyclerView.NO_POSITION && position != mLastPosition) {
                mLastPosition = position;
                if (mSelectListener != null) {
                    mSelectListener.onSelectIndex(position);
                }
            }
        }
    }

    /**
     * Automatically scrolls the RecyclerView when the user drags near the top or bottom edge.
     */
    private void handleAutoScroll(float y) {
        if (mRecyclerView == null) {
            return;
        }

        int height = mRecyclerView.getHeight();
        if (height <= 0) {
            return;
        }

        int topHotspot = mAutoScrollThreshold;
        int bottomHotspot = height - mAutoScrollThreshold;

        if (y < topHotspot) {
            float ratio = (topHotspot - y) / (float) topHotspot;
            ratio = Math.max(0.2f, Math.min(1.0f, ratio));
            mScrollDistance = -(int) (mMaxScrollDistance * ratio);
            startAutoScrollIfNeeded();
        } else if (y > bottomHotspot) {
            float ratio = (y - bottomHotspot) / (float) (height - bottomHotspot);
            ratio = Math.max(0.2f, Math.min(1.0f, ratio));
            mScrollDistance = (int) (mMaxScrollDistance * ratio);
            startAutoScrollIfNeeded();
        } else {
            mScrollDistance = 0;
        }
    }

    private void startAutoScrollIfNeeded() {
        if (!mIsAutoScrolling && mScrollDistance != 0) {
            mIsAutoScrolling = true;
            ViewCompat.postOnAnimation(mRecyclerView, mAutoScrollRunnable);
        }
    }
}
