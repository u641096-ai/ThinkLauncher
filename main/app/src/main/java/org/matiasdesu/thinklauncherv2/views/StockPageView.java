package org.matiasdesu.thinklauncherv2.views;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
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
import java.util.Locale;

public class StockPageView extends FrameLayout {

    private final LinearLayout contentRoot;
    private final LinearLayout macroRow;
    private final View macroDivider;
    private final TextView usdKrwView;
    private final TextView krRateView;
    private final TextView usRateView;

    private final LinearLayout[] chartContainers = new LinearLayout[StockPrefsHelper.CHART_COUNT];
    private final TextView[] chartNameViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final TextView[] chartPriceViews = new TextView[StockPrefsHelper.CHART_COUNT];
    private final StockLineChartView[] chartViews = new StockLineChartView[StockPrefsHelper.CHART_COUNT];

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

        contentRoot = new LinearLayout(context);
        contentRoot.setOrientation(LinearLayout.VERTICAL);
        contentRoot.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        addView(contentRoot);

        // --- 첫 번째 섹터: 상단 기본 지표 ---
        macroRow = new LinearLayout(context);
        macroRow.setOrientation(LinearLayout.HORIZONTAL);
        macroRow.setGravity(Gravity.CENTER_VERTICAL);
        macroRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        usdKrwView = createMacroTextView(context);
        krRateView = createMacroTextView(context);
        usRateView = createMacroTextView(context);

        macroRow.addView(usdKrwView);
        macroRow.addView(krRateView);
        macroRow.addView(usRateView);
        contentRoot.addView(macroRow);

