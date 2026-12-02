package com.artifex.sonui.editor;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

/*
 * MagnifierDocPdfView
 * Custom DocPdfView for PDF documents supporting
 * CircularMagnifierView, interactive drag text selection across lines/paragraphs,
 * selection lifecycle management, and smart double-tap gestures.
 */
public class MagnifierDocPdfView extends DocPdfView implements MagnifierDocViewInterface {

    public interface SelectionCallback extends MagnifierDocViewInterface.SelectionCallback {}

    private final MagnifierGestureHelper mGestureHelper;

    public MagnifierDocPdfView(Context context) {
        super(context);
        mGestureHelper = new MagnifierGestureHelper(this);
    }

    public MagnifierDocPdfView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mGestureHelper = new MagnifierGestureHelper(this);
    }

    public MagnifierDocPdfView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        mGestureHelper = new MagnifierGestureHelper(this);
    }

    @Override
    public void setMagnifierView(CircularMagnifierView magnifierView) {
        mGestureHelper.setMagnifierView(magnifierView);
    }

    @Override
    public CircularMagnifierView getMagnifierView() {
        return mGestureHelper.getMagnifierView();
    }

    public void setSelectionCallback(SelectionCallback callback) {
        mGestureHelper.setSelectionCallback(callback);
    }

    @Override
    public void setSelectionCallback(MagnifierDocViewInterface.SelectionCallback callback) {
        mGestureHelper.setSelectionCallback(callback);
    }

    public float getLastTouchX() {
        return mGestureHelper.getLastTouchX();
    }

    public float getLastTouchY() {
        return mGestureHelper.getLastTouchY();
    }

    @Override
    public DocPageView getSelectedPageView() {
        return mGestureHelper.getSelectedPageView();
    }

    @Override
    public String getSelectedText() {
        return mGestureHelper.getSelectedText();
    }

    @Override
    public void clearActiveSelection() {
        mGestureHelper.clearActiveSelection();
    }

    @Override
    public void clearActiveSelection(boolean force) {
        mGestureHelper.clearActiveSelection(force);
    }

    @Override
    public void setEditingSelection(boolean editing) {
        mGestureHelper.setEditingSelection(editing);
    }

    @Override
    public boolean isEditingSelection() {
        return mGestureHelper.isEditingSelection();
    }

    @Override
    public void invalidateVisiblePages() {
        mGestureHelper.invalidateVisiblePages();
    }

    @Override
    public void performSmartZoom(float x, float y) {
        mGestureHelper.performSmartZoom(x, y);
    }

    @Override
    public void onLongPress(MotionEvent event) {
        mGestureHelper.onLongPress(event);
        this.mPressing = mGestureHelper.isPressing();
    }

    @Override
    public void onLongPressMoving(MotionEvent event) {
        mGestureHelper.onLongPressMoving(event);
    }

    @Override
    public void onLongPressRelease() {
        this.mPressing = false;
        mGestureHelper.onLongPressRelease();
    }

    @Override
    protected void doDoubleTap(float x, float y) {
        mGestureHelper.doDoubleTap(x, y);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mGestureHelper != null && mGestureHelper.onTouchEvent(event)) {
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public void onStartDrag(DragHandle handle) {
        super.onStartDrag(handle);
        mGestureHelper.onStartDrag(handle);
    }

    @Override
    public void onDrag(DragHandle handle) {
        super.onDrag(handle);
        mGestureHelper.onDrag(handle);
    }

    @Override
    public void onEndDrag(DragHandle handle) {
        super.onEndDrag(handle);
        mGestureHelper.onEndDrag(handle);
    }

    @Override
    public boolean onScaleBegin(ScaleGestureDetector detector) {
        mGestureHelper.onScaleBegin(detector);
        return super.onScaleBegin(detector);
    }

    @Override
    public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
        if (mGestureHelper != null && (mGestureHelper.isPressing() || mGestureHelper.isDraggingHandle())) {
            return true;
        }
        mGestureHelper.onScroll(e1, e2, distanceX, distanceY);
        return super.onScroll(e1, e2, distanceX, distanceY);
    }

    @Override
    public void doSingleTap(float x, float y) {
        super.doSingleTap(x, y);
        mGestureHelper.doSingleTap(x, y);
    }

    @Override
    public void onSelectionChanged() {
        super.onSelectionChanged();
        if (mGestureHelper != null) {
            mGestureHelper.onSelectionChanged();
        }
    }
}
