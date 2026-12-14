package roy.vk.client;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int DEFAULT_HEADER_COLOR = Color.rgb(33, 150, 243);
    private static final int WHITE = Color.WHITE;
    private static final int INACTIVE_TAB = Color.rgb(187, 222, 251);
    private static final int TEXT = Color.rgb(45, 45, 45);
    private static final String PREFERENCES = "royvk_preferences";
    private static final String THEME_MODE = "theme_mode";
    private static final String OLED_BLACK = "oled_black";
    private static final String HEADER_COLOR = "header_color";
    private static final String LAST_UPDATE_CHECK = "last_update_check";
    private static final String PENDING_DOWNLOAD = "pending_download";
    private static final long UPDATE_INTERVAL_MILLIS = 24L * 60L * 60L * 1000L;
    private static final String RELEASE_ASSET_NAME = "app-release.apk";
    private static final String GITHUB_LATEST_RELEASE =
            "https://api.github.com/repos/unpredictable1996/RoyVK/releases/latest";
    private static final String FEED_URL = "https://m.vk.ru/feed";
    private static final String MESSAGES_URL = "https://m.vk.ru/im";
    private static final String FRIENDS_URL = "https://m.vk.ru/friends";
    private static final String PROFILE_URL = "https://m.vk.ru/";
    private static final String GROUPS_URL = "https://m.vk.ru/groups";
    private static final String AUDIO_URL = "https://m.vk.ru/audio";

    private LinearLayout body;
    private LinearLayout header;
    private LinearLayout home;
    private WebView webView;
    private ProgressBar progress;
    private Button homeTab;
    private Button messagesTab;
    private Button newsTab;
    private int activeTab = R.string.home_tab;
    private int surfaceColor;
    private int textColor;
    private boolean inSettings;
    private boolean inSettingsSubpage;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private BroadcastReceiver downloadReceiver;
    private boolean resumed;
    private TextView cacheSizeView;
    private BackNavigation backNavigation;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        if (isDarkThemeSelected()) {
            setTheme(R.style.Theme_RoyVK_Dark);
        }
        super.onCreate(savedInstanceState);
        applyPalette();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(surfaceColor);

        header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(headerColor());
        header.setPadding(dp(14), dp(10), dp(8), 0);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.title);
        title.setTextSize(22);
        title.setTextColor(WHITE);
        title.setGravity(Gravity.CENTER_VERTICAL);

        Button settings = new Button(this);
        settings.setText(R.string.settings_glyph);
        settings.setTextSize(22);
        settings.setTextColor(WHITE);
        settings.setContentDescription(getString(R.string.settings));
        settings.setBackgroundColor(Color.TRANSPARENT);
        settings.setGravity(Gravity.CENTER);
        settings.setMinHeight(0);
        settings.setMinimumHeight(0);
        settings.setPadding(0, 0, 0, dp(4));
        settings.setOnClickListener(view -> showSettings());

        titleRow.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1));
        titleRow.addView(settings, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        homeTab = tab(R.string.home_tab);
        messagesTab = tab(R.string.messages_tab);
        newsTab = tab(R.string.news_tab);
        homeTab.setOnClickListener(view -> showHome());
        messagesTab.setOnClickListener(view -> showWeb(MESSAGES_URL, R.string.messages_tab));
        newsTab.setOnClickListener(view -> showWeb(FEED_URL, R.string.news_tab));
        tabs.addView(homeTab, new LinearLayout.LayoutParams(0, dp(42), 1));
        tabs.addView(messagesTab, new LinearLayout.LayoutParams(0, dp(42), 1));
        tabs.addView(newsTab, new LinearLayout.LayoutParams(0, dp(42), 1));

        header.addView(titleRow);
        header.addView(tabs);
        root.addView(header);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.INVISIBLE);
        root.addView(progress, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(2)));

        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        root.addView(body, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) backNavigation = new BackNavigation();

        buildHome();
        showHome();

        checkForUpdates(false);
    }

    private void buildHome() {
        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setPadding(0, dp(8), 0, 0);
        home.setBackgroundColor(surfaceColor);

        home.addView(menuItem(R.drawable.friends, R.string.friends, FRIENDS_URL));
        home.addView(menuItem(R.drawable.full_profile, R.string.profile, PROFILE_URL));
        home.addView(menuItem(R.drawable.groups, R.string.groups, GROUPS_URL));
        home.addView(menuItem(R.drawable.audio, R.string.audio, AUDIO_URL));
    }

    private View menuItem(int iconResource, int label, String url) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), 0, dp(12), 0);
        row.setBackgroundColor(surfaceColor);
        row.setOnClickListener(view -> showWeb(url, R.string.home_tab));

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconResource);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setContentDescription(getString(label));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(21);
        text.setTextColor(textColor);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setPadding(dp(18), 0, 0, 0);

        row.addView(icon, new LinearLayout.LayoutParams(dp(45), dp(56)));
        row.addView(text, new LinearLayout.LayoutParams(0, dp(56), 1));
        return row;
    }

    private Button tab(int label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(0, 0, 0, 0);
        return button;
    }

    private void showHome() {
        if (Build.VERSION.SDK_INT >= 33 && backNavigation != null) backNavigation.setEnabled(false);
        inSettings = false;
        activeTab = R.string.home_tab;
        updateTabs();
        body.removeAllViews();
        body.addView(home, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private void showWeb(String url, int selectedTab) {
        if (Build.VERSION.SDK_INT >= 33 && backNavigation != null) backNavigation.setEnabled(true);
        inSettings = false;
        activeTab = selectedTab;
        updateTabs();
        body.removeAllViews();
        if (webView == null) {
            webView = new WebView(this);
            configureWebView();
        }
        body.addView(webView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        webView.loadUrl(url);
    }

    private void showSettings() {
        if (Build.VERSION.SDK_INT >= 33 && backNavigation != null) backNavigation.setEnabled(true);
        inSettings = true;
        inSettingsSubpage = false;
        body.removeAllViews();

        LinearLayout settings = new LinearLayout(this);
        settings.setOrientation(LinearLayout.VERTICAL);
        settings.setPadding(dp(18), dp(18), dp(18), dp(12));
        settings.setBackgroundColor(surfaceColor);

        TextView heading = new TextView(this);
        heading.setText(R.string.settings);
        heading.setTextSize(22);
        heading.setTextColor(textColor);
        settings.addView(heading, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));

        settings.addView(settingsItem(R.string.theme, R.string.theme_summary,
                view -> showThemeSettings()));
        settings.addView(settingsItem(R.string.header_background, R.string.header_background_summary,
                view -> showHeaderColorSettings()));

        Button checkUpdates = new Button(this);
        checkUpdates.setText(R.string.check_updates);
        checkUpdates.setTextColor(textColor);
        checkUpdates.setAllCaps(false);
        checkUpdates.setOnClickListener(view -> checkForUpdates(true));
        settings.addView(checkUpdates, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)));

        TextView cacheTitle = new TextView(this);
        cacheTitle.setText(R.string.cache_title);
        cacheTitle.setTextSize(15);
        cacheTitle.setTextColor(secondaryTextColor());
        cacheTitle.setPadding(0, dp(14), 0, 0);
        settings.addView(cacheTitle);

        cacheSizeView = new TextView(this);
        cacheSizeView.setTextSize(16);
        cacheSizeView.setTextColor(textColor);
        cacheSizeView.setPadding(0, dp(4), 0, 0);
        settings.addView(cacheSizeView);

        Button clearCache = new Button(this);
        clearCache.setText(R.string.clear_cache);
        clearCache.setTextColor(textColor);
        clearCache.setAllCaps(false);
        clearCache.setOnClickListener(view -> confirmCacheClear());
        settings.addView(clearCache, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)));
        updateCacheSize();

        View spacer = new View(this);
        settings.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));

        TextView version = new TextView(this);
        version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));
        version.setTextSize(12);
        version.setTextColor(secondaryTextColor());
        version.setGravity(Gravity.CENTER_HORIZONTAL);
        settings.addView(version, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(28)));

        body.addView(settings, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private View settingsItem(int titleText, int summaryText, View.OnClickListener listener) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(0, dp(8), 0, dp(8));
        item.setBackgroundColor(surfaceColor);
        item.setOnClickListener(listener);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(18);
        title.setTextColor(textColor);
        item.addView(title);

        TextView summary = new TextView(this);
        summary.setText(summaryText);
        summary.setTextSize(14);
        summary.setTextColor(secondaryTextColor());
        summary.setPadding(0, dp(2), 0, 0);
        item.addView(summary);
        return item;
    }

    private void showThemeSettings() {
        inSettings = true;
        inSettingsSubpage = true;
        body.removeAllViews();

        LinearLayout page = settingsPage(R.string.theme);
        SharedPreferences preferences = preferences();
        RadioGroup themeChoices = new RadioGroup(this);
        RadioButton light = themeChoice(R.string.theme_light, R.id.theme_light);
        RadioButton dark = themeChoice(R.string.theme_dark, R.id.theme_dark);
        RadioButton system = themeChoice(R.string.theme_system, R.id.theme_system);
        themeChoices.addView(light);
        themeChoices.addView(dark);
        themeChoices.addView(system);
        String selectedMode = preferences.getString(THEME_MODE, "light");
        themeChoices.check(selectedMode.equals("dark") ? R.id.theme_dark
                : selectedMode.equals("system") ? R.id.theme_system : R.id.theme_light);
        themeChoices.setOnCheckedChangeListener((group, checkedId) -> {
            String mode = checkedId == R.id.theme_dark ? "dark"
                    : checkedId == R.id.theme_system ? "system" : "light";
            preferences.edit().putString(THEME_MODE, mode).apply();
            recreate();
        });
        page.addView(themeChoices);

        CheckBox oled = new CheckBox(this);
        oled.setText(R.string.oled_black);
        oled.setTextSize(16);
        oled.setTextColor(textColor);
        oled.setChecked(preferences.getBoolean(OLED_BLACK, false));
        oled.setOnCheckedChangeListener((buttonView, checked) -> {
            preferences.edit().putBoolean(OLED_BLACK, checked).apply();
            recreate();
        });
        page.addView(oled, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        body.addView(page, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private void showHeaderColorSettings() {
        inSettings = true;
        inSettingsSubpage = true;
        body.removeAllViews();

        LinearLayout page = settingsPage(R.string.header_background);
        TextView hint = new TextView(this);
        hint.setText(R.string.choose_header_color);
        hint.setTextSize(15);
        hint.setTextColor(secondaryTextColor());
        hint.setPadding(0, 0, 0, dp(10));
        page.addView(hint);

        int[] colors = {
                Color.rgb(244, 67, 54), Color.rgb(233, 30, 99), Color.rgb(156, 39, 176), Color.rgb(103, 58, 183),
                Color.rgb(63, 81, 181), DEFAULT_HEADER_COLOR, Color.rgb(3, 169, 244), Color.rgb(0, 188, 212),
                Color.rgb(0, 150, 136), Color.rgb(76, 175, 80), Color.rgb(139, 195, 74), Color.rgb(205, 220, 57),
                Color.rgb(255, 235, 59), Color.rgb(255, 193, 7), Color.rgb(255, 152, 0), Color.rgb(255, 87, 34),
                Color.rgb(121, 85, 72), Color.rgb(158, 158, 158), Color.rgb(96, 125, 139), Color.BLACK
        };
        GridLayout palette = new GridLayout(this);
        palette.setColumnCount(4);
        palette.setUseDefaultMargins(false);
        for (int color : colors) {
            View swatch = new View(this);
            swatch.setBackgroundColor(color);
            swatch.setContentDescription(getString(R.string.select_color));
            swatch.setOnClickListener(view -> {
                preferences().edit().putInt(HEADER_COLOR, color).apply();
                header.setBackgroundColor(color);
                Toast.makeText(this, R.string.header_color_saved, Toast.LENGTH_SHORT).show();
            });
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.height = dp(72);
            palette.addView(swatch, params);
        }
        page.addView(palette, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        body.addView(page, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private LinearLayout settingsPage(int headingText) {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(18), dp(18), dp(12));
        page.setBackgroundColor(surfaceColor);
        TextView heading = new TextView(this);
        heading.setText(headingText);
        heading.setTextSize(22);
        heading.setTextColor(textColor);
        page.addView(heading, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
        return page;
    }

    private RadioButton themeChoice(int text, int id) {
        RadioButton option = new RadioButton(this);
        option.setId(id);
        option.setText(text);
        option.setTextSize(16);
        option.setTextColor(textColor);
        option.setMinHeight(0);
        option.setMinimumHeight(0);
        option.setPadding(0, dp(4), 0, dp(4));
        return option;
    }

    private void updateTabs() {
        setTabState(homeTab, R.string.home_tab);
        setTabState(messagesTab, R.string.messages_tab);
        setTabState(newsTab, R.string.news_tab);
    }

    private void setTabState(Button tab, int label) {
        boolean selected = label == activeTab;
        tab.setTextColor(selected ? WHITE : INACTIVE_TAB);
        tab.setAlpha(selected ? 1f : 0.9f);
    }

    // VK requires scripts. Do not expose a JavaScript bridge or local app data.
    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        android.webkit.WebSettings settings = webView.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setBuiltInZoomControls(false);
        webView.getSettings().setSupportMultipleWindows(false);
        webView.setBackgroundColor(surfaceColor);
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.getSettings(), isDarkThemeSelected());
        }
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return routeLink(request.getUrl(), request.isForMainFrame());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return routeLink(Uri.parse(url), true);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress == 100 ? View.INVISIBLE : View.VISIBLE);
            }
        });
    }

    private boolean routeLink(Uri url, boolean mainFrame) {
        if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null
                || url.getUserInfo() != null || url.toString().contains("\\")) return true;
        if (isVkHost(url.getHost()) && (url.getPort() == -1 || url.getPort() == 443)) return false;
        if (mainFrame) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
                Toast.makeText(this, R.string.link_unavailable, Toast.LENGTH_SHORT).show();
            }
        }
        return true;
    }

    private boolean isVkHost(String host) {
        if (host == null) return false;
        String normalized = host.toLowerCase(Locale.ROOT);
        return normalized.equals("vk.com") || normalized.endsWith(".vk.com")
                || normalized.equals("vk.ru") || normalized.endsWith(".vk.ru")
                || normalized.equals("vk.me") || normalized.endsWith(".vk.me");
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private SharedPreferences preferences() {
        return getSharedPreferences(PREFERENCES, MODE_PRIVATE);
    }

    private void applyPalette() {
        String mode = preferences().getString(THEME_MODE, "light");
        boolean dark = isDarkThemeSelected();
        if (dark) {
            surfaceColor = preferences().getBoolean(OLED_BLACK, false) ? Color.BLACK : Color.rgb(30, 30, 30);
            textColor = Color.rgb(245, 245, 245);
        } else {
            surfaceColor = WHITE;
            textColor = TEXT;
        }
    }

    private boolean isDarkThemeSelected() {
        String mode = preferences().getString(THEME_MODE, "light");
        boolean systemDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return mode.equals("dark") || (mode.equals("system") && systemDark);
    }

    private int secondaryTextColor() {
        return textColor == TEXT ? Color.rgb(117, 117, 117) : Color.rgb(170, 170, 170);
    }

    private int headerColor() {
        return preferences().getInt(HEADER_COLOR, DEFAULT_HEADER_COLOR);
    }

    private void updateCacheSize() {
        if (cacheSizeView == null) return;
        new Thread(() -> {
            long bytes = directorySize(getCacheDir()) + directorySize(getExternalCacheDir());
            mainHandler.post(() -> {
                if (cacheSizeView != null) {
                    cacheSizeView.setText(getString(R.string.cache_size, formatBytes(bytes)));
                }
            });
        }).start();
    }

    private void confirmCacheClear() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_cache_title)
                .setMessage(R.string.clear_cache_message)
                .setNegativeButton(R.string.later, null)
                .setPositiveButton(R.string.clear, (dialog, which) -> clearCache())
                .show();
    }

    private void clearCache() {
        new Thread(() -> {
            if (webView != null) {
                mainHandler.post(() -> {
                    webView.clearCache(true);
                    webView.clearHistory();
                    webView.clearFormData();
                });
            }
            clearDirectoryContents(getCacheDir());
            clearDirectoryContents(getExternalCacheDir());
            mainHandler.post(() -> {
                Toast.makeText(this, R.string.cache_cleared, Toast.LENGTH_SHORT).show();
                updateCacheSize();
            });
        }).start();
    }

    private long directorySize(File file) {
        if (file == null || !file.exists()) return 0L;
        if (file.isFile()) return file.length();
        long total = 0L;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) total += directorySize(child);
        }
        return total;
    }

    private void clearDirectoryContents(File directory) {
        if (directory == null) return;
        File[] children = directory.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
    }

    private void deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursively(child);
            }
        }
        file.delete();
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024L) return "0 КБ";
        if (bytes < 1024L * 1024L) return bytes / 1024L + " КБ";
        return String.format(Locale.getDefault(), "%.1f МБ", bytes / (1024d * 1024d));
    }

    private void checkForUpdates(boolean userRequested) {
        long now = System.currentTimeMillis();
        long lastCheck = preferences().getLong(LAST_UPDATE_CHECK, 0L);
        if (!userRequested && now - lastCheck < UPDATE_INTERVAL_MILLIS) return;
        preferences().edit().putLong(LAST_UPDATE_CHECK, now).apply();
        if (userRequested) Toast.makeText(this, R.string.checking_updates, Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                UpdateInfo update = fetchUpdate();
                mainHandler.post(() -> {
                    if (update == null) {
                        if (userRequested) Toast.makeText(this, R.string.no_updates, Toast.LENGTH_SHORT).show();
                    } else {
                        showUpdateDialog(update);
                    }
                });
            } catch (Exception error) {
                if (userRequested) {
                    mainHandler.post(() -> Toast.makeText(this, R.string.update_check_error, Toast.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private UpdateInfo fetchUpdate() throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(GITHUB_LATEST_RELEASE).openConnection();
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(10_000);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "RoyVK-Android");
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return null;
            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
            }
            JSONObject release = new JSONObject(response.toString());
            String version = release.optString("tag_name");
            if (!isNewerVersion(version)) return null;
            JSONArray assets = release.optJSONArray("assets");
            if (assets == null) return null;
            for (int index = 0; index < assets.length(); index++) {
                JSONObject asset = assets.getJSONObject(index);
                if (RELEASE_ASSET_NAME.equals(asset.optString("name"))) {
                    String url = asset.optString("browser_download_url");
                    Uri uri = Uri.parse(url);
                    if ("https".equals(uri.getScheme()) && "github.com".equals(uri.getHost())) {
                        return new UpdateInfo(version, url);
                    }
                }
            }
            return null;
        } finally {
            connection.disconnect();
        }
    }

    private boolean isNewerVersion(String candidate) {
        int[] available = versionParts(candidate);
        int[] installed = versionParts(BuildConfig.VERSION_NAME);
        for (int index = 0; index < Math.max(available.length, installed.length); index++) {
            int remote = index < available.length ? available[index] : 0;
            int local = index < installed.length ? installed[index] : 0;
            if (remote != local) return remote > local;
        }
        return false;
    }

    private int[] versionParts(String version) {
        String normalized = version.replaceFirst("^[vV]", "").split("[-+]", 2)[0];
        String[] pieces = normalized.split("\\.");
        int[] values = new int[pieces.length];
        for (int index = 0; index < pieces.length; index++) {
            try {
                values[index] = Integer.parseInt(pieces[index]);
            } catch (NumberFormatException error) {
                return new int[]{0};
            }
        }
        return values;
    }

    private void showUpdateDialog(UpdateInfo update) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.update_available_title)
                .setMessage(getString(R.string.update_available_message, update.version))
                .setNegativeButton(R.string.later, null)
                .setPositiveButton(R.string.download_update, (dialog, which) -> downloadUpdate(update))
                .show();
    }

    private void downloadUpdate(UpdateInfo update) {
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(update.downloadUrl));
        request.setTitle("RoyVK " + update.version);
        request.setDescription(getString(R.string.update_downloading));
        request.setMimeType("application/vnd.android.package-archive");
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS,
                "RoyVK-" + update.version.replaceAll("[^A-Za-z0-9._-]", "") + ".apk");
        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        long downloadId = manager.enqueue(request);
        preferences().edit().putLong(PENDING_DOWNLOAD, downloadId).apply();
        Toast.makeText(this, R.string.update_downloading, Toast.LENGTH_SHORT).show();
    }

    @Override
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag") // Flags are unavailable before API 33.
    protected void onResume() {
        super.onResume();
        resumed = true;
        downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                        == preferences().getLong(PENDING_DOWNLOAD, -2L)) checkPendingUpdate();
            }
        };
        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) {
            // DownloadManager runs outside our UID. Always re-query its actual status.
            registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(downloadReceiver, filter);
        }
        checkPendingUpdate();
    }

    @Override
    protected void onPause() {
        resumed = false;
        unregisterReceiver(downloadReceiver);
        super.onPause();
    }

    private boolean checkingDownload;
    private boolean recheckDownload;

    private void checkPendingUpdate() {
        long id = preferences().getLong(PENDING_DOWNLOAD, -1L);
        if (id < 0 || !resumed) return;
        if (checkingDownload) {
            recheckDownload = true;
            return;
        }
        recheckDownload = false;
        checkingDownload = true;
        new Thread(() -> {
            DownloadManager manager = getSystemService(DownloadManager.class);
            Uri verified = null;
            boolean terminal = true;
            try (Cursor cursor = manager.query(new DownloadManager.Query().setFilterById(id))) {
                if (cursor != null && cursor.moveToFirst()) {
                    int status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        String local = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI));
                        if (local != null && matchesRelease(Uri.parse(local).getPath())) {
                            verified = manager.getUriForDownloadedFile(id);
                        }
                    } else {
                        terminal = status == DownloadManager.STATUS_FAILED;
                    }
                }
            } catch (Exception ignored) {
                // Fail closed on an unreadable or invalid archive.
            }
            Uri apk = verified;
            boolean complete = terminal;
            mainHandler.post(() -> {
                checkingDownload = false;
                if (!resumed) return;
                if (!complete || preferences().getLong(PENDING_DOWNLOAD, -1L) != id) {
                    if (recheckDownload) checkPendingUpdate();
                    return;
                }
                preferences().edit().remove(PENDING_DOWNLOAD).apply();
                if (apk != null) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW)
                                .setDataAndType(apk, "application/vnd.android.package-archive")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                        return;
                    } catch (android.content.ActivityNotFoundException | SecurityException ignored) {
                        // Show the same error as for an unavailable download.
                    }
                }
                Toast.makeText(this, R.string.update_download_error, Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    @SuppressWarnings("deprecation")
    private boolean matchesRelease(String path) throws PackageManager.NameNotFoundException {
        if (path == null) return false;
        PackageManager pm = getPackageManager();
        int flags = Build.VERSION.SDK_INT >= 28
                ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo candidate = pm.getPackageArchiveInfo(path, flags);
        if (candidate == null || !getPackageName().equals(candidate.packageName)) return false;
        PackageInfo installed = pm.getPackageInfo(getPackageName(), flags);
        if (Build.VERSION.SDK_INT >= 28) {
            return candidate.getLongVersionCode() > installed.getLongVersionCode()
                    && candidate.signingInfo != null && installed.signingInfo != null
                    && java.util.Arrays.equals(candidate.signingInfo.getApkContentsSigners(),
                            installed.signingInfo.getApkContentsSigners());
        }
        return candidate.versionCode > installed.versionCode && candidate.signatures != null
                && java.util.Arrays.equals(candidate.signatures, installed.signatures);
    }
    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= 33 && backNavigation != null) backNavigation.setEnabled(false);

        super.onDestroy();
    }

    private static final class UpdateInfo {
        final String version;
        final String downloadUrl;

        UpdateInfo(String version, String downloadUrl) {
            this.version = version;
            this.downloadUrl = downloadUrl;
        }
    }

    // Let Android handle back on the home screen, including its system preview.
    @androidx.annotation.RequiresApi(33)
    private final class BackNavigation implements android.window.OnBackInvokedCallback {
        private boolean enabled;

        void setEnabled(boolean enable) {
            if (enabled == enable) return;
            if (enable) {
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this);
            } else {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(this);
            }
            enabled = enable;
        }

        @Override public void onBackInvoked() {
            navigateBack();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("GestureBackNavigation") // Legacy fallback. API 33+ uses BackNavigation.
    public void onBackPressed() {
        if (!navigateBack()) super.onBackPressed();
    }

    private boolean navigateBack() {
        if (inSettings) {
            if (inSettingsSubpage) showSettings();
            else showHome();
        } else if (webView != null && webView.getParent() != null) {
            if (webView.canGoBack()) {
                webView.goBack();
            } else {
                showHome();
            }
        } else {
            return false;
        }
        return true;
    }
}
