package com.projek.bsoilapp.ui.gauge;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.projek.bsoilapp.R;

import java.util.Locale;

/**
 * 240-degree gauge with an animated arc, tick marks and a moving dot indicator.
 * Displays the raw ADC value, never a percentage.
 */
public final class SoilGaugeView extends View {

    private static final float START_ANGLE = 150f;
    private static final float SWEEP_ANGLE = 240f;
    private static final int TICK_INTERVALS = 40;
    private static final int ADC_MAX = 1023;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgeLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF arcBounds = new RectF();

    private final float strokeWidth;
    private final float tickOuterOffset;
    private final float tickInnerOffset;

    private float centerX;
    private float centerY;
    private float radius;

    private float displayedValue;
    private int targetValue;
    private boolean hasValue;
    private String conditionLabel = "";
    private int accentColor;
    private int mutedColor;
    private int trackColor;
    private int navigationNavy;

    private ValueAnimator animator;

    public SoilGaugeView(Context context) {
        this(context, null);
    }

    public SoilGaugeView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SoilGaugeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        strokeWidth = dp(12f);
        tickOuterOffset = dp(22f);
        tickInnerOffset = dp(15f);
        accentColor = ContextCompat.getColor(context, R.color.text_muted);
        mutedColor = ContextCompat.getColor(context, R.color.text_muted);
        trackColor = ContextCompat.getColor(context, R.color.stroke);
        navigationNavy = ContextCompat.getColor(context, R.color.navy_900);

