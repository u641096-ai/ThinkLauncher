package org.matiasdesu.thinklauncherv2.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import org.matiasdesu.thinklauncherv2.model.StockModels;

import java.util.List;

public class StockLineChartView extends View {

    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baselinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final RectF boxRect = new RectF();

    private StockModels.StockChartData data;
    private boolean logScale = false;
    private String statusText = "";
    private int bgColor = Color.TRANSPARENT;

    public StockLineChartView(Context context) {
        super(context);
        init(context);
    }

    public StockLineChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f * density);
        borderPaint.setColor(Color.BLACK);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.2f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(Color.BLACK);

        baselinePaint.setStyle(Paint.Style.STROKE);
        baselinePaint.setStrokeWidth(1f * density);
        baselinePaint.setPathEffect(new DashPathEffect(new float[]{ 6f * density, 6f * density }, 0f));
        baselinePaint.setColor(Color.BLACK);
        baselinePaint.setAlpha(100);

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(Color.BLACK);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(12f * context.getResources().getDisplayMetrics().scaledDensity);
        textPaint.setColor(Color.BLACK);
    }

    public void setStyle(int lineColor, int backgroundColor, float textSizePx) {
        this.bgColor = backgroundColor;
        borderPaint.setColor(lineColor);
        linePaint.setColor(lineColor);
        baselinePaint.setColor(lineColor);
        baselinePaint.setAlpha(100);
        dotPaint.setColor(lineColor);
        textPaint.setColor(lineColor);
        if (textSizePx > 0f) {
            textPaint.setTextSize(textSizePx);
        }
        invalidate();
    }

    public void setData(StockModels.StockChartData data, boolean logScale) {
        this.data = data;
        this.logScale = logScale;
        this.statusText = (data == null || !data.success || data.points == null || data.points.size() < 2)
                ? (data != null && data.errorMessage != null && !data.errorMessage.isEmpty() ? "No data" : "Loading...")
                : "";
        invalidate();
    }

    public void setStatusText(String text) {
        this.statusText = text == null ? "" : text;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float halfBorder = borderPaint.getStrokeWidth() / 2f;
        boxRect.set(halfBorder, halfBorder, w - halfBorder, h - halfBorder);

        if (bgColor != Color.TRANSPARENT) {
            canvas.drawColor(bgColor);
        }
        canvas.drawRect(boxRect, borderPaint);

        if (data == null || !data.success || data.points == null || data.points.size() < 2) {
            if (!statusText.isEmpty()) {
                Paint.FontMetrics fm = textPaint.getFontMetrics();
                float cy = h / 2f - (fm.ascent + fm.descent) / 2f;
                canvas.drawText(statusText, w / 2f, cy, textPaint);
            }
            return;
        }

        List<StockModels.ChartPoint> pts = data.points;
        int n = pts.size();

        double minVal = Double.MAX_VALUE;
        double maxVal = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double c = pts.get(i).close;
            if (c <= 0.0) continue;
            double v = logScale ? Math.log(c) : c;
            if (v < minVal) minVal = v;
            if (v > maxVal) maxVal = v;
        }
        if (minVal == Double.MAX_VALUE || maxVal == -Double.MAX_VALUE) {
            return;
        }
        if (Math.abs(maxVal - minVal) < 1e-9) {
            minVal -= 1.0;
            maxVal += 1.0;
        }

        float padX = 8f * density;
        float padY = 8f * density;
        float drawW = Math.max(1f, w - padX * 2f);
        float drawH = Math.max(1f, h - padY * 2f);

        // 시작점 기준선 (기간 시작 가격 대비 상승/하락 시각 비교용 점선)
        double firstRaw = pts.get(0).close;
        if (firstRaw > 0.0) {
            double firstVal = logScale ? Math.log(firstRaw) : firstRaw;
            float baseRatio = (float) ((firstVal - minVal) / (maxVal - minVal));
            float baseY = padY + drawH * (1f - baseRatio);
            canvas.drawLine(padX, baseY, w - padX, baseY, baselinePaint);
        }

        linePath.reset();
        float lastX = padX;
        float lastY = padY + drawH / 2f;
        boolean started = false;

        for (int i = 0; i < n; i++) {
            double c = pts.get(i).close;
            if (c <= 0.0) continue;
            double v = logScale ? Math.log(c) : c;
            float x = padX + (n > 1 ? (i * drawW / (n - 1)) : 0f);
            float ratio = (float) ((v - minVal) / (maxVal - minVal));
            float y = padY + drawH * (1f - ratio);
            if (!started) {
                linePath.moveTo(x, y);
                started = true;
            } else {
                linePath.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }

        if (started) {
            canvas.drawPath(linePath, linePaint);
            canvas.drawCircle(lastX, lastY, 3.5f * density, dotPaint);
        }
    }
}
