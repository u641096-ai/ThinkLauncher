package org.matiasdesu.thinklauncherv2.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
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
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final RectF boxRect = new RectF();

    private StockModels.StockChartData data;
    private boolean logScale = false;
    private String statusText = "";
    private int bgColor = Color.TRANSPARENT;
    private boolean showBorder = true;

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

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(Color.BLACK);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(12f * context.getResources().getDisplayMetrics().scaledDensity);
        textPaint.setColor(Color.BLACK);
    }

    public void setShowBorder(boolean show) {
        this.showBorder = show;
        invalidate();
    }

    public void setStyle(int lineColor, int backgroundColor, float textSizePx) {
        this.bgColor = backgroundColor;
        borderPaint.setColor(lineColor);
        linePaint.setColor(lineColor);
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
        if (showBorder) {
            canvas.drawRect(boxRect, borderPaint);
        }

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

        // 시간축: [현재 - 표시기간, 현재] 로 고정한다.
        // 같은 기간을 설정한 차트끼리는 타임라인이 동일해져 비교할 수 있고,
        // 상장일이 짧아 데이터가 부족한 종목은 오른쪽 구간에만 그려진다.
        long endSec = System.currentTimeMillis() / 1000L;
        long startSec = endSec - StockModels.rangeToSeconds(data.range);
        double spanSec = Math.max(1L, endSec - startSec);

        // 세로 범위는 표시 구간 안의 값만 기준으로 계산
        double minVal = Double.MAX_VALUE;
        double maxVal = -Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            StockModels.ChartPoint pt = pts.get(i);
            if (pt.close <= 0.0 || pt.timestampSec < startSec) continue;
            double v = logScale ? Math.log(pt.close) : pt.close;
            if (v < minVal) minVal = v;
            if (v > maxVal) maxVal = v;
        }
        if (minVal == Double.MAX_VALUE || maxVal == -Double.MAX_VALUE) {
            // 표시 구간 안에 점이 없으면 전체 점 기준으로 대체
            for (int i = 0; i < n; i++) {
                double c = pts.get(i).close;
                if (c <= 0.0) continue;
                double v = logScale ? Math.log(c) : c;
                if (v < minVal) minVal = v;
                if (v > maxVal) maxVal = v;
            }
        }
        if (minVal == Double.MAX_VALUE || maxVal == -Double.MAX_VALUE) {
            return;
        }
        if (Math.abs(maxVal - minVal) < 1e-9) {
            minVal -= 1.0;
            maxVal += 1.0;
        }

        // 좌측 텍스트와 붙어 보이도록 왼쪽 여백은 최소화
        float padL = 2f * density;
        float padR = 7f * density;
        float padY = 8f * density;
        float drawW = Math.max(1f, w - padL - padR);
        float drawH = Math.max(1f, h - padY * 2f);

        linePath.reset();
        float lastX = padL;
        float lastY = padY + drawH / 2f;
        boolean started = false;

        for (int i = 0; i < n; i++) {
            StockModels.ChartPoint pt = pts.get(i);
            double c = pt.close;
            if (c <= 0.0) continue;
            double v = logScale ? Math.log(c) : c;
            float x = padL + (float) ((pt.timestampSec - startSec) / spanSec * drawW);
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
            canvas.save();
            canvas.clipRect(0f, 0f, w, h);
            canvas.drawPath(linePath, linePaint);
            canvas.drawCircle(Math.min(lastX, w - 1f), lastY, 3.5f * density, dotPaint);
            canvas.restore();
        }
    }
}