        configurePaints();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription(context.getString(R.string.gauge_content_description_empty));
    }

    private void configurePaints() {
        Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(trackColor);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(accentColor);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeWidth(dp(1.4f));
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        tickPaint.setColor(ContextCompat.getColor(getContext(), R.color.stroke_strong));

        tickActivePaint.setStyle(Paint.Style.STROKE);
        tickActivePaint.setStrokeWidth(dp(2f));
        tickActivePaint.setStrokeCap(Paint.Cap.ROUND);
        tickActivePaint.setColor(accentColor);

        needlePaint.setStyle(Paint.Style.STROKE);
        needlePaint.setStrokeWidth(dp(3f));
        needlePaint.setStrokeCap(Paint.Cap.ROUND);
        needlePaint.setColor(ColorUtils.setAlphaComponent(accentColor, 150));

        dotHaloPaint.setStyle(Paint.Style.FILL);
        dotHaloPaint.setColor(ColorUtils.setAlphaComponent(accentColor, 38));

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(ContextCompat.getColor(getContext(), R.color.white));

        dotInnerPaint.setStyle(Paint.Style.FILL);
        dotInnerPaint.setColor(accentColor);

        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(bold);
        valuePaint.setTextSize(sp(45f));
        valuePaint.setColor(navigationNavy);

        unitPaint.setTextAlign(Paint.Align.CENTER);
        unitPaint.setTypeface(medium);
        unitPaint.setTextSize(sp(10f));
        unitPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        unitPaint.setLetterSpacing(0.16f);

        pillPaint.setStyle(Paint.Style.FILL);

        pillTextPaint.setTextAlign(Paint.Align.CENTER);
        pillTextPaint.setTypeface(bold);
        pillTextPaint.setTextSize(sp(9f));
        pillTextPaint.setLetterSpacing(0.1f);

        edgeLabelPaint.setTextAlign(Paint.Align.CENTER);
        edgeLabelPaint.setTypeface(regular);
        edgeLabelPaint.setTextSize(sp(10f));
        edgeLabelPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_muted));
    }

    /**
     * Updates the gauge. {@code rawValue} is an ESP8266 ADC reading (0–1023).
     */
    public void setGaugeData(boolean hasValue,
                             int rawValue,
                             @Nullable String condition,
                             int accentColor,
                             boolean animate) {
        boolean previousValueState = this.hasValue;
        int previousTarget = this.targetValue;
        String previousCondition = this.conditionLabel;
        String nextCondition = condition == null ? "" : condition.trim();
        boolean sameReading = this.hasValue == hasValue
                && previousTarget == Math.max(0, rawValue)
                && TextUtils.equals(previousCondition, nextCondition);

        this.hasValue = hasValue;
        this.targetValue = Math.max(0, rawValue);
        this.conditionLabel = nextCondition;
        this.accentColor = accentColor;

        progressPaint.setColor(accentColor);
        needlePaint.setColor(ColorUtils.setAlphaComponent(accentColor, 150));
        tickActivePaint.setColor(accentColor);
        dotHaloPaint.setColor(ColorUtils.setAlphaComponent(accentColor, 38));
        dotInnerPaint.setColor(accentColor);

        if (hasValue) {
            setContentDescription(getContext().getString(
                    R.string.gauge_content_description,
                    targetValue,
                    conditionLabel));
        } else {
            setContentDescription(getContext().getString(
                    R.string.gauge_content_description_empty));
        }

        if (sameReading) {
            invalidate();
            return;
        }

        if (animator != null) {
            animator.cancel();
        }

        if (!hasValue) {
            displayedValue = 0f;
            invalidate();
            return;
        }

        float clampedTarget = Math.min(targetValue, ADC_MAX);
        if (!animate) {
            displayedValue = clampedTarget;
            invalidate();
            return;
        }

        if (!previousValueState) {
            displayedValue = 0f;
        }

        animator = ValueAnimator.ofFloat(displayedValue, clampedTarget);
        animator.setDuration(900L);
        animator.setInterpolator(new DecelerateInterpolator(1.8f));
        animator.addUpdateListener(animation -> {
            displayedValue = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        centerX = w / 2f;
        centerY = h * 0.53f;
        radius = Math.min(w * 0.40f, h * 0.37f);
        arcBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (radius <= 0f) {
            return;
        }

        canvas.drawArc(arcBounds, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        float fraction = hasValue
                ? Math.min(1f, Math.max(0f, displayedValue / ADC_MAX))
                : 0f;

        if (hasValue && fraction > 0f) {
            canvas.drawArc(arcBounds, START_ANGLE, fraction * SWEEP_ANGLE, false, progressPaint);
        }

        drawTicks(canvas, fraction);
        drawEdgeLabels(canvas);
        if (hasValue) {
            drawIndicator(canvas, fraction);
        }
        drawCenterContent(canvas);
    }

    private void drawTicks(Canvas canvas, float fraction) {
        float step = SWEEP_ANGLE / TICK_INTERVALS;
        float activeLimit = fraction * TICK_INTERVALS;

        for (int i = 0; i <= TICK_INTERVALS; i++) {
            float angle = START_ANGLE + step * i;
            double radians = Math.toRadians(angle);
            float cos = (float) Math.cos(radians);
            float sin = (float) Math.sin(radians);
            float outer = radius + tickOuterOffset;
            float inner = radius + (i % 5 == 0 ? tickInnerOffset : tickOuterOffset - dp(4f));

            Paint paint = (hasValue && i <= activeLimit) ? tickActivePaint : tickPaint;
            canvas.drawLine(
                    centerX + cos * inner,
                    centerY + sin * inner,
                    centerX + cos * outer,
                    centerY + sin * outer,
                    paint);
        }
    }

    private void drawEdgeLabels(Canvas canvas) {
        float offset = radius + dp(38f);
        double leftRadians = Math.toRadians(START_ANGLE);
        double rightRadians = Math.toRadians(START_ANGLE + SWEEP_ANGLE);

        canvas.drawText("0",
                centerX + (float) Math.cos(leftRadians) * offset,
                centerY + (float) Math.sin(leftRadians) * offset,
                edgeLabelPaint);
        canvas.drawText(String.valueOf(ADC_MAX),
                centerX + (float) Math.cos(rightRadians) * offset,
                centerY + (float) Math.sin(rightRadians) * offset,
                edgeLabelPaint);
    }

    private void drawIndicator(Canvas canvas, float fraction) {
        float angle = START_ANGLE + fraction * SWEEP_ANGLE;
        double radians = Math.toRadians(angle);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);

        float innerX = centerX + cos * (radius - dp(30f));
        float innerY = centerY + sin * (radius - dp(30f));
        float outerX = centerX + cos * (radius - dp(5f));
        float outerY = centerY + sin * (radius - dp(5f));
        canvas.drawLine(innerX, innerY, outerX, outerY, needlePaint);

        float dotX = centerX + cos * radius;
        float dotY = centerY + sin * radius;
        canvas.drawCircle(dotX, dotY, dp(13f), dotHaloPaint);
        canvas.drawCircle(dotX, dotY, dp(8f), dotPaint);
        canvas.drawCircle(dotX, dotY, dp(4.8f), dotInnerPaint);
    }

    private void drawCenterContent(Canvas canvas) {
        String valueText = hasValue
                ? String.valueOf(Math.round(displayedValue))
                : getContext().getString(R.string.gauge_no_reading);

        Paint.FontMetrics valueMetrics = valuePaint.getFontMetrics();
        float valueBaseline = centerY + 4f - (valueMetrics.ascent + valueMetrics.descent) / 2f;
        canvas.drawText(valueText, centerX, valueBaseline, valuePaint);
        canvas.drawText(getContext().getString(R.string.gauge_adc_label),
                centerX,
                valueBaseline + dp(25f),
                unitPaint);

        String label = hasValue && !conditionLabel.isEmpty()
                ? conditionLabel.toUpperCase(new Locale("id", "ID"))
                : getContext().getString(R.string.gauge_waiting).toUpperCase(new Locale("id", "ID"));

        float pillPaddingH = dp(13f);
        float pillPaddingV = dp(5.5f);
        float textWidth = pillTextPaint.measureText(label);
        Paint.FontMetrics pillMetrics = pillTextPaint.getFontMetrics();
        float textHeight = pillMetrics.descent - pillMetrics.ascent;
        float pillWidth = textWidth + pillPaddingH * 2f;
        float pillHeight = textHeight + pillPaddingV * 2f;
        float pillTop = centerY + dp(47f);
        RectF pillRect = new RectF(
                centerX - pillWidth / 2f,
                pillTop,
                centerX + pillWidth / 2f,
                pillTop + pillHeight);

        int pillTextColor = hasValue ? accentColor : mutedColor;
        int pillBackground = ColorUtils.setAlphaComponent(pillTextColor, hasValue ? 30 : 20);
        pillPaint.setColor(pillBackground);
        pillTextPaint.setColor(pillTextColor);
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillPaint);
        float pillBaseline = pillTop + (pillHeight - (pillMetrics.ascent + pillMetrics.descent)) / 2f;
        canvas.drawText(label, centerX, pillBaseline, pillTextPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
