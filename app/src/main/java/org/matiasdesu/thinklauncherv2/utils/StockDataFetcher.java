package org.matiasdesu.thinklauncherv2.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;
import org.matiasdesu.thinklauncherv2.model.StockModels;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class StockDataFetcher {

    private static final int TIMEOUT_MS = 10000;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "TL-StockFetcher");
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface LoadCallback {
        void onLoaded(StockModels.MacroSnapshot macro, StockModels.StockChartData[] charts);
    }

    private StockDataFetcher() {
    }

    public static void loadAllAsync(Context context, boolean forceRefresh, LoadCallback callback) {
        final Context appCtx = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            StockModels.MacroSnapshot macro = loadMacro(appCtx, forceRefresh);
            StockModels.StockChartData[] charts = new StockModels.StockChartData[StockPrefsHelper.CHART_COUNT];
            String range = StockPrefsHelper.getRange(appCtx);
            for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
                charts[i] = loadChart(appCtx, i, range, forceRefresh);
            }
            MAIN.post(() -> {
                if (callback != null) {
                    callback.onLoaded(macro, charts);
                }
            });
        });
    }

    private static StockModels.MacroSnapshot loadMacro(Context context, boolean forceRefresh) {
        boolean needUsd = StockPrefsHelper.showUsdKrw(context);
        boolean needKr = StockPrefsHelper.showKrRate(context);
        boolean needUs = StockPrefsHelper.showUsRate(context);

        StockModels.MacroSnapshot cached = StockPrefsHelper.getCachedMacro(context);
        if (!forceRefresh && StockPrefsHelper.isMacroCacheFreshToday(context) && cached != null) {
            String customKr = StockPrefsHelper.getKrRateCustom(context);
            if (!customKr.isEmpty()) {
                cached.krRateText = formatRateText(customKr);
            }
            return cached;
        }

        StockModels.MacroSnapshot snap = new StockModels.MacroSnapshot();
        if (cached != null) {
            snap.usdKrwText = cached.usdKrwText;
            snap.krRateText = cached.krRateText;
            snap.usRateText = cached.usRateText;
            snap.fetchedDate = cached.fetchedDate;
            snap.fetchedAtMillis = cached.fetchedAtMillis;
        }

        boolean anyFetched = false;
        if (needUsd) {
            Double usd = fetchYahooLatestPrice("KRW=X");
            if (usd != null && usd > 0) {
                snap.usdKrwText = String.format(Locale.US, "%,.1f", usd);
                anyFetched = true;
            }
        }
        if (needKr) {
            String customKr = StockPrefsHelper.getKrRateCustom(context);
            if (!customKr.isEmpty()) {
                snap.krRateText = formatRateText(customKr);
                anyFetched = true;
            } else {
                Double krRate = fetchFredLatest("IRSTCB01KRM156N");
                if (krRate != null) {
                    snap.krRateText = String.format(Locale.US, "%.2f%%", krRate);
                    anyFetched = true;
                }
            }
        }
        if (needUs) {
            Double usRate = fetchNyFedEffr();
            if (usRate == null) {
                usRate = fetchYahooLatestPrice("^IRX");
            }
            if (usRate != null) {
                snap.usRateText = String.format(Locale.US, "%.2f%%", usRate);
                anyFetched = true;
            }
        }

        if (anyFetched || (!needUsd && !needKr && !needUs)) {
            snap.fetchedDate = StockPrefsHelper.getTodayDateKey();
            snap.fetchedAtMillis = System.currentTimeMillis();
            StockPrefsHelper.saveCachedMacro(context, snap);
        }
        return snap;
    }

    private static StockModels.StockChartData loadChart(Context context, int index, String range, boolean forceRefresh) {
        String symbol = StockPrefsHelper.getSymbol(context, index);
        if (symbol == null || symbol.trim().isEmpty()) {
            return null;
        }
        symbol = symbol.trim();
        String customLabel = StockPrefsHelper.getLabel(context, index);

        if (!forceRefresh && StockPrefsHelper.isChartCacheFreshToday(context, index, symbol, range)) {
            StockModels.StockChartData cached = StockPrefsHelper.getCachedChart(context, index);
            if (cached != null) {
                if (customLabel != null && !customLabel.isEmpty()) {
                    cached.displayName = customLabel;
                }
                return cached;
            }
        }

        StockModels.StockChartData fetched = fetchYahooChart(symbol, range);
        if (fetched.success) {
            fetched.fetchedDate = StockPrefsHelper.getTodayDateKey();
            fetched.fetchedAtMillis = System.currentTimeMillis();
            if (customLabel != null && !customLabel.isEmpty()) {
                fetched.displayName = customLabel;
            }
            StockPrefsHelper.saveCachedChart(context, index, fetched);
            return fetched;
        }

        StockModels.StockChartData oldCached = StockPrefsHelper.getCachedChart(context, index);
        if (oldCached != null && symbol.equals(oldCached.symbol) && oldCached.success) {
            if (customLabel != null && !customLabel.isEmpty()) {
                oldCached.displayName = customLabel;
            }
            return oldCached;
        }

        if (customLabel != null && !customLabel.isEmpty()) {
            fetched.displayName = customLabel;
        } else {
            fetched.displayName = symbol;
        }
        return fetched;
    }

    private static StockModels.StockChartData fetchYahooChart(String symbol, String range) {
        StockModels.StockChartData data = new StockModels.StockChartData();
        data.symbol = symbol;
        data.range = range;

        String[] hosts = { "https://query1.finance.yahoo.com", "https://query2.finance.yahoo.com" };
        Exception lastEx = null;

        for (String host : hosts) {
            try {
                String encoded = URLEncoder.encode(symbol, "UTF-8");
                String url = host + "/v8/finance/chart/" + encoded + "?range=" + range + "&interval=1d";
                String body = httpGet(url);
                JSONObject root = new JSONObject(body);
                JSONObject chart = root.optJSONObject("chart");
                if (chart == null) continue;
                JSONArray results = chart.optJSONArray("result");
                if (results == null || results.length() == 0) continue;

                JSONObject res = results.getJSONObject(0);
                JSONObject meta = res.optJSONObject("meta");
                if (meta != null) {
                    data.currency = meta.optString("currency", "");
                    String shortName = meta.optString("shortName", "");
                    String longName = meta.optString("longName", "");
                    data.displayName = !shortName.isEmpty() ? shortName : (!longName.isEmpty() ? longName : symbol);
                    data.currentPrice = meta.optDouble("regularMarketPrice", 0.0);
                    data.prevDayClose = meta.optDouble("previousClose",
                            meta.optDouble("chartPreviousClose", 0.0));
                } else {
                    data.displayName = symbol;
                }

                JSONArray timestamps = res.optJSONArray("timestamp");
                JSONObject indicators = res.optJSONObject("indicators");
                JSONArray quotes = indicators != null ? indicators.optJSONArray("quote") : null;
                JSONObject quote0 = (quotes != null && quotes.length() > 0) ? quotes.optJSONObject(0) : null;
                JSONArray closes = quote0 != null ? quote0.optJSONArray("close") : null;

                if (timestamps != null && closes != null) {
                    int len = Math.min(timestamps.length(), closes.length());
                    for (int i = 0; i < len; i++) {
                        if (closes.isNull(i)) continue;
                        double c = closes.optDouble(i, Double.NaN);
                        if (!Double.isNaN(c) && c > 0.0) {
                            long ts = timestamps.optLong(i, 0L);
                            data.points.add(new StockModels.ChartPoint(ts, c));
                        }
                    }
                }

                if (!data.points.isEmpty()) {
                    double lastClose = data.points.get(data.points.size() - 1).close;
                    if (data.currentPrice <= 0.0) {
                        data.currentPrice = lastClose;
                    }
                    if (data.points.size() >= 2) {
                        double secondLast = data.points.get(data.points.size() - 2).close;
                        if (Math.abs(data.currentPrice - lastClose) < 1e-6 || data.prevDayClose <= 0.0) {
                            data.prevDayClose = secondLast;
                        }
                    }
                    data.success = true;
                    return data;
                }
            } catch (Exception e) {
                lastEx = e;
            }
        }

        data.success = false;
        data.errorMessage = lastEx != null && lastEx.getMessage() != null ? lastEx.getMessage() : "Load failed";
        return data;
    }

    private static Double fetchYahooLatestPrice(String symbol) {
        String[] hosts = { "https://query1.finance.yahoo.com", "https://query2.finance.yahoo.com" };
        for (String host : hosts) {
            try {
                String encoded = URLEncoder.encode(symbol, "UTF-8");
                String url = host + "/v8/finance/chart/" + encoded + "?range=5d&interval=1d";
                String body = httpGet(url);
                JSONObject root = new JSONObject(body);
                JSONObject chart = root.optJSONObject("chart");
                JSONArray results = chart != null ? chart.optJSONArray("result") : null;
                if (results == null || results.length() == 0) continue;
                JSONObject res = results.getJSONObject(0);
                JSONObject meta = res.optJSONObject("meta");
                if (meta != null) {
                    double price = meta.optDouble("regularMarketPrice", Double.NaN);
                    if (!Double.isNaN(price) && price > 0.0) {
                        return price;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Double fetchNyFedEffr() {
        try {
            String url = "https://markets.newyorkfed.org/api/rates/unsecured/effr/last/1.json";
            String body = httpGet(url);
            JSONObject root = new JSONObject(body);
            JSONArray refRates = root.optJSONArray("refRates");
            if (refRates != null && refRates.length() > 0) {
                double rate = refRates.getJSONObject(0).optDouble("percentRate", Double.NaN);
                if (!Double.isNaN(rate)) {
                    return rate;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static Double fetchFredLatest(String seriesId) {
        try {
            String url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=" + seriesId;
            String csv = httpGet(url);
            String[] lines = csv.split("\n");
            for (int i = lines.length - 1; i >= 1; i--) {
                String line = lines[i].trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    try {
                        return Double.parseDouble(parts[1].trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String formatRateText(String raw) {
        if (raw.endsWith("%")) return raw;
        return raw + "%";
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; ThinkLauncher)");
            conn.setRequestProperty("Accept", "application/json,text/plain,*/*");
            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (is == null) {
                throw new Exception("HTTP " + code);
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            br.close();
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code);
            }
            return sb.toString();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
