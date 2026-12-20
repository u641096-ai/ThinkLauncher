package org.matiasdesu.thinklauncherv2.views;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.matiasdesu.thinklauncherv2.model.StockModels;
import org.matiasdesu.thinklauncherv2.utils.FontHelper;
import org.matiasdesu.thinklauncherv2.utils.StockDataFetcher;
import org.matiasdesu.thinklauncherv2.utils.StockPrefsHelper;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 2페이지(차트 페이지)
 *  1행: [갱신 시각]                         [갱신] 버튼
 *  2행: 기본 지표 박스 (환율 / 미국 금리 / 한국 금리)
 *  3~: 차트 카드 3개 (남은 세로 공간을 균등 분할)
 *      카드 = 좌측 정보 열(티커, 현재가, 전고점대비, 전저점대비, 기간) + 우측 차트
 */
public class StockPageView extends FrameLayout {

    private static final float INFO_WEIGHT = 0.38f;
    private static final float CHART_WEIGHT = 0.62f;

    private final LinearLayout contentRoot;

    // 상단 바
    private final LinearLayout headerRow;
    private final TextView refreshLabelView;
    private final TextView refreshButton;

    // 기본 지표 박스
    private final LinearLayout macroRow;
    private final TextView usdKrwView;
    private final TextView krRateView;
    private final TextView usRateView;

    // 차트 카드
    private final LinearLayout[] chartContainers = new LinearLayout[StockPrefsHelper.CHART_COUNT];
    private final TextView[] nameViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final TextView[] priceViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final TextView[] fromPeakViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final TextView[] fromTroughViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final TextView[] periodViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final StockLineChartView[] chartViews = new StockLineChartView[StockPrefsHelper.CHART_COUNT];

    // 갱신 시각 계산용
    private long macroFetchedAt = 0L;
    private String macroFetchedDate = "";
    private final long[] chartFetchedAt = new long[StockPrefsHelper.CHART_COUNT];
    private final String[] chartFetchedDate = new String[StockPrefsHelper.CHART_COUNT];

    private Runnable onNetworkUpdated;
    private boolean refreshing = false;

    private int textColor = Color.BLACK;
    private int bgColor = Color.WHITE;
    private boolean hasWallpaper = false;
    private boolean boldText = true;
    private boolean isDestroyed = false;

