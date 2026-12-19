package org.matiasdesu.thinklauncherv2.model;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class StockModels {

    private StockModels() {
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
        public boolean success = false;
        public String errorMessage = "";

        public double getDailyChangePercent() {
            if (prevDayClose <= 0.0 || currentPrice <= 0.0) {
                return 0.0;
            }
            return ((currentPrice - prevDayClose) / prevDayClose) * 100.0;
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
        public String krRateText = "--";
        public String usRateText = "--";
        public String fetchedDate = "";

        public String toJsonString() {
            JSONObject obj = new JSONObject();
            try {
                obj.put("usdKrwText", usdKrwText);
                obj.put("krRateText", krRateText);
                obj.put("usRateText", usRateText);
                obj.put("fetchedDate", fetchedDate);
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
                snap.krRateText = obj.optString("krRateText", "--");
                snap.usRateText = obj.optString("usRateText", "--");
                snap.fetchedDate = obj.optString("fetchedDate", "");
                return snap;
            } catch (Exception e) {
                return null;
            }
        }
    }
}
