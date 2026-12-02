package com.artifex.sonui.editor;

/*
 * MagnifierDocViewInterface
 * Unified interface for document viewers (PDF, DOC/DOCX, PPT/PPTX, TXT) supporting
 * localized CircularMagnifierView, interactive text selection, and smart double-tap gestures.
 */
public interface MagnifierDocViewInterface {

    interface SelectionCallback {
        void onSelectionStarted();
        void onSelectionFinished(boolean hasSelection, float lastTouchX, float lastTouchY, String selectedText);
        void onSelectionDismissRequested();
        void onSingleTap();
    }

    void setMagnifierView(CircularMagnifierView magnifierView);
    CircularMagnifierView getMagnifierView();

    void setSelectionCallback(SelectionCallback callback);

    DocPageView getSelectedPageView();
    String getSelectedText();

    void clearActiveSelection();
    void clearActiveSelection(boolean force);

    void setEditingSelection(boolean editing);
    boolean isEditingSelection();

    float getLastTouchX();
    float getLastTouchY();

    void invalidateVisiblePages();

    void performSmartZoom(float x, float y);
}
