package com.artifex.sonui.editor;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.arkay.gkinhindi.R;

/*
 * START OF NEW CODE: CircularMagnifierView (Rectangle Shape)
 * Why we use this:
 * This custom View implements a rectangular magnifier (loupe) overlay that reuses the user's
 * existing magnifier_effect_for_zooming.xml drawable (which is defined with android:shape="rectangle").
 * When the user long-presses anywhere on a PDF page, it captures and scales the content directly beneath
 * their finger while maintaining the rest of the document at its normal size (no full-page zoom).
 * It follows finger movement smoothly and disappears immediately when the touch is released or cancelled.
 */
public class CircularMagnifierView extends View {

    /*
     * OLD CODE (commented out):
     * private static final float DEFAULT_DIAMETER_DP = 125.0f; // Magnifier diameter
     * private int mSize;
     * private float mRadius;
     *
     * Why the old code was updated:
     * The old code defined a square/circle size using a single diameter and radius.
     */

    /*
     * START OF NEW CODE: Rectangle shape dimensions
     * Why we use this:
     * Rectangular dimensions (150dp x 85dp) allow reading across horizontal lines of text in PDF
     * documents much more comfortably than a circular loupe, and seamlessly match magnifier_effect_for_zooming.xml.
     */
    private static final float DEFAULT_WIDTH_DP = 150.0f; // Magnifier width
    private static final float DEFAULT_HEIGHT_DP = 85.0f; // Magnifier height
    private static final float DEFAULT_CORNER_RADIUS_DP = 6.0f; // Subtle rounded corners (0 for sharp rectangle)
    private static final float DEFAULT_FINGER_OFFSET_DP = 52.0f; // Vertical distance above touch point (clear of finger pad)
    private static final float DEFAULT_ZOOM_FACTOR = 2.0f; // 2.0x magnification

    private int mWidth;
    private int mHeight;
    private float mCornerRadius;
    private final RectF mBorderRect = new RectF();
    private int mFingerOffset;
    private float mZoomFactor = DEFAULT_ZOOM_FACTOR;

    // View to capture and magnify (typically DocPdfView)
    private View mTargetView;

    // Reusable offscreen bitmap and canvas for zero-allocation rendering on drag
    private Bitmap mBitmap;
    private Canvas mBitmapCanvas;
    private final Path mClipPath = new Path();

    // User's existing magnifier drawable (magnifier_effect_for_zooming.xml)
    private Drawable mMagnifierDrawable;

    // Border paint matching the stroke of magnifier_effect_for_zooming.xml
    private Paint mBorderPaint;

    // Optional callback for drawing additional overlays (such as custom annotation views)
    private ExtraDrawCallback mExtraDrawCallback;

    public interface ExtraDrawCallback {
        void onDrawExtras(Canvas canvas, float touchScreenX, float touchScreenY, float zoomFactor, float radius);
    }

    public CircularMagnifierView(Context context) {
        super(context);
        init(context);
    }

    public CircularMagnifierView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CircularMagnifierView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;

        /*
         * OLD CODE (commented out):
         * mSize = (int) (DEFAULT_DIAMETER_DP * density + 0.5f);
         * mRadius = mSize / 2.0f;
         * if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
         *     setOutlineProvider(new ViewOutlineProvider() {
         *         @Override
         *         public void getOutline(View view, Outline outline) {
         *             outline.setOval(0, 0, view.getWidth(), view.getHeight());
         *         }
         *     });
         *     setClipToOutline(true);
         *     setElevation(14.0f * density);
         * }
         * mBitmap = Bitmap.createBitmap(mSize, mSize, Bitmap.Config.ARGB_8888);
         *
         * Why the old code was updated:
         * Configured circular outline provider and square bitmap for circle shape.
         */

        /*
         * START OF NEW CODE: Rectangle shape initialization
         * Why we use this:
         * Initializes rectangular width, height, and corner radius, and configures a rectangular
         * ViewOutlineProvider for hardware drop shadow.
         */
        mWidth = (int) (DEFAULT_WIDTH_DP * density + 0.5f);
        mHeight = (int) (DEFAULT_HEIGHT_DP * density + 0.5f);
        mCornerRadius = DEFAULT_CORNER_RADIUS_DP * density;
        mFingerOffset = (int) (DEFAULT_FINGER_OFFSET_DP * density + 0.5f);

