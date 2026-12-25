package com.projek.bsoilapp.ui.chart;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.projek.bsoilapp.R;
import com.projek.bsoilapp.model.SensorSample;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight line chart for the readings received during this app session.
 *
 * <p>Firebase only stores the latest sensor value, so no historical range is
 * invented. With zero samples the chart shows an empty state; with one sample it
 * shows a single point and the surrounding UI explains that more data is needed.</p>
 */
public final class SensorChartView extends View {

    private static final int ADC_MAX = 1023;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dryLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint floodLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thresholdTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lastPointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lastLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final List<SensorSample> samples = new ArrayList<>();
    private int dryLimit = 50;
    private int floodLimit = 800;

    public SensorChartView(Context context) {
        this(context, null);
    }

    public SensorChartView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SensorChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        configurePaints();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        updateContentDescription(null);
    }

    private void configurePaints() {
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(1f));
        gridPaint.setColor(ContextCompat.getColor(getContext(), R.color.stroke));

        axisTextPaint.setTextSize(sp(9f));
        axisTextPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_muted));
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);
        axisTextPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));

        int dryColor = ContextCompat.getColor(getContext(), R.color.orange_600);
        dryLinePaint.setStyle(Paint.Style.STROKE);
        dryLinePaint.setStrokeWidth(dp(1.4f));
        dryLinePaint.setColor(ColorUtils.setAlphaComponent(dryColor, 170));
        dryLinePaint.setPathEffect(new DashPathEffect(new float[]{dp(6f), dp(5f)}, 0f));

        int floodColor = ContextCompat.getColor(getContext(), R.color.royal_600);
        floodLinePaint.setStyle(Paint.Style.STROKE);
        floodLinePaint.setStrokeWidth(dp(1.4f));
        floodLinePaint.setColor(ColorUtils.setAlphaComponent(floodColor, 170));
        floodLinePaint.setPathEffect(new DashPathEffect(new float[]{dp(6f), dp(5f)}, 0f));

        thresholdTextPaint.setTextSize(sp(9f));
        thresholdTextPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        thresholdTextPaint.setTextAlign(Paint.Align.LEFT);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2.4f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(ContextCompat.getColor(getContext(), R.color.royal_600));

        fillPaint.setStyle(Paint.Style.FILL);

        pointPaint.setStyle(Paint.Style.FILL);
        pointPaint.setColor(ContextCompat.getColor(getContext(), R.color.white));

        lastPointPaint.setStyle(Paint.Style.FILL);
        lastPointPaint.setColor(ContextCompat.getColor(getContext(), R.color.royal_600));

        emptyTextPaint.setTextAlign(Paint.Align.CENTER);
        emptyTextPaint.setTextSize(sp(11f));
        emptyTextPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_muted));

        lastLabelPaint.setTextAlign(Paint.Align.RIGHT);
        lastLabelPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lastLabelPaint.setTextSize(sp(9f));
        lastLabelPaint.setColor(ContextCompat.getColor(getContext(), R.color.royal_700));
    }

    public void setChartData(@Nullable List<SensorSample> data,
                             int batasKering,
                             int batasBanjir) {
        this.samples.clear();
        if (data != null) {
            this.samples.addAll(data);
        }
        this.dryLimit = batasKering;
        this.floodLimit = batasBanjir;

        if (!this.samples.isEmpty()) {
            int last = this.samples.get(this.samples.size() - 1).getValue();
            updateContentDescription(last);
        } else {
            updateContentDescription(null);
        }
        invalidate();
    }

    private void updateContentDescription(@Nullable Integer lastValue) {
        if (lastValue == null) {
            setContentDescription(getContext().getString(R.string.chart_content_empty));
        } else {
            setContentDescription(getContext().getString(
                    R.string.chart_content_description, samples.size(), lastValue));
        }
    }

    @Override
    protected void onDraw(@Nullable Canvas canvas) {
        super.onDraw(canvas);
        if (canvas == null) {
            return;
        }

        float left = dp(34f);
        float right = getWidth() - dp(12f);
        float top = dp(24f);
        float bottom = getHeight() - dp(10f);

        if (right <= left || bottom <= top) {
            return;
        }

        float maxY = Math.max(ADC_MAX, Math.max(floodLimit, dryLimit));
        drawGrid(canvas, left, right, top, bottom, maxY);

        if (samples.isEmpty()) {
            float centerY = top + (bottom - top) / 2f;
            canvas.drawText(getContext().getString(R.string.chart_empty),
                    left + (right - left) / 2f, centerY, emptyTextPaint);
            return;
        }

        drawThreshold(canvas, left, right, top, bottom, maxY, dryLimit,
                dryLinePaint, thresholdTextPaint,
                ContextCompat.getColor(getContext(), R.color.orange_700),
                R.string.chart_threshold_dry);

        drawThreshold(canvas, left, right, top, bottom, maxY, floodLimit,
                floodLinePaint, thresholdTextPaint,
                ContextCompat.getColor(getContext(), R.color.royal_700),
                R.string.chart_threshold_flood);

        drawSeries(canvas, left, right, top, bottom, maxY);
    }

    private void drawGrid(Canvas canvas, float left, float right,
                          float top, float bottom, float maxY) {
        int lines = 4;
        Paint.FontMetrics metrics = axisTextPaint.getFontMetrics();
        for (int i = 0; i <= lines; i++) {
            float fraction = i / (float) lines;
            float y = bottom - fraction * (bottom - top);
            canvas.drawLine(left, y, right, y, gridPaint);
            int value = Math.round(fraction * maxY);
            canvas.drawText(String.valueOf(value), left - dp(7f),
                    y - (metrics.ascent + metrics.descent) / 2f, axisTextPaint);
        }
    }

    private void drawThreshold(Canvas canvas, float left, float right,
                               float top, float bottom, float maxY,
                               int value, Paint linePaint, Paint textPaint,
                               int textColor, int labelRes) {
        if (value <= 0 || value > maxY) {
            return;
        }
        float y = bottom - (value / maxY) * (bottom - top);
        canvas.drawLine(left, y, right, y, linePaint);
        textPaint.setColor(textColor);
        float textY = Math.min(bottom - dp(2f), Math.max(top + dp(9f), y - dp(4f)));
        canvas.drawText(getContext().getString(labelRes, value),
                left + dp(3f), textY, textPaint);
    }

    private void drawSeries(Canvas canvas, float left, float right,
                            float top, float bottom, float maxY) {
        int size = samples.size();
        long firstTime = samples.get(0).getTimestampMillis();
        long lastTime = samples.get(size - 1).getTimestampMillis();
        float span = lastTime - firstTime;

        Path line = new Path();
        Path fill = new Path();
        float lastX = left;
        float lastY = bottom;

        for (int i = 0; i < size; i++) {
            SensorSample sample = samples.get(i);
            float x;
            if (size == 1) {
                x = (left + right) / 2f;
            } else if (span > 0f) {
                x = left + ((sample.getTimestampMillis() - firstTime) / span) * (right - left);
            } else {
                x = left + (i / (float) (size - 1)) * (right - left);
            }
            float value = Math.max(0f, Math.min(maxY, sample.getValue()));
            float y = bottom - (value / maxY) * (bottom - top);

            if (i == 0) {
                line.moveTo(x, y);
                fill.moveTo(x, bottom);
                fill.lineTo(x, y);
            } else {
                line.lineTo(x, y);
                fill.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }

        fill.lineTo(lastX, bottom);
        fill.close();
        fillPaint.setShader(new LinearGradient(0f, top, 0f, bottom,
                ColorUtils.setAlphaComponent(
                        ContextCompat.getColor(getContext(), R.color.royal_600), 62),
                Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawPath(fill, fillPaint);
        canvas.drawPath(line, linePaint);

        for (int i = 0; i < size; i++) {
            SensorSample sample = samples.get(i);
            float x;
            if (size == 1) {
                x = (left + right) / 2f;
            } else if (span > 0f) {
                x = left + ((sample.getTimestampMillis() - firstTime) / span) * (right - left);
            } else {
                x = left + (i / (float) (size - 1)) * (right - left);
            }
            float value = Math.max(0f, Math.min(maxY, sample.getValue()));
            float y = bottom - (value / maxY) * (bottom - top);
            canvas.drawCircle(x, y, dp(4f), pointPaint);
            pointPaint.setStyle(Paint.Style.STROKE);
            pointPaint.setStrokeWidth(dp(1.6f));
            pointPaint.setColor(ContextCompat.getColor(getContext(), R.color.royal_600));
            canvas.drawCircle(x, y, dp(4f), pointPaint);
            pointPaint.setStyle(Paint.Style.FILL);
            pointPaint.setColor(ContextCompat.getColor(getContext(), R.color.white));
        }

        SensorSample last = samples.get(size - 1);
        canvas.drawCircle(lastX, lastY, dp(7f), lastPointPaint);
        canvas.drawCircle(lastX, lastY, dp(3f), pointPaint);
        canvas.drawText(getContext().getString(
                R.string.chart_last_value, last.getValue()),
                right - dp(2f), top - dp(7f), lastLabelPaint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
