package org.matiasdesu.thinklauncherv2.settings;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.matiasdesu.thinklauncherv2.R;
import org.matiasdesu.thinklauncherv2.utils.ThemeUtils;

public class HomeScreenSettingsActivity extends BaseSettingsActivity {

    @Override
    protected int getLayoutResId() {
        return R.layout.activity_home_screen_settings;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int bgColor = ThemeUtils.getBgColor(theme, this);
        LinearLayout root = findViewById(R.id.root_layout);
        root.setBackgroundColor(bgColor);

        findViewById(R.id.home_settings_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeSettingsActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        findViewById(R.id.time_settings_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, TimeSettingsActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        findViewById(R.id.date_settings_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, DateSettingsActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        findViewById(R.id.text_settings_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, TextSettingsActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        findViewById(R.id.icon_settings_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, IconSettingsActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        findViewById(R.id.wallpaper_settings_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, WallpaperSettingsActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        findViewById(R.id.home_screen_padding_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeScreenPaddingActivity.class);
            if (!screenAnimations) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            }
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
        });

        LinearLayout settingsContainer = findViewById(R.id.settings_items_container);
        if (settingsContainer != null) {
            float d = getResources().getDisplayMetrics().density;
            LinearLayout stockChartBtn = new LinearLayout(this);
            stockChartBtn.setOrientation(LinearLayout.HORIZONTAL);
            stockChartBtn.setGravity(Gravity.CENTER_VERTICAL);
            stockChartBtn.setClickable(true);
            stockChartBtn.setFocusable(true);
            stockChartBtn.setMinimumHeight(Math.round(64 * d));
            int padH = Math.round(16 * d);
            int padV = Math.round(12 * d);
            stockChartBtn.setPadding(padH, padV, padH, padV);
            stockChartBtn.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            TextView tv = new TextView(this);
            tv.setText("Stock Chart Settings:");
            tv.setTextSize(18);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            stockChartBtn.addView(tv);

            TextView arrow = new TextView(this);
            arrow.setText("→");
            arrow.setTextSize(18);
            arrow.setTypeface(null, Typeface.BOLD);
            stockChartBtn.addView(arrow);

            stockChartBtn.setOnClickListener(v -> {
                Intent intent = new Intent(this, StockChartSettingsActivity.class);
                if (!screenAnimations) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
                }
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, screenAnimations ? R.anim.slide_out_left : 0);
            });
            settingsContainer.addView(stockChartBtn);
        }

        ThemeUtils.applyThemeToViewGroup(root, theme, this);
        initPagination(null);
    }
}