    public StockPageView(Context context) {
        super(context);
        setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        float density = context.getResources().getDisplayMetrics().density;

        for (int i = 0; i < chartFetchedDate.length; i++) {
            chartFetchedDate[i] = "";
        }

        contentRoot = new LinearLayout(context);
        contentRoot.setOrientation(LinearLayout.VERTICAL);
        contentRoot.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        addView(contentRoot);

        // --- 1행: 갱신 시각(좌) + [갱신] 버튼(우) ---
        headerRow = new LinearLayout(context);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        headerParams.bottomMargin = Math.round(6 * density);
        headerRow.setLayoutParams(headerParams);

        refreshLabelView = new TextView(context);
        refreshLabelView.setSingleLine(true);
        refreshLabelView.setEllipsize(TextUtils.TruncateAt.END);
        refreshLabelView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        refreshButton = new TextView(context);
        refreshButton.setText("갱신");
        refreshButton.setGravity(Gravity.CENTER);
        refreshButton.setSingleLine(true);
        refreshButton.setClickable(true);
        refreshButton.setFocusable(true);
        refreshButton.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        refreshButton.setOnClickListener(v -> startManualRefresh());

        headerRow.addView(refreshLabelView);
        headerRow.addView(refreshButton);
        contentRoot.addView(headerRow);

        // --- 2행: 기본 지표 박스 ---
        macroRow = new LinearLayout(context);
        macroRow.setOrientation(LinearLayout.HORIZONTAL);
        macroRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams macroParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        macroParams.bottomMargin = Math.round(8 * density);
        macroRow.setLayoutParams(macroParams);

        usdKrwView = createMacroTextView(context);
        krRateView = createMacroTextView(context);
        usRateView = createMacroTextView(context);
        macroRow.addView(usdKrwView);
        macroRow.addView(krRateView);
        macroRow.addView(usRateView);
        contentRoot.addView(macroRow);

        // --- 3행~: 차트 카드 ---
        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            if (i < StockPrefsHelper.CHART_COUNT - 1) {
                cardParams.bottomMargin = Math.round(8 * density);
            }
            card.setLayoutParams(cardParams);

            // 좌측 정보 열
            LinearLayout info = new LinearLayout(context);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setGravity(Gravity.CENTER_VERTICAL);
            int infoPad = Math.round(8 * density);
            info.setPadding(infoPad, infoPad, infoPad, infoPad);
            info.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, INFO_WEIGHT));

            TextView nameTv = createInfoTextView(context);
            TextView priceTv = createInfoTextView(context);
            TextView peakTv = createInfoTextView(context);
            TextView troughTv = createInfoTextView(context);
            TextView periodTv = createInfoTextView(context);
            info.addView(nameTv);
            info.addView(priceTv);
            info.addView(peakTv);
            info.addView(troughTv);
            info.addView(periodTv);

            // 우측 차트 (가로폭 축소, 테두리는 카드가 담당)
            StockLineChartView chartView = new StockLineChartView(context);
            chartView.setShowBorder(false);
            LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, CHART_WEIGHT);
            chartParams.rightMargin = Math.round(4 * density);
            chartParams.topMargin = Math.round(4 * density);
            chartParams.bottomMargin = Math.round(4 * density);
            chartView.setLayoutParams(chartParams);

            card.addView(info);
            card.addView(chartView);

            chartContainers[i] = card;
            nameViews[i] = nameTv;
            priceViews[i] = priceTv;
            fromPeakViews[i] = peakTv;
            fromTroughViews[i] = troughTv;
            periodViews[i] = periodTv;
            chartViews[i] = chartView;

            contentRoot.addView(card);
        }
    }

    private TextView createMacroTextView(Context context) {
        TextView tv = new TextView(context);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return tv;
    }

    private TextView createInfoTextView(Context context) {
        TextView tv = new TextView(context);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.START);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    private GradientDrawable makeBox(int fillColor, int strokeColor, float density) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setStroke(Math.max(1, Math.round(1.5f * density)), strokeColor);
        return d;
    }

    public void applyStyle(int textColor, int bgColor, boolean hasWallpaper, boolean boldText) {
        this.textColor = textColor;
        this.bgColor = bgColor;
        this.hasWallpaper = hasWallpaper;
        this.boldText = boldText;

        Context context = getContext();
        float density = context.getResources().getDisplayMetrics().density;

        int padLeft = Math.round(StockPrefsHelper.getPaddingLeftDp(context) * density);
        int padTop = Math.round(StockPrefsHelper.getPaddingTopDp(context) * density);
        int padRight = Math.round(StockPrefsHelper.getPaddingRightDp(context) * density);
        int padBottom = Math.round(StockPrefsHelper.getPaddingBottomDp(context) * density);
        contentRoot.setPadding(padLeft, padTop, padRight, padBottom);

        int textSp = StockPrefsHelper.getTextSizeSp(context);
        int macroSp = Math.max(10, textSp - 1);
        int headerSp = Math.max(10, textSp - 1);
        int typeStyle = boldText ? Typeface.BOLD : Typeface.NORMAL;
        int boxFill = hasWallpaper ? Color.TRANSPARENT : bgColor;

        // 상단 바
        refreshLabelView.setTextColor(textColor);
        refreshLabelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, headerSp);
        refreshLabelView.setTypeface(null, typeStyle);

        refreshButton.setTextColor(textColor);
        refreshButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, headerSp);
        refreshButton.setTypeface(null, Typeface.BOLD);
        int btnPadH = Math.round(14 * density);
        int btnPadV = Math.round(5 * density);
        refreshButton.setPadding(btnPadH, btnPadV, btnPadH, btnPadV);
        refreshButton.setBackground(makeBox(boxFill, textColor, density));

        // 기본 지표 박스
        boolean showUsd = StockPrefsHelper.showUsdKrw(context);
        boolean showKr = StockPrefsHelper.showKrRate(context);
        boolean showUs = StockPrefsHelper.showUsRate(context);
        usdKrwView.setVisibility(showUsd ? View.VISIBLE : View.GONE);
        krRateView.setVisibility(showKr ? View.VISIBLE : View.GONE);
        usRateView.setVisibility(showUs ? View.VISIBLE : View.GONE);
        boolean anyMacro = showUsd || showKr || showUs;
        macroRow.setVisibility(anyMacro ? View.VISIBLE : View.GONE);
        macroRow.setBackground(makeBox(boxFill, textColor, density));
        int macroPadV = Math.round(8 * density);
        int macroPadH = Math.round(6 * density);
        macroRow.setPadding(macroPadH, macroPadV, macroPadH, macroPadV);
        for (TextView tv : new TextView[]{ usdKrwView, krRateView, usRateView }) {
            tv.setTextColor(textColor);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, macroSp);
            tv.setTypeface(null, typeStyle);
        }

        // 차트 카드
        float chartStatusPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, Math.max(10, textSp - 2), context.getResources().getDisplayMetrics());

        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            String symbol = StockPrefsHelper.getSymbol(context, i);
            boolean active = symbol != null && !symbol.trim().isEmpty();
            chartContainers[i].setVisibility(active ? View.VISIBLE : View.GONE);
            chartContainers[i].setBackground(makeBox(boxFill, textColor, density));

            // 티커: 볼드 + 기본보다 2sp 크게
            nameViews[i].setTextColor(textColor);
            nameViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp + 2);
            nameViews[i].setTypeface(null, Typeface.BOLD);

            priceViews[i].setTextColor(textColor);
            priceViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            priceViews[i].setTypeface(null, typeStyle);

            for (TextView tv : new TextView[]{ fromPeakViews[i], fromTroughViews[i] }) {
                tv.setTextColor(textColor);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, macroSp);
                tv.setTypeface(null, typeStyle);
            }

            periodViews[i].setTextColor(textColor);
            periodViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(10, textSp - 2));
            periodViews[i].setTypeface(null, typeStyle);

            chartViews[i].setStyle(textColor, Color.TRANSPARENT, chartStatusPx);
        }

        FontHelper.applyToViewTree(context, this);
    }

    public void loadAndBind(Runnable onNetworkUpdated) {
        this.onNetworkUpdated = onNetworkUpdated;
        Context context = getContext();
        // 1) 캐시가 있으면 즉시 화면에 먼저 표시
        StockModels.MacroSnapshot cachedMacro = StockPrefsHelper.getCachedMacro(context);
        if (cachedMacro != null) {
            bindMacro(cachedMacro);
        } else {
            bindMacroPlaceholder();
        }

        String range = StockPrefsHelper.getRange(context);
        boolean logScale = StockPrefsHelper.isLogScale(context);
        boolean needsFetch = !isMacroFreshConsideringConfig(context);

        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            String symbol = StockPrefsHelper.getSymbol(context, i);
            if (symbol == null || symbol.trim().isEmpty()) {
                continue;
            }
            StockModels.StockChartData cachedChart = StockPrefsHelper.getCachedChart(context, i);
            if (cachedChart != null && symbol.trim().equals(cachedChart.symbol)) {
                bindChart(i, cachedChart, logScale);
            } else {
                bindChartPlaceholder(i, symbol.trim(), range, logScale);
            }
            if (!StockPrefsHelper.isChartCacheFreshToday(context, i, symbol.trim(), range)) {
                needsFetch = true;
            }
        }
        updateRefreshLabel();

        // 2) 오늘 이미 다 받아왔으면 네트워크 호출 생략 (배터리 절약)
        if (!needsFetch) {
            return;
        }

        StockDataFetcher.loadAllAsync(context, false, (macro, charts) -> {
            if (isDestroyed) return;
            bindAll(macro, charts);
            if (this.onNetworkUpdated != null) {
                this.onNetworkUpdated.run();
            }
        });
    }

    /** [갱신] 버튼: 캐시를 무시하고 지표와 차트를 모두 다시 받아온다. */
    private void startManualRefresh() {
        if (refreshing) return;
        refreshing = true;
        refreshButton.setText("갱신중...");
        refreshButton.setEnabled(false);

        StockDataFetcher.loadAllAsync(getContext(), true, (macro, charts) -> {
            if (isDestroyed) return;
            refreshing = false;
            refreshButton.setText("갱신");
            refreshButton.setEnabled(true);
            bindAll(macro, charts);
            if (onNetworkUpdated != null) {
                onNetworkUpdated.run();
            }
        });
    }

    private void bindAll(StockModels.MacroSnapshot macro, StockModels.StockChartData[] charts) {
        Context context = getContext();
        bindMacro(macro);
        boolean logScale = StockPrefsHelper.isLogScale(context);
        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            if (charts != null && i < charts.length && charts[i] != null) {
                bindChart(i, charts[i], logScale);
            }
        }
        updateRefreshLabel();
    }

    private boolean isMacroFreshConsideringConfig(Context context) {
        boolean anyMacro = StockPrefsHelper.showUsdKrw(context)
                || StockPrefsHelper.showKrRate(context)
                || StockPrefsHelper.showUsRate(context);
        if (!anyMacro) return true;
        return StockPrefsHelper.isMacroCacheFreshToday(context);
    }

    private void updateRefreshLabel() {
        long latestMillis = macroFetchedAt;
        String latestDate = macroFetchedDate == null ? "" : macroFetchedDate;
        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            if (chartFetchedAt[i] > latestMillis) latestMillis = chartFetchedAt[i];
            if (chartFetchedDate[i] != null && chartFetchedDate[i].compareTo(latestDate) > 0) {
                latestDate = chartFetchedDate[i];
            }
        }
        String text;
        if (latestMillis > 0L) {
            text = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(latestMillis));
        } else if (!latestDate.isEmpty()) {
            text = latestDate;
        } else {
            text = "--";
        }
        refreshLabelView.setText("갱신: " + text);
    }

    private void bindMacroPlaceholder() {
        usdKrwView.setText("USD --");
        krRateView.setText("KR --");
        usRateView.setText("US --");
    }

    private void bindMacro(StockModels.MacroSnapshot macro) {
        if (macro == null) {
            bindMacroPlaceholder();
            return;
        }
        macroFetchedAt = macro.fetchedAtMillis;
        macroFetchedDate = macro.fetchedDate;

        String customKr = StockPrefsHelper.getKrRateCustom(getContext());
        String krText = !customKr.isEmpty()
                ? (customKr.endsWith("%") ? customKr : customKr + "%")
                : macro.krRateText;

        usdKrwView.setText("USD " + macro.usdKrwText);
        krRateView.setText("KR " + krText);
        usRateView.setText("US " + macro.usRateText);
    }

    private String periodLabel(String range) {
        for (int i = 0; i < StockPrefsHelper.RANGES.length; i++) {
            if (StockPrefsHelper.RANGES[i].equals(range)) {
                return StockPrefsHelper.RANGE_LABELS[i];
            }
        }
        return range == null ? "" : range;
    }

    private String tickerName(int index, String fallbackSymbol) {
        String label = StockPrefsHelper.getLabel(getContext(), index);
        if (label != null && !label.isEmpty()) return label;
        return fallbackSymbol == null ? "" : fallbackSymbol;
    }

    private void bindChartPlaceholder(int index, String symbol, String range, boolean logScale) {
        nameViews[index].setText(tickerName(index, symbol));
        priceViews[index].setText("--");
        fromPeakViews[index].setText("전고점 --");
        fromTroughViews[index].setText("전저점 --");
        periodViews[index].setText(periodLabel(range));
        chartViews[index].setData(null, logScale);
        chartViews[index].setStatusText("Loading...");
    }

    private void bindChart(int index, StockModels.StockChartData data, boolean logScale) {
        if (index < 0 || index >= StockPrefsHelper.CHART_COUNT || data == null) return;

        chartFetchedAt[index] = data.fetchedAtMillis;
        chartFetchedDate[index] = data.fetchedDate;

        nameViews[index].setText(tickerName(index, data.symbol));
        periodViews[index].setText(periodLabel(data.range));

        if (data.success && data.currentPrice > 0.0) {
            priceViews[index].setText(formatPrice(data.currentPrice, data.currency));
            double fromPeak = data.getFromPeakPercent();
            double fromTrough = data.getFromTroughPercent();
            fromPeakViews[index].setText(String.format(Locale.US, "전고점 %.1f%%", fromPeak));
            fromTroughViews[index].setText(String.format(Locale.US, "전저점 +%.1f%%", fromTrough));
        } else {
            priceViews[index].setText("--");
            fromPeakViews[index].setText("전고점 --");
            fromTroughViews[index].setText("전저점 --");
        }

        chartViews[index].setData(data, logScale);
    }

    private String formatPrice(double price, String currency) {
        if ("KRW".equalsIgnoreCase(currency) || "JPY".equalsIgnoreCase(currency)) {
            return new DecimalFormat("#,##0").format(Math.round(price));
        }
        return String.format(Locale.US, "%,.2f", price);
    }

    @Override
    protected void onDetachedFromWindow() {
        isDestroyed = true;
        super.onDetachedFromWindow();
    }
}
