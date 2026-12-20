package org.matiasdesu.thinklauncherv2.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.matiasdesu.thinklauncherv2.R;
import org.matiasdesu.thinklauncherv2.ui.SwipePageNavigator;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages home pages functionality, including pagination and app storage per page.
 */
public class HomePagesManager {

    private final Context context;
    private final SharedPreferences prefs;
    private int currentPage = 0;
    private int homePages;
    private int homeColumns;
    private int maxApps;
    private SwipePageNavigator pageNavigator;
    private TextView pageIndicator;
    private OnPageLabelClickListener onPageLabelClick;
    private static final int MAX_VISIBLE_LABELS = 4;
    private List<String> appLabels;
    private List<String> appPackages;
    private LinearLayout[] appSlots;

    public HomePagesManager(Context context, SharedPreferences prefs, int homePages, int homeColumns, int maxApps) {
        this.context = context;
        this.prefs = prefs;
        this.homePages = homePages;
        this.homeColumns = homeColumns;
        this.maxApps = maxApps;
        this.appLabels = new ArrayList<>();
        this.appPackages = new ArrayList<>();
    }

    public void setPageIndicator(TextView pageIndicator) {
        this.pageIndicator = pageIndicator;
    }

    /** 하단 페이지 라벨을 눌렀을 때 호출된다. 인자는 이동할 페이지 번호(0부터). */
    public interface OnPageLabelClickListener {
        void onClick(int page);
    }

    public void setOnPageLabelClickListener(OnPageLabelClickListener listener) {
        this.onPageLabelClick = listener;
    }

    public void setAppSlots(LinearLayout[] appSlots) {
        this.appSlots = appSlots;
    }

    public void setupPagination(RecyclerView recyclerView, View container, int theme) {
        if (homePages > 1) {
            pageNavigator = new SwipePageNavigator(context, recyclerView, container,
                new SwipePageNavigator.PageChangeCallback() {
                    @Override
                    public void onPageChanged(int newPage) {
                        currentPage = newPage;
                        loadAppsForCurrentPage();
                        updatePageIndicator();
                    }

                    @Override
                    public int getTotalPages() {
                        return homePages;
                    }

                    @Override
                    public void updatePageIndicator() {
                        HomePagesManager.this.updatePageIndicator();
                    }
                }, theme);
            pageNavigator.setItemsPerPage(homeColumns * maxApps);
            pageNavigator.setTotalItems(homePages);
            pageNavigator.setCurrentPage(currentPage);
        }
    }

    public void loadAppsForCurrentPage() {
        appLabels.clear();
        appPackages.clear();
        int totalApps = homeColumns * maxApps;
        for (int i = 0; i < totalApps; i++) {
            String label = prefs.getString("slot_label_page_" + currentPage + "_" + i, "Empty");
            String pkg = prefs.getString("slot_pkg_page_" + currentPage + "_" + i, "");
            appLabels.add(label);
            appPackages.add(pkg);
        }
    }

    public void saveAppsForCurrentPage() {
        int totalApps = homeColumns * maxApps;
        SharedPreferences.Editor editor = prefs.edit();
        for (int i = 0; i < totalApps; i++) {
            editor.putString("slot_label_page_" + currentPage + "_" + i, appLabels.get(i))
                    .putString("slot_pkg_page_" + currentPage + "_" + i, appPackages.get(i));
        }
        editor.apply();
    }

    /** 페이지 번호 -> 라벨. 차트 켬: Sc/Home/Etc/Etc1/Etc2.. , 차트 끔: Home/Etc/Etc1/Etc2.. */
    private String getPageLabel(int page) {
        boolean stockOn = StockPrefsHelper.isStockPageEnabled(context);
        int homeIndex = stockOn ? 1 : 0;
        if (stockOn && page == 0) return "Sc";
        if (page == homeIndex) return "Home";
        if (page == homeIndex + 1) return "Etc";
        return "Etc" + (page - homeIndex - 1);
    }

    public void updatePageIndicator() {
        if (pageIndicator == null || homePages <= 1) {
            return;
        }
        int visible = Math.min(homePages, MAX_VISIBLE_LABELS);
        int start = Math.max(0, Math.min(currentPage - 1, homePages - visible));

        SpannableStringBuilder sb = new SpannableStringBuilder();
        for (int i = start; i < start + visible; i++) {
            final int page = i;
            boolean current = (i == currentPage);
            String label = current ? "[" + getPageLabel(i) + "]" : getPageLabel(i);
            if (i > start) {
                sb.append("   ");
            }
            int from = sb.length();
            sb.append(" ").append(label).append(" ");
            int to = sb.length();
            sb.setSpan(new ClickableSpan() {
                @Override
                public void onClick(View widget) {
                    if (onPageLabelClick != null && page != currentPage) {
                        onPageLabelClick.onClick(page);
                    }
                }

                @Override
                public void updateDrawState(TextPaint ds) {
                    ds.setUnderlineText(false);
                }
            }, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (current) {
                sb.setSpan(new StyleSpan(Typeface.BOLD), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        pageIndicator.setMovementMethod(LinkMovementMethod.getInstance());
        pageIndicator.setHighlightColor(Color.TRANSPARENT);
        pageIndicator.setText(sb);
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int page) {
        this.currentPage = page;
        loadAppsForCurrentPage();
        updatePageIndicator();
    }

    public List<String> getAppLabels() {
        return appLabels;
    }

    public List<String> getAppPackages() {
        return appPackages;
    }

    public void setAppLabel(int position, String label) {
        if (position >= 0 && position < appLabels.size()) {
            appLabels.set(position, label);
            saveAppsForCurrentPage();
        }
    }

    public void setAppPackage(int position, String pkg) {
        if (position >= 0 && position < appPackages.size()) {
            appPackages.set(position, pkg);
            saveAppsForCurrentPage();
        }
    }
}
