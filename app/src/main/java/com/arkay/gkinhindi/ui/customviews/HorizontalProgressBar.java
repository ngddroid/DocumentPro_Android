package com.arkay.gkinhindi.ui.customviews;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.arkay.gkinhindi.R;

public class HorizontalProgressBar extends View {

    private static final int DEFAULT_BACKGROUND_COLOR = 1683075321;
    private static final int DEFAULT_PROGRESS_COLOR = -12942662;

    private int max = 100;
    private int progress = 0;
    private int backgroundColor;
    private int progressColor;
    private boolean useRoundRect = false;

    private int[] progressColors = null;
    private LinearGradient gradientShader = null;

    private final Paint paint;
    private final Path clipPath = new Path();
    private final RectF rectF = new RectF();

    public HorizontalProgressBar(Context context) {
        this(context, null);
    }

    public HorizontalProgressBar(Context context, @Nullable AttributeSet attributeSet) {
        this(context, attributeSet, 0);
    }

    public HorizontalProgressBar(Context context, @Nullable AttributeSet attributeSet, int defStyleAttr) {
        super(context, attributeSet, defStyleAttr);
        if (attributeSet != null) {
            TypedArray a = context.obtainStyledAttributes(attributeSet, R.styleable.HorizontalProgressBar, defStyleAttr, 0);
            try {
                this.backgroundColor = a.getColor(R.styleable.HorizontalProgressBar_hpb_colorBackground, DEFAULT_BACKGROUND_COLOR);
                this.progressColor = a.getColor(R.styleable.HorizontalProgressBar_hpb_colorProgress, DEFAULT_PROGRESS_COLOR);
                this.progress = a.getInt(R.styleable.HorizontalProgressBar_hpb_progress, 0);
                this.useRoundRect = a.getBoolean(R.styleable.HorizontalProgressBar_hpb_useRoundRect, false);

                int startColor = a.getColor(R.styleable.HorizontalProgressBar_hpb_colorProgressStart, 0);
                int endColor = a.getColor(R.styleable.HorizontalProgressBar_hpb_colorProgressEnd, 0);
                if (startColor != 0 && endColor != 0) {
                    this.progressColors = new int[]{startColor, endColor};
                }
            } finally {
                a.recycle();
            }
        } else {
            this.backgroundColor = DEFAULT_BACKGROUND_COLOR;
            this.progressColor = DEFAULT_PROGRESS_COLOR;
        }

        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShader();
    }

    private void updateShader() {
        int width = getWidth();
        if (width > 0 && progressColors != null && progressColors.length > 1) {
            gradientShader = new LinearGradient(
                    0.0f, 0.0f, (float) width, 0.0f,
                    progressColors,
                    null,
                    Shader.TileMode.CLAMP
            );
        } else {
            gradientShader = null;
        }
    }

    @Override
    public void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        float totalWidth = (float) width;
        float progressWidth = (((float) this.progress) / ((float) this.max)) * totalWidth;
        float barHeight = (float) height;

        // 1. Draw Background
        paint.setShader(null);
        paint.setColor(this.backgroundColor);

        if (this.useRoundRect) {
            float cornerRadius = barHeight / 2.0f;
            rectF.set(0.0f, 0.0f, totalWidth, barHeight);
            canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint);

            // 2. Draw Progress
            if (progressWidth > 0) {
                clipPath.reset();
                clipPath.addRect(0.0f, 0.0f, progressWidth, barHeight, Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clipPath);

                if (gradientShader != null) {
                    paint.setShader(gradientShader);
                } else {
                    paint.setColor(this.progressColor);
                }
                canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint);
                canvas.restore();
            }
        } else {
            canvas.drawRect(0.0f, 0.0f, totalWidth, barHeight, paint);

            // 2. Draw Progress
            if (progressWidth > 0) {
                if (gradientShader != null) {
                    paint.setShader(gradientShader);
                } else {
                    paint.setColor(this.progressColor);
                }
                canvas.drawRect(0.0f, 0.0f, progressWidth, barHeight, paint);
            }
        }
        paint.setShader(null);
    }

    /**
     * Sets multiple colors to create a horizontal gradient across the progress bar.
     * Can accept 2, 3, or more colors.
     * Example:
     * progressBar.setProgressColors(Color.parseColor("#009630"), Color.parseColor("#00E676"));
     *
     * @param colors Array or varargs of color ints
     */
    public void setProgressColors(int... colors) {
        if (colors != null && colors.length > 1) {
            this.progressColors = colors;
        } else if (colors != null && colors.length == 1) {
            this.progressColor = colors[0];
            this.progressColors = null;
        } else {
            this.progressColors = null;
        }
        updateShader();
        invalidate();
    }

    /**
     * Sets a two-color gradient across the progress bar.
     *
     * @param startColor Start color int (left side)
     * @param endColor   End color int (right side)
     */
    public void setProgressGradient(int startColor, int endColor) {
        setProgressColors(startColor, endColor);
    }

    public void setForegroundColor(int i) {
        this.progressColor = i;
        this.progressColors = null;
        this.gradientShader = null;
        invalidate();
    }

    public void setProgressColor(int i) {
        setForegroundColor(i);
    }

    @Override
    public void setBackgroundColor(int i) {
        this.backgroundColor = i;
        invalidate();
    }

    public int getProgress() {
        return this.progress;
    }

    public void setProgress(int i) {
        int clamped = Math.min(Math.max(0, i), this.max);
        if (this.progress != clamped) {
            this.progress = clamped;
            invalidate();
        }
    }

    public int getMax() {
        return this.max;
    }

    public void setMax(int i) {
        int validMax = Math.max(1, i);
        if (this.max != validMax) {
            this.max = validMax;
            invalidate();
        }
    }

    public void setUseRoundRect(boolean z) {
        if (this.useRoundRect != z) {
            this.useRoundRect = z;
            invalidate();
        }
    }
}
