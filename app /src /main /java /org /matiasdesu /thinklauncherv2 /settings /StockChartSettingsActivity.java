package org.matiasdesu.thinklauncherv2.settings;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.matiasdesu.thinklauncherv2.MainActivity;
import org.matiasdesu.thinklauncherv2.R;
import org.matiasdesu.thinklauncherv2.ui.GuardedDialog;
import org.matiasdesu.thinklauncherv2.utils.DialogEffectHelper;
import org.matiasdesu.thinklauncherv2.utils.EinkRefreshHelper;
import org.matiasdesu.thinklauncherv2.utils.FontHelper;
import org.matiasdesu.thinklauncherv2.utils.RepeatListener;
import org.matiasdesu.thinklauncherv2.utils.StockDataFetcher;
import org.matiasdesu.thinklauncherv2.utils.StockPrefsHelper;
import org.matiasdesu.thinklauncherv2.utils.ThemeUtils;

public class StockChartSettingsActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private int theme;
    private boolean screenAnimations;
    private int textColor;
    private int bgColor;
    private LinearLayout rootLayout;
    private LinearLayout itemsContainer;

    private final BroadcastReceiver homeButtonReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("android.intent.action.CLOSE_SYSTEM_DIALOGS".equals(intent.getAction())) {
                String reason = intent.getStringExtra("reason");
                if ("homekey".equals(reason)) {
                    Intent mainIntent = new Intent(StockChartSettingsActivity.this, MainActivity.class);
                    mainIntent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(mainIntent);
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = getSharedPreferences("prefs", MODE_PRIVATE);
        theme = prefs.getInt("theme", 0);
        screenAnimations = prefs.getInt("screen_animations", 0) == 1;
        bgColor = ThemeUtils.getBgColor(theme, this);
        textColor = ThemeUtils.getTextColor(theme, this);

        setTheme(ThemeUtils.isDarkTheme(theme, this) ? R.style.AppTheme_Dark : R.style.AppTheme);
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(bgColor);
            getWindow().setNavigationBarColor(bgColor);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(
                    ThemeUtils.isDarkTheme(theme, this) ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        buildUi();
        setContentView(rootLayout);
    }

    private void buildUi() {
        float d = getResources().getDisplayMetrics().density;
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(bgColor);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 상단 바
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(48 * d)));
        topBar.setPadding(Math.round(8 * d), 0, Math.round(16 * d), 0);

        ImageView backBtn = new ImageView(this);
        backBtn.setImageResource(R.drawable.back_arrow);
        backBtn.setColorFilter(textColor);
        int backSize = Math.round(40 * d);
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(backSize, backSize));
        int bp = Math.round(8 * d);
        backBtn.setPadding(bp, bp, bp, bp);
        backBtn.setOnClickListener(v -> onBackPressed());

        TextView titleTv = new TextView(this);
        titleTv.setText("Stock Chart Settings");
        titleTv.setTextColor(textColor);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleTv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.leftMargin = Math.round(8 * d);
        titleTv.setLayoutParams(titleLp);

        topBar.addView(backBtn);
        topBar.addView(titleTv);
        rootLayout.addView(topBar);

        View divider = new View(this);
        divider.setBackgroundColor(textColor);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(2 * d)));
        rootLayout.addView(divider);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        itemsContainer = new LinearLayout(this);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);
        int padH = Math.round(16 * d);
        int padV = Math.round(8 * d);
        itemsContainer.setPadding(padH, padV, padH, padV);
        scrollView.addView(itemsContainer);
        rootLayout.addView(scrollView);

        // --- 설정 항목들 ---
        addToggleRow("2페이지 차트 표시", StockPrefsHelper.isStockPageEnabled(this), val -> {
            StockPrefsHelper.setStockPageEnabled(this, val);
        });

        addSectionLabel("상단 기본 지표");
        addToggleRow("원달러 환율 (USD/KRW)", StockPrefsHelper.showUsdKrw(this),
                val -> StockPrefsHelper.setShowUsdKrw(this, val));
        addToggleRow("한국 금리", StockPrefsHelper.showKrRate(this),
                val -> StockPrefsHelper.setShowKrRate(this, val));
        addActionRow("한국 금리 직접 입력", () -> {
            String cur = StockPrefsHelper.getKrRateCustom(this);
            return cur.isEmpty() ? "자동 조회" : cur + "%";
        }, this::showKrRateDialog);
        addToggleRow("미국 금리", StockPrefsHelper.showUsRate(this),
                val -> StockPrefsHelper.setShowUsRate(this, val));

        addSectionLabel("차트 종목 (1~3)");
        for (int i = 0; i < StockPrefsHelper.CHART_COUNT; i++) {
            final int idx = i;
            addActionRow("차트 " + (i + 1), () -> formatTickerRowValue(idx),
                    v -> showTickerDialog(idx, (TextView) v));
        }

        addSectionLabel("차트 표시 옵션");
        addStepperRow("표시 기간", () -> StockPrefsHelper.RANGE_LABELS[StockPrefsHelper.getRangeIndex(this)],
                () -> {
                    int idx = (StockPrefsHelper.getRangeIndex(this) - 1 + StockPrefsHelper.RANGES.length)
                            % StockPrefsHelper.RANGES.length;
                    StockPrefsHelper.setRange(this, StockPrefsHelper.RANGES[idx]);
                },
                () -> {
                    int idx = (StockPrefsHelper.getRangeIndex(this) + 1) % StockPrefsHelper.RANGES.length;
                    StockPrefsHelper.setRange(this, StockPrefsHelper.RANGES[idx]);
                }, false);

        addToggleRow("로그 차트 (Log)", StockPrefsHelper.isLogScale(this),
                val -> StockPrefsHelper.setLogScale(this, val));

        addSectionLabel("UI 크기 및 여백");
        addStepperRow("차트 높이 (dp)", () -> String.valueOf(StockPrefsHelper.getChartHeightDp(this)),
                () -> StockPrefsHelper.setChartHeightDp(this, StockPrefsHelper.getChartHeightDp(this) - 5),
                () -> StockPrefsHelper.setChartHeightDp(this, StockPrefsHelper.getChartHeightDp(this) + 5), true);

        addStepperRow("텍스트 크기 (sp)", () -> String.valueOf(StockPrefsHelper.getTextSizeSp(this)),
                () -> StockPrefsHelper.setTextSizeSp(this, StockPrefsHelper.getTextSizeSp(this) - 1),
                () -> StockPrefsHelper.setTextSizeSp(this, StockPrefsHelper.getTextSizeSp(this) + 1), true);

        addStepperRow("상단 여백 (dp)", () -> String.valueOf(StockPrefsHelper.getPaddingTopDp(this)),
                () -> StockPrefsHelper.setPaddingTopDp(this, StockPrefsHelper.getPaddingTopDp(this) - 2),
                () -> StockPrefsHelper.setPaddingTopDp(this, StockPrefsHelper.getPaddingTopDp(this) + 2), true);

        addStepperRow("하단 여백 (dp)", () -> String.valueOf(StockPrefsHelper.getPaddingBottomDp(this)),
                () -> StockPrefsHelper.setPaddingBottomDp(this, StockPrefsHelper.getPaddingBottomDp(this) - 2),
                () -> StockPrefsHelper.setPaddingBottomDp(this, StockPrefsHelper.getPaddingBottomDp(this) + 2), true);

        addStepperRow("좌측 여백 (dp)", () -> String.valueOf(StockPrefsHelper.getPaddingLeftDp(this)),
                () -> StockPrefsHelper.setPaddingLeftDp(this, StockPrefsHelper.getPaddingLeftDp(this) - 2),
                () -> StockPrefsHelper.setPaddingLeftDp(this, StockPrefsHelper.getPaddingLeftDp(this) + 2), true);

        addStepperRow("우측 여백 (dp)", () -> String.valueOf(StockPrefsHelper.getPaddingRightDp(this)),
                () -> StockPrefsHelper.setPaddingRightDp(this, StockPrefsHelper.getPaddingRightDp(this) - 2),
                () -> StockPrefsHelper.setPaddingRightDp(this, StockPrefsHelper.getPaddingRightDp(this) + 2), true);

        addSectionLabel("데이터");
        addActionRow("데이터 지금 새로고침", () -> "실행", v -> {
            Toast.makeText(this, "갱신 중...", Toast.LENGTH_SHORT).show();
            StockDataFetcher.loadAllAsync(this, true, (macro, charts) ->
                    Toast.makeText(this, "주식 데이터 갱신 완료", Toast.LENGTH_SHORT).show());
        });
    }

    private String formatTickerRowValue(int index) {
        String sym = StockPrefsHelper.getSymbol(this, index);
        String lbl = StockPrefsHelper.getLabel(this, index);
        if (sym == null || sym.isEmpty()) return "없음";
        if (lbl != null && !lbl.isEmpty()) return lbl + " (" + sym + ")";
        return sym;
    }

    private void addSectionLabel(String text) {
        float d = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(14 * d);
        lp.bottomMargin = Math.round(4 * d);
        tv.setLayoutParams(lp);
        itemsContainer.addView(tv);
    }

    private interface ValueProvider {
        String get();
    }

    private interface ToggleCallback {
        void onChanged(boolean value);
    }

    private void addToggleRow(String label, boolean initial, ToggleCallback callback) {
        final boolean[] state = { initial };
        addStepperRow(label, () -> state[0] ? "ON" : "OFF",
                () -> {
                    state[0] = !state[0];
                    callback.onChanged(state[0]);
                },
                () -> {
                    state[0] = !state[0];
                    callback.onChanged(state[0]);
                }, false);
    }

    private void addStepperRow(String label, ValueProvider provider, Runnable onMinus, Runnable onPlus, boolean repeat) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = Math.round(6 * d);
        rowLp.bottomMargin = Math.round(6 * d);
        row.setLayoutParams(rowLp);

        TextView labelTv = new TextView(this);
        labelTv.setText(label + ":");
        labelTv.setTextColor(textColor);
        labelTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        labelTv.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView minusBtn = createSquareButton("-");
        TextView valueTv = new TextView(this);
        valueTv.setText(provider.get());
        valueTv.setTextColor(textColor);
        valueTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        valueTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(
                Math.round(64 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
        valueTv.setLayoutParams(valLp);
        TextView plusBtn = createSquareButton("+");

        if (repeat) {
            minusBtn.setOnTouchListener(new RepeatListener(v -> {
                onMinus.run();
                valueTv.setText(provider.get());
            }));
            plusBtn.setOnTouchListener(new RepeatListener(v -> {
                onPlus.run();
                valueTv.setText(provider.get());
            }));
        } else {
            minusBtn.setOnClickListener(v -> {
                onMinus.run();
                valueTv.setText(provider.get());
            });
            plusBtn.setOnClickListener(v -> {
                onPlus.run();
                valueTv.setText(provider.get());
            });
        }

        row.addView(labelTv);
        row.addView(minusBtn);
        row.addView(valueTv);
        row.addView(plusBtn);
        itemsContainer.addView(row);
    }

    private void addActionRow(String label, ValueProvider valueProvider, View.OnClickListener onClick) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = Math.round(6 * d);
        rowLp.bottomMargin = Math.round(6 * d);
        row.setLayoutParams(rowLp);

        TextView labelTv = new TextView(this);
        labelTv.setText(label + ":");
        labelTv.setTextColor(textColor);
        labelTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        labelTv.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView actionBtn = new TextView(this);
        actionBtn.setText(valueProvider.get());
        actionBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        actionBtn.setGravity(Gravity.CENTER);
        actionBtn.setMaxWidth(Math.round(170 * d));
        actionBtn.setSingleLine(true);
        ThemeUtils.applyButtonTheme(actionBtn, theme, this);
        int padH = Math.round(10 * d);
        int padV = Math.round(6 * d);
        actionBtn.setPadding(padH, padV, padH, padV);
        actionBtn.setOnClickListener(onClick);

        row.addView(labelTv);
        row.addView(actionBtn);
        itemsContainer.addView(row);
    }

    private TextView createSquareButton(String text) {
        float d = getResources().getDisplayMetrics().density;
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        int size = Math.round(38 * d);
        btn.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        ThemeUtils.applyButtonTheme(btn, theme, this);
        return btn;
    }

    private void showTickerDialog(int index, TextView targetBtn) {
        GuardedDialog dialog = new GuardedDialog(this, R.style.NoAnimationDialog);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(16 * d);
        box.setPadding(pad, pad, pad, pad);
        box.setLayoutParams(new ViewGroup.LayoutParams(Math.round(300 * d), ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(box);
        int surfaceColor = DialogEffectHelper.setup(dialog, theme);
        DialogEffectHelper.applySurface(box, theme, this, surfaceColor);

        TextView symLabel = new TextView(this);
        symLabel.setText("티커 (예: 005930.KS, AAPL, ^IXIC)");
        symLabel.setTextColor(textColor);
        symLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        box.addView(symLabel);

        EditText symEdit = new EditText(this);
        symEdit.setSingleLine(true);
        symEdit.setText(StockPrefsHelper.getSymbol(this, index));
        DialogEffectHelper.applyEditTextTheme(symEdit, theme, this, surfaceColor);
        int ep = Math.round(8 * d);
        symEdit.setPadding(ep, ep, ep, ep);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = Math.round(6 * d);
        eLp.bottomMargin = Math.round(12 * d);
        symEdit.setLayoutParams(eLp);
        box.addView(symEdit);

        TextView nameLabel = new TextView(this);
        nameLabel.setText("표시 이름 (비우면 자동)");
        nameLabel.setTextColor(textColor);
        nameLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        box.addView(nameLabel);

        EditText nameEdit = new EditText(this);
        nameEdit.setSingleLine(true);
        nameEdit.setText(StockPrefsHelper.getLabel(this, index));
        DialogEffectHelper.applyEditTextTheme(nameEdit, theme, this, surfaceColor);
        nameEdit.setPadding(ep, ep, ep, ep);
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nLp.topMargin = Math.round(6 * d);
        nLp.bottomMargin = Math.round(14 * d);
        nameEdit.setLayoutParams(nLp);
        box.addView(nameEdit);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancelBtn = new TextView(this);
        cancelBtn.setText("Cancel");
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        DialogEffectHelper.applyButtonTheme(cancelBtn, theme, this, surfaceColor);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = Math.round(6 * d);
        cancelBtn.setLayoutParams(b1);
        cancelBtn.setOnClickListener(v -> dialog.dismiss());

        TextView okBtn = new TextView(this);
        okBtn.setText("OK");
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        DialogEffectHelper.applyButtonTheme(okBtn, theme, this, surfaceColor);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b2.leftMargin = Math.round(6 * d);
        okBtn.setLayoutParams(b2);
        okBtn.setOnClickListener(v -> {
            StockPrefsHelper.setSymbol(this, index, symEdit.getText().toString());
            StockPrefsHelper.setLabel(this, index, nameEdit.getText().toString());
            targetBtn.setText(formatTickerRowValue(index));
            dialog.dismiss();
        });

        btnRow.addView(cancelBtn);
        btnRow.addView(okBtn);
        box.addView(btnRow);

        FontHelper.applyToViewTree(this, box);
        dialog.show();
    }

    private void showKrRateDialog(View targetView) {
        TextView targetBtn = (TextView) targetView;
        GuardedDialog dialog = new GuardedDialog(this, R.style.NoAnimationDialog);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(16 * d);
        box.setPadding(pad, pad, pad, pad);
        box.setLayoutParams(new ViewGroup.LayoutParams(Math.round(280 * d), ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(box);
        int surfaceColor = DialogEffectHelper.setup(dialog, theme);
        DialogEffectHelper.applySurface(box, theme, this, surfaceColor);

        TextView label = new TextView(this);
        label.setText("한국 금리 직접 입력 (비우면 자동)");
        label.setTextColor(textColor);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        box.addView(label);

        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setHint("예: 2.75");
        edit.setText(StockPrefsHelper.getKrRateCustom(this));
        DialogEffectHelper.applyEditTextTheme(edit, theme, this, surfaceColor);
        int ep = Math.round(8 * d);
        edit.setPadding(ep, ep, ep, ep);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = Math.round(8 * d);
        eLp.bottomMargin = Math.round(14 * d);
        edit.setLayoutParams(eLp);
        box.addView(edit);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancelBtn = new TextView(this);
        cancelBtn.setText("Cancel");
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        DialogEffectHelper.applyButtonTheme(cancelBtn, theme, this, surfaceColor);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = Math.round(6 * d);
        cancelBtn.setLayoutParams(b1);
        cancelBtn.setOnClickListener(v -> dialog.dismiss());

        TextView okBtn = new TextView(this);
        okBtn.setText("OK");
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        DialogEffectHelper.applyButtonTheme(okBtn, theme, this, surfaceColor);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b2.leftMargin = Math.round(6 * d);
        okBtn.setLayoutParams(b2);
        okBtn.setOnClickListener(v -> {
            String val = edit.getText().toString().trim();
            StockPrefsHelper.setKrRateCustom(this, val);
            targetBtn.setText(val.isEmpty() ? "자동 조회" : (val.endsWith("%") ? val : val + "%"));
            dialog.dismiss();
        });

        btnRow.addView(cancelBtn);
        btnRow.addView(okBtn);
        box.addView(btnRow);

        FontHelper.applyToViewTree(this, box);
        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(homeButtonReceiver, new IntentFilter("android.intent.action.CLOSE_SYSTEM_DIALOGS"),
                Context.RECEIVER_NOT_EXPORTED);
        FontHelper.applyToViewTree(this, rootLayout);
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(homeButtonReceiver);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            EinkRefreshHelper.refreshEink(getWindow(), prefs, prefs.getInt("eink_refresh_delay", 100));
        }
    }

    @Override
    public void onBackPressed() {
        finish();
        overridePendingTransition(R.anim.slide_in_left, screenAnimations ? R.anim.slide_out_right : 0);
    }
}
