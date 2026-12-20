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
 *  2행: 기본 지표 박스 (USD: ₩1,345 / US10Y: 4.98% / VXN: 23.5)
 *  3~: 차트 카드 (종목이 입력된 개수만큼 남은 세로 공간을 균등 분할)
 *      카드 = 좌측 정보 열(종목명, $현재가, DD-34.9%, UP+120.4%, TF 1Y) + 우측 차트
 *      정보 열은 글씨 크기에 맞춰 폭이 자동 조정되고, 차트가 나머지 폭을 모두 사용한다.
 */
public class StockPageView extends FrameLayout {

    private final LinearLayout contentRoot;

    // 상단 바
    private final LinearLayout headerRow;
    private final TextView refreshLabelView;
    private final TextView refreshButton;

    // 기본 지표 박스
    private final LinearLayout macroRow;
    private final TextView usdKrwView;
    private final TextView usRateView;   // US10Y
    private final TextView vxnView;      // VXN

    // 차트 카드
    private final LinearLayout[] chartInfoColumns = new LinearLayout[StockPrefsHelper.CHART_COUNT];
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
        usRateView = createMacroTextView(context);
        vxnView = createMacroTextView(context);
        macroRow.addView(usdKrwView);
        macroRow.addView(usRateView);
        macroRow.addView(vxnView);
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
            // 글씨 크기에 맞춰 폭이 정해지고(WRAP_CONTENT), 오른쪽 여백은 최소화해 차트와 붙인다.
            info.setPadding(Math.round(8 * density), Math.round(6 * density),
                    Math.round(2 * density), Math.round(6 * density));
            info.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));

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

            // 우측 차트: 정보 열을 뺀 나머지 폭 전체 사용 (테두리는 카드가 담당)
            StockLineChartView chartView = new StockLineChartView(context);
            chartView.setShowBorder(false);
            LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            chartParams.rightMargin = Math.round(4 * density);
            chartParams.topMargin = Math.round(4 * density);
            chartParams.bottomMargin = Math.round(4 * density);
            chartView.setLayoutParams(chartParams);

            card.addView(info);
            card.addView(chartView);

            chartInfoColumns[i] = info;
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
        // 정보 열이 화면의 절반을 넘지 않도록 상한을 둔다(넘으면 말줄임)
        tv.setMaxWidth(Math.round(context.getResources().getDisplayMetrics().widthPixels * 0.5f));
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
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

        int textSp = StockPrefsHelper.getTextSizeSp(context);          // 차트 정보 열 글씨 크기
        int macroSp = StockPrefsHelper.getMacroTextSizeSp(context);    // 상단 지표 글씨 크기
        int headerSp = Math.max(10, Math.min(textSp, macroSp) - 1);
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
        boolean showUs = StockPrefsHelper.showUsRate(context);
        boolean showVxn = StockPrefsHelper.showVxn(context);
        usdKrwView.setVisibility(showUsd ? View.VISIBLE : View.GONE);
        usRateView.setVisibility(showUs ? View.VISIBLE : View.GONE);
        vxnView.setVisibility(showVxn ? View.VISIBLE : View.GONE);
        boolean anyMacro = showUsd || showUs || showVxn;
        macroRow.setVisibility(anyMacro ? View.VISIBLE : View.GONE);
        macroRow.setBackground(makeBox(boxFill, textColor, density));
        // 지표 글씨를 키우면 박스 높이도 커지도록 위아래 여백을 글씨 크기에 비례시킨다.
        int macroPadV = Math.round(macroSp * 0.6f * density);
        int macroPadH = Math.round(6 * density);
        macroRow.setPadding(macroPadH, macroPadV, macroPadH, macroPadV);
        for (TextView tv : new TextView[]{ usdKrwView, usRateView, vxnView }) {
            tv.setTextColor(textColor);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, macroSp);
            tv.setTypeface(null, typeStyle);
        }

        // 차트 카드
        float chartStatusPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, Math.max(10, textSp - 2), context.getResources().getDisplayMetrics());

        int lastActive = -1;
        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            String sym = StockPrefsHelper.getSymbol(context, i);
            if (sym != null && !sym.trim().isEmpty()) lastActive = i;
        }

        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            String symbol = StockPrefsHelper.getSymbol(context, i);
            boolean active = symbol != null && !symbol.trim().isEmpty();
            chartContainers[i].setVisibility(active ? View.VISIBLE : View.GONE);
            LinearLayout.LayoutParams cardLp = (LinearLayout.LayoutParams) chartContainers[i].getLayoutParams();
            cardLp.bottomMargin = (i < lastActive) ? Math.round(8 * density) : 0;
            chartContainers[i].setLayoutParams(cardLp);
            chartContainers[i].setBackground(makeBox(boxFill, textColor, density));

            // 티커: 볼드 + 기본보다 2sp 크게
            nameViews[i].setTextColor(textColor);
            nameViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp + 2);
            nameViews[i].setTypeface(null, Typeface.BOLD);

            priceViews[i].setTextColor(textColor);
            priceViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            priceViews[i].setTypeface(null, typeStyle);

            for (TextView tv : new TextView[]{ fromPeakViews[i], fromTroughViews[i], periodViews[i] }) {
                tv.setTextColor(textColor);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
                tv.setTypeface(null, typeStyle);
            }

            periodViews[i].setTextColor(textColor);
            periodViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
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

        boolean logScale = StockPrefsHelper.isLogScale(context);
        boolean needsFetch = !isMacroFreshConsideringConfig(context);

        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            String symbol = StockPrefsHelper.getSymbol(context, i);
            if (symbol == null || symbol.trim().isEmpty()) {
                continue;
            }
            String range = StockPrefsHelper.getRange(context, i);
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
                || StockPrefsHelper.showUsRate(context)
                || StockPrefsHelper.showVxn(context);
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
        usdKrwView.setText("USD: --");
        usRateView.setText("US10Y: --");
        vxnView.setText("VXN: --");
    }

    private static boolean isEmptyValue(String v) {
        return v == null || v.isEmpty() || "--".equals(v);
    }

    private void bindMacro(StockModels.MacroSnapshot macro) {
        if (macro == null) {
            bindMacroPlaceholder();
            return;
        }
        macroFetchedAt = macro.fetchedAtMillis;
        macroFetchedDate = macro.fetchedDate;

        usdKrwView.setText("USD: " + (isEmptyValue(macro.usdKrwText) ? "--" : "\u20A9" + macro.usdKrwText));
        usRateView.setText("US10Y: " + (isEmptyValue(macro.usRateText) ? "--" : macro.usRateText));
        vxnView.setText("VXN: " + (isEmptyValue(macro.vxnText) ? "--" : macro.vxnText));
    }

    private String periodLabel(String range) {
        return "TF " + StockPrefsHelper.getRangeShortLabel(range);
    }

    private String tickerName(int index, String fallbackSymbol) {
        String label = StockPrefsHelper.getLabel(getContext(), index);
        if (label != null && !label.isEmpty()) return label;
        return fallbackSymbol == null ? "" : fallbackSymbol;
    }

    private void bindChartPlaceholder(int index, String symbol, String range, boolean logScale) {
        nameViews[index].setText(tickerName(index, symbol));
        priceViews[index].setText("--");
        fromPeakViews[index].setText("DD--");
        fromTroughViews[index].setText("UP--");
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
            // 부호 포함 표기: DD-34.9% / UP+120.4%
            String ddText = fromPeak > -0.05 ? "DD0.0%" : String.format(Locale.US, "DD%.1f%%", fromPeak);
            fromPeakViews[index].setText(ddText);
            fromTroughViews[index].setText(String.format(Locale.US, "UP+%.1f%%", fromTrough));
        } else {
            priceViews[index].setText("--");
            fromPeakViews[index].setText("DD--");
            fromTroughViews[index].setText("UP--");
        }

        chartViews[index].setData(data, logScale);
    }

    private String formatPrice(double price, String currency) {
        String cur = currency == null ? "" : currency.toUpperCase(Locale.US);
        String whole = new DecimalFormat("#,##0").format(Math.round(price));
        String dec = String.format(Locale.US, "%,.2f", price);
        switch (cur) {
            case "KRW": return "\u20A9" + whole;
            case "JPY": return "\u00A5" + whole;
            case "USD": return "$" + dec;
            case "EUR": return "\u20AC" + dec;
            case "GBP": return "\u00A3" + dec;
            default:    return (cur.isEmpty() ? "" : cur + " ") + dec;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        isDestroyed = true;
        super.onDetachedFromWindow();
    }
}