        // Rectangular outline provider for hardware-accelerated rectangular drop shadow
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    if (mCornerRadius > 0) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), mCornerRadius);
                    } else {
                        outline.setRect(0, 0, view.getWidth(), view.getHeight());
                    }
                }
            });
            setClipToOutline(true);
            setElevation(14.0f * density);
        }

        // Border stroke paint matching the 1.5dp, #80000000 style in magnifier_effect_for_zooming.xml
        mBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBorderPaint.setStyle(Paint.Style.STROKE);
        mBorderPaint.setStrokeWidth(1.5f * density);
        mBorderPaint.setColor(0x80000000); // 50% opacity black border

        // Load existing drawable without changing its design
        mMagnifierDrawable = ContextCompat.getDrawable(context, R.drawable.magnifier_effect_for_zooming);

        // Prepare cached offscreen bitmap for rectangle dimensions
        mBitmap = Bitmap.createBitmap(mWidth, mHeight, Bitmap.Config.ARGB_8888);
        mBitmapCanvas = new Canvas(mBitmap);

        // Start hidden
        setVisibility(GONE);
    }

    /*
     * OLD CODE (commented out):
     * @Override
     * protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
     *     setMeasuredDimension(mSize, mSize);
     * }
     *
     * Why the old code was updated:
     * Enforced square dimensions for a circular loupe.
     */

    /*
     * START OF NEW CODE: onMeasure
     * Why we use this:
     * Measures the view using distinct width and height (mWidth x mHeight) for a rectangular loupe.
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(mWidth, mHeight);
    }

    public void setTargetView(View targetView) {
        this.mTargetView = targetView;
    }

    public void setZoomFactor(float zoomFactor) {
        this.mZoomFactor = zoomFactor;
    }

    public float getZoomFactor() {
        return mZoomFactor;
    }

    public void setExtraDrawCallback(ExtraDrawCallback callback) {
        this.mExtraDrawCallback = callback;
    }

    /**
     * Shows the magnifier loupe centered above the touch point (docX, docY) in targetView coordinate space.
     */
    public void show(float docX, float docY) {
        setVisibility(VISIBLE);
        bringToFront();
        updatePosition(docX, docY);
    }

    /*
     * OLD CODE (commented out):
     * public void updatePosition(float docX, float docY) {
     *     if (mTargetView == null || !(getParent() instanceof View)) return;
     *     float centerX = docX;
     *     float centerY = docY - mRadius - mFingerOffset;
     *     if (centerY - mRadius < 0) centerY = docY + mRadius + mFingerOffset;
     *     int parentWidth = ((View) getParent()).getWidth();
     *     if (parentWidth > 0) {
     *         if (centerX - mRadius < 0) centerX = mRadius;
     *         else if (centerX + mRadius > parentWidth) centerX = parentWidth - mRadius;
     *     }
     *     setX(centerX - mRadius);
     *     setY(centerY - mRadius);
     *     renderContent(docX, docY);
     *     invalidate();
     * }
     *
     * Why the old code was updated:
     * In the old code, docX and docY were assumed to map directly to the parent overlay coordinates,
     * and did not account for differences in window offsets between mTargetView and its parent container,
     * or provide absolute screen coordinates needed to locate child pages on page 2+.
     */

    /*
     * START OF NEW CODE: updatePosition
     * Why we use this:
     * Computes exact window/screen coordinates (touchScreenX, touchScreenY) for touch point,
     * maps the loupe position accurately within parent container bounds, and passes the screen coordinates
     * to renderContent() so all pages (Page 1, Page 2, Page N) render smoothly under the finger.
     */
    public void updatePosition(float docX, float docY) {
        if (mTargetView == null || !(getParent() instanceof View)) {
            return;
        }

        View parent = (View) getParent();
        int[] targetLoc = new int[2];
        mTargetView.getLocationInWindow(targetLoc);
        int[] parentLoc = new int[2];
        parent.getLocationInWindow(parentLoc);

        // Compute exact window/screen coordinates of the touch point
        float touchScreenX = docX + targetLoc[0];
        float touchScreenY = docY + targetLoc[1];

        // Map touch point from targetView coordinates to parent container coordinates
        float rootTouchX = touchScreenX - parentLoc[0];
        float rootTouchY = touchScreenY - parentLoc[1];

        /*
         * OLD CODE (commented out):
         * float centerX = rootTouchX;
         * float centerY = rootTouchY - mRadius - mFingerOffset;
         * if (centerY - mRadius < 0) {
         *     centerY = rootTouchY + mRadius + mFingerOffset;
         * }
         * int parentWidth = parent.getWidth();
         * if (parentWidth > 0) {
         *     if (centerX - mRadius < 0) {
         *         centerX = mRadius;
         *     } else if (centerX + mRadius > parentWidth) {
         *         centerX = parentWidth - mRadius;
         *     }
         * }
         * setX(centerX - mRadius);
         * setY(centerY - mRadius);
         *
         * Why the old code was updated:
         * Calculated bounds using circle radius (mRadius).
         */

        /*
         * START OF NEW CODE: Rectangle updatePosition
         * Why we use this:
         * Horizontally centers the rectangular loupe over the finger (viewLeft = rootTouchX - mWidth / 2.0f)
         * and places it above the finger (viewTop = rootTouchY - mHeight - mFingerOffset) with boundary flip and clamp.
         */
        float density = getContext().getResources().getDisplayMetrics().density;
        float margin = 8.0f * density;
        int parentWidth = parent.getWidth();
        int parentHeight = parent.getHeight();

        float viewLeft = rootTouchX - mWidth / 2.0f;
        float viewTop = rootTouchY - mHeight - mFingerOffset;

        // Boundary check: If touch is too close to top of screen, flip loupe below finger with safe clearance
        if (viewTop < margin) {
            viewTop = rootTouchY + mFingerOffset;
        }

        // Boundary check: Prevent magnifier from clipping outside horizontal edges of parent
        if (parentWidth > 0) {
            viewLeft = Math.max(margin, Math.min(viewLeft, parentWidth - mWidth - margin));
        }

        // Boundary check: Prevent magnifier from clipping outside vertical edges of parent
        if (parentHeight > 0) {
            viewTop = Math.max(margin, Math.min(viewTop, parentHeight - mHeight - margin));
        }

        // Apply position
        setX(viewLeft);
        setY(viewTop);

        // Render magnified content using absolute screen coordinates
        renderContent(touchScreenX, touchScreenY);

        invalidate();
    }

    /**
     * Hides the magnifier immediately when touch ends or is cancelled.
     */
    public void hide() {
        setVisibility(GONE);
    }

    public boolean isShowing() {
        return getVisibility() == VISIBLE;
    }

    /*
     * OLD CODE (commented out):
     * private void renderContent(float docX, float docY) {
     *     if (mTargetView == null) return;
     *     mBitmap.eraseColor(Color.WHITE);
     *     mBitmapCanvas.save();
     *     mBitmapCanvas.translate(mRadius, mRadius);
     *     mBitmapCanvas.scale(mZoomFactor, mZoomFactor);
     *     mBitmapCanvas.translate(-docX, -docY);
     *     mTargetView.draw(mBitmapCanvas);
     *     if (mExtraDrawCallback != null) {
     *         mExtraDrawCallback.onDrawExtras(mBitmapCanvas, docX, docY, mZoomFactor, mRadius);
     *     }
     *     mBitmapCanvas.restore();
     * }
     *
     * Why the old code caused the white background bug on page 2+:
     * 1. mTargetView (DocView) is a scrollable AdapterView. When scrolled down to page 2+, its mScrollY
     *    becomes large (e.g. 1500px - 3000px).
     * 2. When calling mTargetView.draw(mBitmapCanvas), Android's ViewGroup.dispatchDraw() enforces
     *    clipToPadding by calling canvas.clipRect(mScrollX, mScrollY, mScrollX + width, mScrollY + height).
     *    Because mBitmapCanvas is only 125x125px, clipping with mScrollY (> 125px) produces an empty
     *    clip rectangle, which causes Android's Canvas to reject and skip drawing all children!
     * 3. Additionally, docY was only viewport-relative, but page 2's child view is laid out at its
     *    absolute scroll top (e.g. 2000px), causing it to be drawn thousands of pixels off the bitmap.
     * As a result, page 2 content was never drawn and the loupe displayed only the blank white background.
     */

    /*
     * START OF NEW CODE: renderContent (Rectangle shape)
     * Why we use this:
     * Instead of drawing the entire scrollable DocView ViewGroup (which applies mScrollY clipping),
     * we iterate through its child DocPageView instances and draw them directly.
     * We calculate each child page view's exact screen position using getLocationInWindow().
     * The child's relative offset to the touch point is (childLoc[0] - touchScreenX, childLoc[1] - touchScreenY).
     * We translate the canvas origin to the center of the rectangle (mWidth / 2, mHeight / 2) so the touch
     * point is accurately magnified in the middle of the rectangular loupe across all pages!
     */
    private void renderContent(float touchScreenX, float touchScreenY) {
        if (mTargetView == null) {
            return;
        }

        /*
         * OLD CODE (commented out):
         * if (mBitmap == null || mBitmap.isRecycled()) {
         *     mBitmap = Bitmap.createBitmap(mSize, mSize, Bitmap.Config.ARGB_8888);
         *     mBitmapCanvas = new Canvas(mBitmap);
         * }
         * mBitmapCanvas.translate(mRadius, mRadius);
         *
         * Why the old code was updated:
         * Used square bitmap and circular radius translation origin.
         */

        /*
         * START OF NEW CODE: Rectangle renderContent origin
         * Why we use this:
         * Allocates rectangular bitmap (mWidth x mHeight) and moves origin to (mWidth / 2, mHeight / 2).
         */
        if (mBitmap == null || mBitmap.isRecycled() || mBitmap.getWidth() != mWidth || mBitmap.getHeight() != mHeight) {
            mBitmap = Bitmap.createBitmap(mWidth, mHeight, Bitmap.Config.ARGB_8888);
            mBitmapCanvas = new Canvas(mBitmap);
        }

        // 1. Erase background to clean white (matching PDF page background)
        mBitmap.eraseColor(Color.WHITE);

        mBitmapCanvas.save();
        // 2. Move coordinate origin to center of rectangle magnifier
        mBitmapCanvas.translate(mWidth / 2.0f, mHeight / 2.0f);
        // 3. Zoom into the content
        mBitmapCanvas.scale(mZoomFactor, mZoomFactor);

        // 4. Draw each visible child DocPageView directly to bypass ViewGroup mScrollY clipping
        if (mTargetView instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) mTargetView;
            int childCount = viewGroup.getChildCount();
            for (int i = 0; i < childCount; i++) {
                View child = viewGroup.getChildAt(i);
                if (child.getVisibility() == VISIBLE) {
                    int[] childLoc = new int[2];
                    child.getLocationInWindow(childLoc);

                    // Child position relative to the touch point on screen
                    float childRelX = childLoc[0] - touchScreenX;
                    float childRelY = childLoc[1] - touchScreenY;

                    mBitmapCanvas.save();
                    mBitmapCanvas.translate(childRelX, childRelY);
                    child.draw(mBitmapCanvas);
                    mBitmapCanvas.restore();
                }
            }
        } else {
            int[] targetLoc = new int[2];
            mTargetView.getLocationInWindow(targetLoc);
            float targetRelX = targetLoc[0] - touchScreenX;
            float targetRelY = targetLoc[1] - touchScreenY;

            mBitmapCanvas.save();
            mBitmapCanvas.translate(targetRelX, targetRelY);
            mTargetView.draw(mBitmapCanvas);
            mBitmapCanvas.restore();
        }

        // 5. Draw any custom annotation overlays if present
        if (mExtraDrawCallback != null) {
            mExtraDrawCallback.onDrawExtras(mBitmapCanvas, touchScreenX, touchScreenY, mZoomFactor, mHeight / 2.0f);
        }

        mBitmapCanvas.restore();
    }

    /*
     * OLD CODE (commented out):
     * @Override
     * protected void onDraw(Canvas canvas) {
     *     super.onDraw(canvas);
     *     mClipPath.reset();
     *     mClipPath.addCircle(mRadius, mRadius, mRadius, Path.Direction.CW);
     *     // mClipPath.addRect(0f,0f,Path.Direction.CW);
     *     canvas.save();
     *     canvas.clipPath(mClipPath);
     *     if (mBitmap != null && !mBitmap.isRecycled()) {
     *         canvas.drawBitmap(mBitmap, 0.0f, 0.0f, null);
     *     }
     *     if (mMagnifierDrawable != null) {
     *         mMagnifierDrawable.setBounds(0, 0, getWidth(), getHeight());
     *         mMagnifierDrawable.draw(canvas);
     *     }
     *     canvas.drawCircle(mRadius, mRadius, mRadius - mBorderPaint.getStrokeWidth() / 2.0f, mBorderPaint);
     *     canvas.restore();
     * }
     *
     * Why the old code was updated:
     * The old code clipped the canvas into a circle and drew a circular border ring.
     */

    /*
     * START OF NEW CODE: onDraw (Rectangle Shape)
     * Why we use this:
     * Clips the canvas to a rectangle (or rounded rectangle) using Path.addRoundRect/addRect,
     * draws the magnified rectangular content, draws the user's rectangle drawable (magnifier_effect_for_zooming.xml),
     * and draws the matching rectangular border stroke.
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // 1. Rectangular clipping path
        mClipPath.reset();
        if (mCornerRadius > 0) {
            mClipPath.addRoundRect(0, 0, getWidth(), getHeight(), mCornerRadius, mCornerRadius, Path.Direction.CW);
        } else {
            mClipPath.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        }
        canvas.save();
        canvas.clipPath(mClipPath);

        // 2. Draw the magnified content bitmap
        if (mBitmap != null && !mBitmap.isRecycled()) {
            canvas.drawBitmap(mBitmap, 0.0f, 0.0f, null);
        }

        // 3. Reuse user's existing drawable without changing its design
        if (mMagnifierDrawable != null) {
            mMagnifierDrawable.setBounds(0, 0, getWidth(), getHeight());
            mMagnifierDrawable.draw(canvas);
        }

        // 4. Draw rectangular border stroke
        float halfStroke = mBorderPaint.getStrokeWidth() / 2.0f;
        if (mCornerRadius > 0) {
            mBorderRect.set(halfStroke, halfStroke, getWidth() - halfStroke, getHeight() - halfStroke);
            canvas.drawRoundRect(mBorderRect, mCornerRadius, mCornerRadius, mBorderPaint);
        } else {
            canvas.drawRect(halfStroke, halfStroke, getWidth() - halfStroke, getHeight() - halfStroke, mBorderPaint);
        }

        canvas.restore();
    }

    /*
     * START OF NEW CODE: Dimension and CornerRadius setters
     * Why we use this:
     * Allows dynamically configuring rectangular magnifier dimensions and corner radius.
     */
    public void setMagnifierSize(int widthDp, int heightDp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        mWidth = (int) (widthDp * density + 0.5f);
        mHeight = (int) (heightDp * density + 0.5f);
        if (mBitmap != null && !mBitmap.isRecycled()) {
            mBitmap.recycle();
            mBitmap = null;
        }
        requestLayout();
        invalidate();
    }

    public void setCornerRadius(float cornerRadiusDp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        mCornerRadius = cornerRadiusDp * density;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mBitmap != null && !mBitmap.isRecycled()) {
            mBitmap.recycle();
            mBitmap = null;
            mBitmapCanvas = null;
        }
    }
}
