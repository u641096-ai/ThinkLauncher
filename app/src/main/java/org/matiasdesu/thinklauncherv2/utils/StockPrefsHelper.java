package org.matiasdesu.thinklauncherv2.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.matiasdesu.thinklauncherv2.model.StockModels;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class StockPrefsHelper {

    public static final int CHART_COUNT = 5;
    public static final String[] RANGES = { "5d", "1mo", "3mo", "6mo", "1y", "5y", "10y" };
    public static final String[] RANGE_LABELS = { "5일", "1개월", "3개월", "6개월", "1년", "5년", "10년" };
    public static final String[] RANGE_SHORT = { "5D", "1M", "3M", "6M", "1Y", "5Y", "10Y" };

    private static final String PREFS_NAME = "prefs";

    private StockPrefsHelper() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isStockPageEnabled(Context context) {
        return prefs(context).getBoolean("stock_page_enabled", false);
    }

    public static void setStockPageEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean("stock_page_enabled", enabled).apply();
    }

    public static boolean isStockPage(Context context, int pageIndex) {
        return isStockPageEnabled(context) && pageIndex == 1;
    }

    public static boolean showUsdKrw(Context context) {
        return prefs(context).getBoolean("stock_show_usdkrw", true);
    }

    public static void setShowUsdKrw(Context context, boolean show) {
        prefs(context).edit().putBoolean("stock_show_usdkrw", show).apply();
    }

    public static boolean showUsRate(Context context) {
        return prefs(context).getBoolean("stock_show_us_rate", true);
    }

    public static void setShowUsRate(Context context, boolean show) {
        prefs(context).edit().putBoolean("stock_show_us_rate", show).apply();
    }

    public static String getSymbol(Context context, int index) {
        return prefs(context).getString("stock_symbol_" + index, "");
    }

    public static void setSymbol(Context context, int index, String symbol) {
        prefs(context).edit().putString("stock_symbol_" + index, symbol == null ? "" : symbol.trim()).apply();
    }

    public static String getLabel(Context context, int index) {
        return prefs(context).getString("stock_label_" + index, "");
    }

    public static void setLabel(Context context, int index, String label) {
        prefs(context).edit().putString("stock_label_" + index, label == null ? "" : label.trim()).apply();
    }

    public static String getRange(Context context) {
        return prefs(context).getString("stock_range", "3mo");
    }

    public static void setRange(Context context, String range) {
        prefs(context).edit().putString("stock_range", range == null ? "3mo" : range).apply();
    }

    public static int getRangeIndex(Context context) {
        String current = getRange(context);
        for (int i = 0; i < RANGES.length; i++) {
            if (RANGES[i].equals(current)) {
                return i;
            }
        }
        return 2;
    }

    /** 차트별 표시 기간. 저장된 값이 없으면 기존 공통 기간을 초기값으로 이어받는다. */
    public static String getRange(Context context, int index) {
        return prefs(context).getString("stock_range_" + index, getRange(context));
    }

    public static void setRange(Context context, int index, String range) {
        prefs(context).edit().putString("stock_range_" + index, range == null ? "3mo" : range).apply();
    }

    public static int getRangeIndex(Context context, int index) {
        String current = getRange(context, index);
        for (int i = 0; i < RANGES.length; i++) {
            if (RANGES[i].equals(current)) {
                return i;
            }
        }
        return 2;
    }

    public static String getRangeShortLabel(String range) {
        for (int i = 0; i < RANGES.length; i++) {
            if (RANGES[i].equals(range)) {
                return RANGE_SHORT[i];
            }
        }
        return range == null ? "" : range.toUpperCase(Locale.US);
    }

    public static boolean showVxn(Context context) {
        return prefs(context).getBoolean("stock_show_vxn", true);
    }

    public static void setShowVxn(Context context, boolean show) {
        prefs(context).edit().putBoolean("stock_show_vxn", show).apply();
    }

    /** 상단 기본 지표(환율/US10Y/VXN) 글씨 크기. */
    public static int getMacroTextSizeSp(Context context) {
        return prefs(context).getInt("stock_macro_text_size_sp", 12);
    }

    public static void setMacroTextSizeSp(Context context, int sp) {
        int clamped = Math.max(8, Math.min(40, sp));
        prefs(context).edit().putInt("stock_macro_text_size_sp", clamped).apply();
    }

    public static boolean isLogScale(Context context) {
        return prefs(context).getBoolean("stock_log_scale", false);
    }

    public static void setLogScale(Context context, boolean logScale) {
        prefs(context).edit().putBoolean("stock_log_scale", logScale).apply();
    }

    public static int getChartHeightDp(Context context) {
        return prefs(context).getInt("stock_chart_height_dp", 90);
    }

    public static void setChartHeightDp(Context context, int dp) {
        int clamped = Math.max(40, Math.min(300, dp));
        prefs(context).edit().putInt("stock_chart_height_dp", clamped).apply();
    }

    public static int getTextSizeSp(Context context) {
        return prefs(context).getInt("stock_text_size_sp", 13);
    }

    public static void setTextSizeSp(Context context, int sp) {
        int clamped = Math.max(8, Math.min(40, sp));
        prefs(context).edit().putInt("stock_text_size_sp", clamped).apply();
    }

    public static int getPaddingTopDp(Context context) {
        return prefs(context).getInt("stock_padding_top_dp", 8);
    }

    public static void setPaddingTopDp(Context context, int dp) {
        int clamped = Math.max(0, Math.min(200, dp));
        prefs(context).edit().putInt("stock_padding_top_dp", clamped).apply();
    }

    public static int getPaddingBottomDp(Context context) {
        return prefs(context).getInt("stock_padding_bottom_dp", 8);
    }

    public static void setPaddingBottomDp(Context context, int dp) {
        int clamped = Math.max(0, Math.min(200, dp));
        prefs(context).edit().putInt("stock_padding_bottom_dp", clamped).apply();
    }

    public static int getPaddingLeftDp(Context context) {
        return prefs(context).getInt("stock_padding_left_dp", 12);
    }

    public static void setPaddingLeftDp(Context context, int dp) {
        int clamped = Math.max(0, Math.min(200, dp));
        prefs(context).edit().putInt("stock_padding_left_dp", clamped).apply();
    }

    public static int getPaddingRightDp(Context context) {
        return prefs(context).getInt("stock_padding_right_dp", 12);
    }

    public static void setPaddingRightDp(Context context, int dp) {
        int clamped = Math.max(0, Math.min(200, dp));
        prefs(context).edit().putInt("stock_padding_right_dp", clamped).apply();
    }

    public static String getTodayDateKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static StockModels.MacroSnapshot getCachedMacro(Context context) {
        String json = prefs(context).getString("stock_cached_macro_v2", "");
        return StockModels.MacroSnapshot.fromJson(json);
    }

    public static void saveCachedMacro(Context context, StockModels.MacroSnapshot macro) {
        if (macro == null) return;
        prefs(context).edit().putString("stock_cached_macro_v2", macro.toJsonString()).apply();
    }

    public static boolean isMacroCacheFreshToday(Context context) {
        StockModels.MacroSnapshot macro = getCachedMacro(context);
        if (macro == null || !getTodayDateKey().equals(macro.fetchedDate)) {
            return false;
        }
        // 켜 둔 지표 중 값이 비어 있는 항목이 있으면 오늘 받아온 캐시라도 다시 조회
        if (showUsdKrw(context) && "--".equals(macro.usdKrwText)) return false;
        if (showUsRate(context) && "--".equals(macro.usRateText)) return false;
        if (showVxn(context) && "--".equals(macro.vxnText)) return false;
        return true;
    }

    public static StockModels.StockChartData getCachedChart(Context context, int index) {
        String json = prefs(context).getString("stock_cached_chart_" + index, "");
        return StockModels.StockChartData.fromJson(json);
    }

    public static void saveCachedChart(Context context, int index, StockModels.StockChartData data) {
        if (data == null) return;
        prefs(context).edit().putString("stock_cached_chart_" + index, data.toJson().toString()).apply();
    }

    public static boolean isChartCacheFreshToday(Context context, int index, String symbol, String range) {
        StockModels.StockChartData data = getCachedChart(context, index);
        return data != null
                && data.success
                && getTodayDateKey().equals(data.fetchedDate)
                && symbol != null && symbol.equals(data.symbol)
                && range != null && range.equals(data.range);
    }
}
