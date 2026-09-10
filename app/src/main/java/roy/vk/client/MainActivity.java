package roy.vk.client;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BLUE = Color.rgb(33, 150, 243);
    private static final int WHITE = Color.WHITE;
    private static final int INACTIVE_TAB = Color.rgb(187, 222, 251);
    private static final int TEXT = Color.rgb(45, 45, 45);
    private static final String PREFERENCES = "royvk_preferences";
    private static final String THEME_MODE = "theme_mode";
    private static final String OLED_BLACK = "oled_black";
    private static final String FEED_URL = "https://m.vk.ru/feed";
    private static final String MESSAGES_URL = "https://m.vk.ru/im";
    private static final String FRIENDS_URL = "https://m.vk.ru/friends";
    private static final String PROFILE_URL = "https://m.vk.ru/";
    private static final String GROUPS_URL = "https://m.vk.ru/groups";
    private static final String AUDIO_URL = "https://m.vk.ru/audio";

    private LinearLayout body;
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

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(BLUE);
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
        setContentView(root);

        buildHome();
        showHome();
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
        inSettings = false;
        activeTab = R.string.home_tab;
        updateTabs();
        body.removeAllViews();
        body.addView(home, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private void showWeb(String url, int selectedTab) {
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
        inSettings = true;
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

        TextView themeLabel = new TextView(this);
        themeLabel.setText(R.string.theme);
        themeLabel.setTextSize(15);
        themeLabel.setTextColor(secondaryTextColor());
        settings.addView(themeLabel);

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
        settings.addView(themeChoices);

        CheckBox oled = new CheckBox(this);
        oled.setText(R.string.oled_black);
        oled.setTextSize(16);
        oled.setTextColor(textColor);
        oled.setChecked(preferences.getBoolean(OLED_BLACK, false));
        oled.setOnCheckedChangeListener((buttonView, checked) -> {
            preferences.edit().putBoolean(OLED_BLACK, checked).apply();
            recreate();
        });
        settings.addView(oled, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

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

    private void configureWebView() {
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
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if ("https".equalsIgnoreCase(url.getScheme()) && isVkHost(url.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, url));
                return true;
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

    @Override
    public void onBackPressed() {
        if (inSettings) {
            showHome();
        } else if (webView != null && webView.getParent() != null) {
            if (webView.canGoBack()) {
                webView.goBack();
            } else {
                showHome();
            }
        } else {
            super.onBackPressed();
        }
    }
}