        macroDivider = new View(context);
        float density = context.getResources().getDisplayMetrics().density;
        LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Math.max(1, Math.round(1.5f * density)));
        divParams.topMargin = Math.round(6 * density);
        divParams.bottomMargin = Math.round(8 * density);
        macroDivider.setLayoutParams(divParams);
        contentRoot.addView(macroDivider);

        // --- 두 번째 섹터: 차트 1, 차트 2, 차트 3 ---
        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = Math.round(8 * density);
            card.setLayoutParams(cardParams);

            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            headerParams.bottomMargin = Math.round(3 * density);
            header.setLayoutParams(headerParams);

            TextView nameTv = new TextView(context);
            nameTv.setSingleLine(true);
            nameTv.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nameParams.rightMargin = Math.round(8 * density);
            nameTv.setLayoutParams(nameParams);

            TextView priceTv = new TextView(context);
            priceTv.setSingleLine(true);
            priceTv.setGravity(Gravity.END);
            priceTv.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            header.addView(nameTv);
            header.addView(priceTv);

            StockLineChartView chartView = new StockLineChartView(context);
            chartView.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    Math.round(90 * density)));

            card.addView(header);
            card.addView(chartView);

            chartContainers[i] = card;
            chartNameViews[i] = nameTv;
            chartPriceViews[i] = priceTv;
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
        int chartHeightPx = Math.round(StockPrefsHelper.getChartHeightDp(context) * density);
        int typeStyle = boldText ? Typeface.BOLD : Typeface.NORMAL;

        boolean showUsd = StockPrefsHelper.showUsdKrw(context);
        boolean showKr = StockPrefsHelper.showKrRate(context);
        boolean showUs = StockPrefsHelper.showUsRate(context);

        usdKrwView.setVisibility(showUsd ? View.VISIBLE : View.GONE);
        krRateView.setVisibility(showKr ? View.VISIBLE : View.GONE);
        usRateView.setVisibility(showUs ? View.VISIBLE : View.GONE);

        boolean anyMacro = showUsd || showKr || showUs;
        macroRow.setVisibility(anyMacro ? View.VISIBLE : View.GONE);
        macroDivider.setVisibility(anyMacro ? View.VISIBLE : View.GONE);
        macroDivider.setBackgroundColor(textColor);

        for (TextView tv : new TextView[]{ usdKrwView, krRateView, usRateView }) {
            tv.setTextColor(textColor);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, macroSp);
            tv.setTypeface(null, typeStyle);
        }

        int chartBg = hasWallpaper ? Color.TRANSPARENT : bgColor;
        float chartStatusPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, Math.max(10, textSp - 2), context.getResources().getDisplayMetrics());

        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            String symbol = StockPrefsHelper.getSymbol(context, i);
            boolean active = symbol != null && !symbol.trim().isEmpty();
            chartContainers[i].setVisibility(active ? View.VISIBLE : View.GONE);

            chartNameViews[i].setTextColor(textColor);
            chartNameViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            chartNameViews[i].setTypeface(null, typeStyle);

            chartPriceViews[i].setTextColor(textColor);
            chartPriceViews[i].setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            chartPriceViews[i].setTypeface(null, typeStyle);

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) chartViews[i].getLayoutParams();
            lp.height = chartHeightPx;
            chartViews[i].setLayoutParams(lp);
            chartViews[i].setStyle(textColor, chartBg, chartStatusPx);
        }

        FontHelper.applyToViewTree(context, this);
    }

    public void loadAndBind(Runnable onNetworkUpdated) {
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
                String customLabel = StockPrefsHelper.getLabel(context, i);
                if (customLabel != null && !customLabel.isEmpty()) {
                    cachedChart.displayName = customLabel;
                }
                bindChart(i, cachedChart, logScale);
            } else {
                String customLabel = StockPrefsHelper.getLabel(context, i);
                chartNameViews[i].setText(customLabel != null && !customLabel.isEmpty() ? customLabel : symbol);
                chartPriceViews[i].setText("--");
                chartViews[i].setData(null, logScale);
                chartViews[i].setStatusText("Loading...");
            }
            if (!StockPrefsHelper.isChartCacheFreshToday(context, i, symbol.trim(), range)) {
                needsFetch = true;
            }
        }

        // 2) 오늘 이미 다 받아왔으면 네트워크 호출 생략 (배터리 절약)
        if (!needsFetch) {
            return;
        }

        StockDataFetcher.loadAllAsync(context, false, (macro, charts) -> {
            if (isDestroyed) return;
            bindMacro(macro);
            boolean currentLog = StockPrefsHelper.isLogScale(context);
            for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
                if (charts != null && i < charts.length && charts[i] != null) {
                    bindChart(i, charts[i], currentLog);
                }
            }
            if (onNetworkUpdated != null) {
                onNetworkUpdated.run();
            }
        });
    }

    private boolean isMacroFreshConsideringConfig(Context context) {
        boolean anyMacro = StockPrefsHelper.showUsdKrw(context)
                || StockPrefsHelper.showKrRate(context)
                || StockPrefsHelper.showUsRate(context);
        if (!anyMacro) return true;
        return StockPrefsHelper.isMacroCacheFreshToday(context);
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
        String customKr = StockPrefsHelper.getKrRateCustom(getContext());
        String krText = !customKr.isEmpty()
                ? (customKr.endsWith("%") ? customKr : customKr + "%")
                : macro.krRateText;

        usdKrwView.setText("USD " + macro.usdKrwText);
        krRateView.setText("KR " + krText);
        usRateView.setText("US " + macro.usRateText);
    }

    private void bindChart(int index, StockModels.StockChartData data, boolean logScale) {
        if (index < 0 || index >= StockPrefsHelper.CHART_COUNT || data == null) return;

        String name = (data.displayName != null && !data.displayName.isEmpty()) ? data.displayName : data.symbol;
        chartNameViews[index].setText(name);

        if (data.success && data.currentPrice > 0.0) {
            String priceStr = formatPrice(data.currentPrice, data.currency);
            double pct = data.getDailyChangePercent();
            String sign = pct > 0.0 ? "+" : "";
            String pctStr = String.format(Locale.US, "%s%.2f%%", sign, pct);
            chartPriceViews[index].setText(priceStr + " (" + pctStr + ")");
        } else {
            chartPriceViews[index].setText("--");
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
