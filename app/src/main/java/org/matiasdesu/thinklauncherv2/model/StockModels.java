package org.matiasdesu.thinklauncherv2.model;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class StockModels {

    private StockModels() {
    }

    /** 차트 표시 기간(Yahoo range 값)을 달력상 초 단위 길이로 변환. 시간축 정렬에 사용. */
    public static long rangeToSeconds(String range) {
        long day = 24L * 60L * 60L;
        if (range == null) return 92L * day;
        switch (range) {
            case "5d":  return 7L * day;
            case "1mo": return 31L * day;
            case "3mo": return 92L * day;
            case "6mo": return 183L * day;
            case "1y":  return 366L * day;
            case "5y":  return 1827L * day;
            case "10y": return 3653L * day;
            default:    return 92L * day;
        }
    }

    public static class ChartPoint {
        public final long timestampSec;
        public final double close;

        public ChartPoint(long timestampSec, double close) {
            this.timestampSec = timestampSec;
            this.close = close;
        }
    }

    public static class StockChartData {
        public String symbol = "";
        public String displayName = "";
        public String currency = "";
        public String range = "3mo";
        public double currentPrice = 0.0;
        public double prevDayClose = 0.0;
        public List<ChartPoint> points = new ArrayList<>();
        public String fetchedDate = "";
        public long fetchedAtMillis = 0L;
        public boolean success = false;
        public String errorMessage = "";

        public double getDailyChangePercent() {
            if (prevDayClose <= 0.0 || currentPrice <= 0.0) {
                return 0.0;
            }
            return ((currentPrice - prevDayClose) / prevDayClose) * 100.0;
        }

        /** 표시 기간 내 최고 종가(현재가가 더 높으면 현재가). 없으면 0. */
        public double getPeakPrice() {
            double peak = 0.0;
            for (ChartPoint p : points) {
                if (p.close > peak) peak = p.close;
            }
            if (currentPrice > peak) peak = currentPrice;
            return peak;
        }

        /** 표시 기간 내 최저 종가(현재가가 더 낮으면 현재가). 없으면 0. */
        public double getTroughPrice() {
            double trough = Double.MAX_VALUE;
            for (ChartPoint p : points) {
                if (p.close > 0.0 && p.close < trough) trough = p.close;
            }
            if (currentPrice > 0.0 && currentPrice < trough) trough = currentPrice;
            return trough == Double.MAX_VALUE ? 0.0 : trough;
        }

        /** 전고점 대비 변동율(%) — 0 이하 값. */
        public double getFromPeakPercent() {
            double peak = getPeakPrice();
            if (peak <= 0.0 || currentPrice <= 0.0) return 0.0;
            return ((currentPrice - peak) / peak) * 100.0;
        }

        /** 전저점 대비 변동율(%) — 0 이상 값. */
        public double getFromTroughPercent() {
            double trough = getTroughPrice();
            if (trough <= 0.0 || currentPrice <= 0.0) return 0.0;
            return ((currentPrice - trough) / trough) * 100.0;
        }

        public JSONObject toJson() {
            JSONObject obj = new JSONObject();
            try {
                obj.put("symbol", symbol);
                obj.put("displayName", displayName);
                obj.put("currency", currency);
                obj.put("range", range);
                obj.put("currentPrice", currentPrice);
                obj.put("prevDayClose", prevDayClose);
                obj.put("fetchedDate", fetchedDate);
                obj.put("fetchedAt", fetchedAtMillis);
                obj.put("success", success);
                obj.put("errorMessage", errorMessage);
                JSONArray arr = new JSONArray();
                for (ChartPoint p : points) {
                    JSONObject item = new JSONObject();
                    item.put("t", p.timestampSec);
                    item.put("c", p.close);
                    arr.put(item);
                }
                obj.put("points", arr);
            } catch (Exception ignored) {
            }
            return obj;
        }

        public static StockChartData fromJson(String jsonStr) {
            if (jsonStr == null || jsonStr.isEmpty()) {
                return null;
            }
            try {
                JSONObject obj = new JSONObject(jsonStr);
                StockChartData data = new StockChartData();
                data.symbol = obj.optString("symbol", "");
                data.displayName = obj.optString("displayName", "");
                data.currency = obj.optString("currency", "");
                data.range = obj.optString("range", "3mo");
                data.currentPrice = obj.optDouble("currentPrice", 0.0);
                data.prevDayClose = obj.optDouble("prevDayClose", 0.0);
                data.fetchedDate = obj.optString("fetchedDate", "");
                data.fetchedAtMillis = obj.optLong("fetchedAt", 0L);
                data.success = obj.optBoolean("success", false);
                data.errorMessage = obj.optString("errorMessage", "");
                JSONArray arr = obj.optJSONArray("points");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item != null) {
                            data.points.add(new ChartPoint(
                                    item.optLong("t", 0L),
                                    item.optDouble("c", 0.0)
                            ));
                        }
                    }
                }
                return data;
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static class MacroSnapshot {
        public String usdKrwText = "--";
        public String usRateText = "--";   // 미국 10년물 금리(US10Y)
        public String vxnText = "--";      // 나스닥 변동성 지수(VXN)
        public String fetchedDate = "";
        public long fetchedAtMillis = 0L;

        public String toJsonString() {
            JSONObject obj = new JSONObject();
            try {
                obj.put("usdKrwText", usdKrwText);
                obj.put("usRateText", usRateText);
                obj.put("vxnText", vxnText);
                obj.put("fetchedDate", fetchedDate);
                obj.put("fetchedAt", fetchedAtMillis);
            } catch (Exception ignored) {
            }
            return obj.toString();
        }

        public static MacroSnapshot fromJson(String jsonStr) {
            if (jsonStr == null || jsonStr.isEmpty()) {
                return null;
            }
            try {
                JSONObject obj = new JSONObject(jsonStr);
                MacroSnapshot snap = new MacroSnapshot();
                snap.usdKrwText = obj.optString("usdKrwText", "--");
                snap.usRateText = obj.optString("usRateText", "--");
                snap.vxnText = obj.optString("vxnText", "--");
                snap.fetchedDate = obj.optString("fetchedDate", "");
                snap.fetchedAtMillis = obj.optLong("fetchedAt", 0L);
                return snap;
            } catch (Exception e) {
                return null;
            }
        }
    }
}
