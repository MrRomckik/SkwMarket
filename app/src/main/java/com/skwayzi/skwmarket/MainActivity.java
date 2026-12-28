package com.skwayzi.skwmarket;

import android.app.Activity;
import android.app.Dialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.compat.CompatibilityEngine;
import com.skwayzi.skwmarket.core.compat.CompatibilityResult;
import com.skwayzi.skwmarket.core.compat.Reason;
import com.skwayzi.skwmarket.core.compat.ReasonCode;
import com.skwayzi.skwmarket.core.compat.Verdict;
import com.skwayzi.skwmarket.core.device.DeviceProfile;
import com.skwayzi.skwmarket.core.resolve.Selection;
import com.skwayzi.skwmarket.core.resolve.UpdateItem;
import com.skwayzi.skwmarket.core.resolve.UpdatePlan;
import com.skwayzi.skwmarket.core.resolve.VersionResolver;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Single-screen shell of the SkwMarket Legacy client.
 *
 * <p>The catalog is loaded from public APK repositories; compatibility verdicts,
 * version selection and the update plan are computed by the shared core for the real
 * device profile. Reviews are marked as in development.</p>
 */
public class MainActivity extends Activity {

    private static final String PREFS_NAME = "skwmarket_prefs";
    private static final String KEY_THEME_PRESET = "theme_preset";
    private static final String THEME_16 = "android16";
    private static final String THEME_22 = "android22";
    private static final String THEME_44 = "android44";
    private static final String THEME_6 = "android6";

    private static final String CATEGORY_ALL = "all";

    private static final int TAB_CATALOG = 0;
    private static final int TAB_UPDATES = 1;
    private static final int TAB_DEVICE = 2;
    private static final int TAB_COUNT = 3;

    private static final int[] TAB_ICONS = {
            R.drawable.ic_tab_catalog, R.drawable.ic_tab_updates,
            R.drawable.ic_tab_device
    };
    private static final int[] TAB_ICONS_SELECTED = {
            R.drawable.ic_tab_catalog_on, R.drawable.ic_tab_updates_on,
            R.drawable.ic_tab_device_on
    };
    private static final int[] CATEGORY_CHIP_IDS = {
            R.id.chipAll, R.id.chipTools, R.id.chipGames,
            R.id.chipInternet, R.id.chipMedia, R.id.chipSystem
    };
    private static final String[] CATEGORY_VALUES = {
            CATEGORY_ALL, "tools", "games", "internet", "media", "system"
    };

    private static final String GITHUB_PROFILE_URL = "https://github.com/MrRomckik";

    private DeviceProfile profile;
    private CatalogIndex catalog;
    private CompatibilityEngine engine;
    private VersionResolver resolver;
    private Map<String, Integer> installed;

    private int currentTab = TAB_CATALOG;
    private String selectedCategory = CATEGORY_ALL;
    private String searchQuery = "";

    private View navigationDrawer;
    private View drawerScrim;
    private BroadcastReceiver downloadReceiver;

    private final View[] tabViews = new View[TAB_COUNT];
    private final ImageView[] tabIcons = new ImageView[TAB_COUNT];
    private final TextView[] tabLabels = new TextView[TAB_COUNT];
    private final View[] tabIndicators = new View[TAB_COUNT];
    private final View[] tabContents = new View[TAB_COUNT];

    private TextView[] categoryChips;
    private LinearLayout catalogList;
    private TextView catalogCount;
    private TextView catalogStatus;
    private boolean remoteCatalogLoaded;
    private boolean catalogLoading = true;
    private View catalogEmpty;
    private View catalogProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        String themePreset = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_THEME_PRESET, defaultThemePreset());
        if (THEME_16.equals(themePreset)) {
            setTheme(R.style.AppTheme16);
        } else if (THEME_22.equals(themePreset)) {
            setTheme(R.style.AppTheme22);
        } else if (THEME_6.equals(themePreset)) {
            setTheme(R.style.AppTheme6);
        } else {
            setTheme(R.style.AppTheme44);
        }
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Ui.applySystemFont(findViewById(android.R.id.content));

        registerDownloadReceiver();

        profile = DeviceProfileCollector.collect(this);
        catalog = emptyCatalog();
        engine = new CompatibilityEngine();
        resolver = new VersionResolver(engine);
        installed = Collections.emptyMap();

        setupHeader();
        setupTabs();
        applyThemePresetUi();
        setupDrawer();
        setupCatalogView();
        setupUpdatesView();
        setupDeviceView();
        selectTab(TAB_CATALOG);
        loadRemoteCatalog();
    }

    private static CatalogIndex emptyCatalog() {
        return CatalogIndex.builder()
                .repoId("skwmarket")
                .repoName("SkwMarket")
                .generatedAt(0L)
                .build();
    }

    private void loadRemoteCatalog() {
        SourceCatalog.loadRemote(profile.getAbis(), new SourceCatalog.Callback() {
            public void onStatus(final String repoName) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (catalogStatus != null) {
                            catalogStatus.setText(getString(
                                    R.string.catalog_loading_source, repoName));
                        }
                    }
                });
            }

            public void onLoaded(final java.util.List<AppEntry> apps,
                                 final java.util.Map<String, String> repos,
                                 final String repoName) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (apps == null || apps.isEmpty()) {
                            return;
                        }
                        catalogLoading = false;
                        remoteCatalogLoaded = true;
                        catalog = SourceCatalog.mergeCatalog(catalog, apps, repos);
                        renderCatalog();
                        setupUpdatesView();
                        if (catalogStatus != null) {
                            catalogStatus.setText(getString(
                                    R.string.catalog_source_connected, repoName,
                                    Integer.valueOf(apps.size())));
                        }
                    }
                });
            }

            public void onFinished() {
                runOnUiThread(new Runnable() {
                    public void run() {
                        catalogLoading = false;
                        if (remoteCatalogLoaded) {
                            Ui.toast(MainActivity.this, R.string.catalog_remote_loaded);
                        } else {
                            renderCatalog();
                            if (catalogStatus != null) {
                                catalogStatus.setText(R.string.catalog_sources_failed);
                            }
                        }
                    }
                });
            }
        });
    }

    // ---- Header -----------------------------------------------------------------

    private void setupHeader() {
        TextView greeting = (TextView) findViewById(R.id.greetingText);
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int greetingRes;
        if (hour < 5) {
            greetingRes = R.string.greeting_night;
        } else if (hour < 12) {
            greetingRes = R.string.greeting_morning;
        } else if (hour < 18) {
            greetingRes = R.string.greeting_day;
        } else {
            greetingRes = R.string.greeting_evening;
        }
        greeting.setText(greetingRes);

        findViewById(R.id.menuButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                openDrawer();
            }
        });

        EditText searchInput = (EditText) findViewById(R.id.searchInput);
        searchInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                searchQuery = s.toString().trim().toLowerCase(Locale.getDefault());
                renderCatalog();
                if (currentTab != TAB_CATALOG) {
                    selectTab(TAB_CATALOG);
                }
            }
        });
    }

    private void setupDrawer() {
        navigationDrawer = findViewById(R.id.navigationDrawer);
        drawerScrim = findViewById(R.id.drawerScrim);

        drawerScrim.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closeDrawer();
            }
        });

        setDrawerCategory(R.id.drawerCatalog, CATEGORY_ALL);
        setDrawerCategory(R.id.drawerTools, "tools");
        setDrawerCategory(R.id.drawerGames, "games");
        setDrawerCategory(R.id.drawerInternet, "internet");
        setDrawerCategory(R.id.drawerMedia, "media");
        setDrawerCategory(R.id.drawerSystem, "system");

        findViewById(R.id.drawerDevice).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                closeDrawer();
                selectTab(TAB_DEVICE);
            }
        });
    }

    private void setDrawerCategory(int viewId, final String category) {
        findViewById(viewId).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                selectedCategory = category;
                closeDrawer();
                selectTab(TAB_CATALOG);
                renderCatalog();
            }
        });
    }

    private void openDrawer() {
        if (navigationDrawer != null) {
            navigationDrawer.setVisibility(View.VISIBLE);
            drawerScrim.setVisibility(View.VISIBLE);
        }
    }

    private void closeDrawer() {
        if (navigationDrawer != null) {
            navigationDrawer.setVisibility(View.GONE);
            drawerScrim.setVisibility(View.GONE);
        }
    }

    @Override
    public void onBackPressed() {
        if (navigationDrawer != null && navigationDrawer.getVisibility() == View.VISIBLE) {
            closeDrawer();
        } else {
            super.onBackPressed();
        }
    }

    private String defaultThemePreset() {
        int sdk = Build.VERSION.SDK_INT;
        if (sdk <= 10) {
            return THEME_16;
        }
        if (sdk <= 13) {
            return THEME_22;
        }
        if (sdk <= 22) {
            return THEME_44;
        }
        return THEME_6;
    }

    private void applyThemePresetUi() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String preset = prefs.getString(KEY_THEME_PRESET, defaultThemePreset());

        View topBar = findViewById(R.id.topBar);
        View tabBar = findViewById(R.id.tabBar);
        View appContent = findViewById(R.id.appContent);
        TextView greeting = (TextView) findViewById(R.id.greetingText);
        if (greeting != null) {
            greeting.setTextColor(getResources().getColor(
                    THEME_6.equals(preset) ? R.color.text_primary : R.color.white));
        }

        if (THEME_16.equals(preset)) {
            if (topBar != null) topBar.setBackgroundResource(R.drawable.bg_header_theme16);
            if (tabBar != null) tabBar.setBackgroundColor(getResources().getColor(R.color.surface));
            if (appContent != null) appContent.setBackgroundResource(R.drawable.bg_theme_16);
        } else if (THEME_22.equals(preset)) {
            if (topBar != null) topBar.setBackgroundResource(R.drawable.bg_header_theme22);
            if (tabBar != null) tabBar.setBackgroundColor(getResources().getColor(R.color.surface));
            if (appContent != null) appContent.setBackgroundResource(R.drawable.bg_theme_22);
        } else if (THEME_6.equals(preset)) {
            if (topBar != null) topBar.setBackgroundResource(R.drawable.bg_header_theme6);
            if (tabBar != null) tabBar.setBackgroundColor(getResources().getColor(R.color.surface));
            if (appContent != null) appContent.setBackgroundResource(R.drawable.bg_theme_6);
        } else {
            if (topBar != null) topBar.setBackgroundResource(R.drawable.bg_header_theme44);
            if (tabBar != null) tabBar.setBackgroundColor(getResources().getColor(R.color.surface));
            if (appContent != null) appContent.setBackgroundResource(R.drawable.bg_theme_44);
        }
    }

    // ---- Tabs -------------------------------------------------------------------

    private void setupTabs() {
        tabViews[0] = findViewById(R.id.tabCatalog);
        tabViews[1] = findViewById(R.id.tabUpdates);
        tabViews[2] = findViewById(R.id.tabDevice);

        tabIcons[0] = (ImageView) findViewById(R.id.iconCatalog);
        tabIcons[1] = (ImageView) findViewById(R.id.iconUpdates);
        tabIcons[2] = (ImageView) findViewById(R.id.iconDevice);

        tabLabels[0] = (TextView) findViewById(R.id.labelCatalog);
        tabLabels[1] = (TextView) findViewById(R.id.labelUpdates);
        tabLabels[2] = (TextView) findViewById(R.id.labelDevice);

        tabIndicators[0] = findViewById(R.id.indicatorCatalog);
        tabIndicators[1] = findViewById(R.id.indicatorUpdates);
        tabIndicators[2] = findViewById(R.id.indicatorDevice);

        tabContents[0] = findViewById(R.id.viewCatalog);
        tabContents[1] = findViewById(R.id.viewUpdates);
        tabContents[2] = findViewById(R.id.viewDevice);

        for (int i = 0; i < TAB_COUNT; i++) {
            tabViews[i].setOnClickListener(new TabClickListener(i));
        }
    }

    private final class TabClickListener implements View.OnClickListener {
        private final int index;

        TabClickListener(int index) {
            this.index = index;
        }

        public void onClick(View v) {
            selectTab(index);
        }
    }

    private void selectTab(int index) {
        currentTab = index;
        EditText searchInput = (EditText) findViewById(R.id.searchInput);
        if (searchInput != null) {
            searchInput.clearFocus();
        }
        int activeColor = getResources().getColor(R.color.play_green);
        int normalColor = getResources().getColor(R.color.text_secondary);
        for (int i = 0; i < TAB_COUNT; i++) {
            boolean active = i == index;
            tabViews[i].setSelected(active);
            tabIcons[i].setImageResource(active ? TAB_ICONS_SELECTED[i] : TAB_ICONS[i]);
            tabLabels[i].setTextColor(active ? activeColor : normalColor);
            tabIndicators[i].setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            tabContents[i].setVisibility(active ? View.VISIBLE : View.GONE);
        }
    }

    // ---- Catalog ----------------------------------------------------------------

    private void setupCatalogView() {
        catalogList = (LinearLayout) findViewById(R.id.catalogList);
        catalogCount = (TextView) findViewById(R.id.catalogCount);
        catalogStatus = (TextView) findViewById(R.id.catalogStatus);
        catalogEmpty = findViewById(R.id.catalogEmpty);
        catalogProgress = findViewById(R.id.catalogProgress);

        categoryChips = new TextView[CATEGORY_CHIP_IDS.length];
        for (int i = 0; i < CATEGORY_CHIP_IDS.length; i++) {
            final String category = CATEGORY_VALUES[i];
            TextView chip = (TextView) findViewById(CATEGORY_CHIP_IDS[i]);
            categoryChips[i] = chip;
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    selectedCategory = category;
                    renderCatalog();
                }
            });
        }
        renderCatalog();
    }

    private boolean matchesCategory(AppEntry app, String category) {
        return CATEGORY_ALL.equals(category) || category.equals(app.getCategory());
    }

    private boolean matchesQuery(AppEntry app, String query) {
        if (query.length() == 0) {
            return true;
        }
        Locale locale = Locale.getDefault();
        return app.getName().toLowerCase(locale).contains(query)
                || app.getPackageName().toLowerCase(locale).contains(query)
                || app.getSummary().toLowerCase(locale).contains(query);
    }

    private void renderCatalog() {
        for (int i = 0; i < categoryChips.length; i++) {
            categoryChips[i].setSelected(CATEGORY_VALUES[i].equals(selectedCategory));
        }
        catalogList.removeAllViews();
        int count = 0;
        int rendered = 0;
        for (AppEntry app : catalog.getApps()) {
            if (!matchesCategory(app, selectedCategory) || !matchesQuery(app, searchQuery)) {
                continue;
            }
            count++;
            if (rendered < 80) {
                catalogList.addView(buildAppCard(app));
                rendered++;
            }
        }
        catalogCount.setText(getString(R.string.catalog_count, Integer.valueOf(count)));
        boolean loading = catalogLoading && catalog.getApps().isEmpty();
        if (catalogProgress != null) {
            catalogProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        catalogEmpty.setVisibility(!loading && count == 0 ? View.VISIBLE : View.GONE);
    }

    private View buildAppCard(final AppEntry app) {
        View card = getLayoutInflater().inflate(R.layout.item_app_card, catalogList, false);
        Ui.applySystemFont(card);
        Selection selection = resolver.resolve(profile, app);
        AppVersion version = selection.getVersion();
        CompatibilityResult result = selection.getResult();

        TextView icon = (TextView) card.findViewById(R.id.appIcon);
        Ui.styleAppIcon(this, icon, app.getName(), app.getPackageName());

        ((TextView) card.findViewById(R.id.appName)).setText(app.getName());
        String sourceName = ExternalSource.sourceNameFor(app, version);
        if (sourceName != null) {
            ((TextView) card.findViewById(R.id.appMeta)).setText(getString(
                    R.string.source_label, sourceName));
        } else {
            ((TextView) card.findViewById(R.id.appMeta)).setText(getString(
                    R.string.details_meta, app.getPackageName(), categoryLabel(app.getCategory())));
        }
        Ui.applyVerdictBadge(this, (TextView) card.findViewById(R.id.appBadge), result.getVerdict());
        ((TextView) card.findViewById(R.id.appSummary)).setText(app.getSummary());

        LinearLayout reasons = (LinearLayout) card.findViewById(R.id.appReasons);
        populateReasons(reasons, result, hasNewerIncompatible(app, version));

        TextView versionLine = (TextView) card.findViewById(R.id.appVersionLine);
        if (version != null) {
            versionLine.setText(getString(R.string.app_version_line, version.getVersionName(),
                    formatSize(version.getSize()), String.valueOf(version.getMinSdk())));
        } else {
            versionLine.setText(R.string.app_no_compatible_version);
        }

        final AppAction action = actionFor(app, version);
        TextView actionButton = (TextView) card.findViewById(R.id.appActionButton);
        actionButton.setText(action.labelRes);
        actionButton.setEnabled(action.enabled);
        actionButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (ExternalSource.isDownloadable(app, version)) {
                    ExternalSource.download(MainActivity.this, app, version);
                }
            }
        });

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showAppDetails(app);
            }
        });
        return card;
    }

    private boolean hasNewerIncompatible(AppEntry app, AppVersion selected) {
        if (selected == null) {
            return false;
        }
        for (AppVersion v : app.getVersions()) {
            if (v.getVersionCode() > selected.getVersionCode()
                    && engine.check(profile, v).getVerdict() == Verdict.INCOMPATIBLE) {
                return true;
            }
        }
        return false;
    }

    private void populateReasons(LinearLayout container, CompatibilityResult result,
                                 boolean includeOlderNote) {
        container.removeAllViews();
        if (result != null) {
            for (Reason reason : result.getReasons()) {
                addReasonRow(container, reasonText(reason.getCode()),
                        reason.isBlocking() ? R.drawable.bg_dot_bad : R.drawable.bg_dot_warn);
            }
        }
        if (includeOlderNote) {
            addReasonRow(container, getString(R.string.catalog_older_only),
                    R.drawable.bg_dot_accent);
        }
        container.setVisibility(container.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void addReasonRow(LinearLayout container, String text, int dotRes) {
        View row = getLayoutInflater().inflate(R.layout.item_reason_row, container, false);
        Ui.applySystemFont(row);
        ((TextView) row.findViewById(R.id.reasonText)).setText(text);
        row.findViewById(R.id.reasonDot).setBackgroundResource(dotRes);
        container.addView(row);
    }

    private static final class AppAction {
        final int labelRes;
        final boolean enabled;

        AppAction(int labelRes, boolean enabled) {
            this.labelRes = labelRes;
            this.enabled = enabled;
        }
    }

    private AppAction actionFor(AppEntry app, AppVersion version) {
        if (getPackageName().equals(app.getPackageName())) {
            return new AppAction(R.string.button_installed, false);
        }
        if (ExternalSource.isDownloadable(app, version)) {
            return new AppAction(R.string.source_download_button, true);
        }
        if (version == null) {
            return new AppAction(R.string.button_unavailable, false);
        }
        Integer installedCode = installed.get(app.getPackageName());
        if (installedCode == null) {
            return new AppAction(R.string.button_install, true);
        }
        if (version.getVersionCode() > installedCode.intValue()) {
            return new AppAction(R.string.button_update, true);
        }
        return new AppAction(R.string.button_installed, false);
    }

    private String reasonText(ReasonCode code) {
        switch (code) {
            case MIN_SDK_TOO_HIGH:
                return getString(R.string.reason_min_sdk);
            case MAX_SDK_TOO_LOW:
                return getString(R.string.reason_max_sdk);
            case NO_MATCHING_ABI:
                return getString(R.string.reason_abi);
            case LOW_RAM:
                return getString(R.string.reason_ram);
            case GLES_TOO_LOW:
                return getString(R.string.reason_gles);
            case LOW_STORAGE:
                return getString(R.string.reason_storage);
            case DENSITY_MISMATCH:
                return getString(R.string.reason_density);
            case CROWD_PROBLEMS:
                return getString(R.string.reason_crowd);
            default:
                return code.name();
        }
    }

    private String categoryLabel(String category) {
        if ("tools".equals(category)) {
            return getString(R.string.category_tools);
        }
        if ("games".equals(category)) {
            return getString(R.string.category_games);
        }
        if ("internet".equals(category)) {
            return getString(R.string.category_internet);
        }
        if ("media".equals(category)) {
            return getString(R.string.category_media);
        }
        if ("system".equals(category)) {
            return getString(R.string.category_system);
        }
        return getString(R.string.category_other);
    }

    private String formatSize(long bytes) {
        long oneMb = 1024L * 1024L;
        if (bytes >= oneMb) {
            DecimalFormat format = new DecimalFormat("0.#",
                    new DecimalFormatSymbols(Locale.getDefault()));
            return getString(R.string.size_mb, format.format(bytes / (double) oneMb));
        }
        long kb = (bytes + 1023L) / 1024L;
        return getString(R.string.size_kb, String.valueOf(kb));
    }

    // ---- Updates ----------------------------------------------------------------

    private void setupUpdatesView() {
        LinearLayout updatesList = (LinearLayout) findViewById(R.id.updatesList);
        updatesList.removeAllViews();
        LinearLayout skippedList = (LinearLayout) findViewById(R.id.updatesSkipped);
        skippedList.removeAllViews();
        TextView skippedTitle = (TextView) findViewById(R.id.updatesSkippedTitle);
        TextView empty = (TextView) findViewById(R.id.updatesEmpty);
        TextView updateAll = (TextView) findViewById(R.id.updateAllButton);
        TextView updatesBadge = (TextView) findViewById(R.id.updatesBadge);

        UpdatePlan plan = resolver.planUpdates(profile, catalog, installed);

        if (plan.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            updateAll.setVisibility(View.GONE);
            updatesBadge.setVisibility(View.GONE);
        } else {
            empty.setVisibility(View.GONE);
            updateAll.setVisibility(View.VISIBLE);
            updateAll.setText(getString(R.string.button_update_all, Integer.valueOf(plan.size())));
            updatesBadge.setText(String.valueOf(plan.size()));
            updatesBadge.setVisibility(View.VISIBLE);
        }

        for (UpdateItem item : plan.getUpdates()) {
            final AppEntry app = catalog.findApp(item.getPackageName());
            if (app == null) {
                continue;
            }
            updatesList.addView(buildUpdateCard(app, item));
        }

        int skippedCount = 0;
        for (Map.Entry<String, Integer> entry : installed.entrySet()) {
            final AppEntry app = catalog.findApp(entry.getKey());
            if (app == null) {
                continue;
            }
            AppVersion newest = newestVersion(app);
            if (newest == null) {
                continue;
            }
            CompatibilityResult newestResult = engine.check(profile, newest);
            if (newestResult.getVerdict() != Verdict.INCOMPATIBLE
                    || newest.getVersionCode() <= entry.getValue().intValue()) {
                continue;
            }
            skippedList.addView(buildSkippedRow(app, newest, newestResult));
            skippedCount++;
        }
        skippedTitle.setVisibility(skippedCount > 0 ? View.VISIBLE : View.GONE);
    }

    private AppVersion newestVersion(AppEntry app) {
        AppVersion newest = null;
        for (AppVersion v : app.getVersions()) {
            if (newest == null || v.getVersionCode() > newest.getVersionCode()) {
                newest = v;
            }
        }
        return newest;
    }

    private View buildUpdateCard(final AppEntry app, UpdateItem item) {
        View card = getLayoutInflater().inflate(R.layout.item_update_card, (LinearLayout) findViewById(R.id.updatesList), false);
        Ui.applySystemFont(card);
        AppVersion target = item.getTarget();

        TextView icon = (TextView) card.findViewById(R.id.updateIcon);
        Ui.styleAppIcon(this, icon, app.getName(), app.getPackageName());

        ((TextView) card.findViewById(R.id.updateName)).setText(app.getName());
        Ui.applyVerdictBadge(this, (TextView) card.findViewById(R.id.updateBadge),
                item.getResult().getVerdict());
        ((TextView) card.findViewById(R.id.updateVersionLine)).setText(getString(
                R.string.updates_version_line, Integer.valueOf(item.getInstalledVersionCode()),
                Integer.valueOf(target.getVersionCode()), target.getVersionName()));
        ((TextView) card.findViewById(R.id.updateMetaLine)).setText(getString(
                R.string.update_meta_line, formatSize(target.getSize()),
                String.valueOf(target.getMinSdk())));

        card.findViewById(R.id.updateButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (ExternalSource.isDownloadable(app, target)) {
                    ExternalSource.download(MainActivity.this, app, target);
                }
            }
        });
        if (ExternalSource.isDownloadable(app, target)) {
            ((TextView) card.findViewById(R.id.updateButton))
                    .setText(R.string.source_download_button);
        }
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showAppDetails(app);
            }
        });
        return card;
    }

    private View buildSkippedRow(final AppEntry app, AppVersion newest,
                                 CompatibilityResult newestResult) {
        View row = getLayoutInflater().inflate(R.layout.item_skipped_row,
                (LinearLayout) findViewById(R.id.updatesSkipped), false);
        Ui.applySystemFont(row);
        ((TextView) row.findViewById(R.id.skippedName)).setText(
                app.getName() + " v" + newest.getVersionName());

        StringBuilder sb = new StringBuilder();
        for (Reason reason : newestResult.getReasons()) {
            if (!reason.isBlocking()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(reasonText(reason.getCode()));
        }
        ((TextView) row.findViewById(R.id.skippedReason)).setText(sb.toString());
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showAppDetails(app);
            }
        });
        return row;
    }

    // ---- App details dialog -----------------------------------------------------

    private void showAppDetails(final AppEntry app) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_app_details);
        Ui.applySystemFont(dialog.getWindow().getDecorView());

        Selection selection = resolver.resolve(profile, app);
        final AppVersion version = selection.getVersion();
        CompatibilityResult result = selection.getResult();

        TextView icon = (TextView) dialog.findViewById(R.id.detailIcon);
        Ui.styleAppIcon(this, icon, app.getName(), app.getPackageName());
        ((TextView) dialog.findViewById(R.id.detailName)).setText(app.getName());
        String detailSourceName = ExternalSource.sourceNameFor(app, version);
        if (detailSourceName != null) {
            ((TextView) dialog.findViewById(R.id.detailMeta)).setText(getString(
                    R.string.source_label, detailSourceName));
        } else {
            ((TextView) dialog.findViewById(R.id.detailMeta)).setText(getString(
                    R.string.details_meta, app.getPackageName(), categoryLabel(app.getCategory())));
        }
        ((TextView) dialog.findViewById(R.id.detailSummary)).setText(app.getSummary());

        Ui.applyVerdictBadge(this, (TextView) dialog.findViewById(R.id.detailBadge),
                result.getVerdict());
        ((TextView) dialog.findViewById(R.id.detailCompatTitle)).setText(
                Ui.compatTitleRes(result.getVerdict()));

        TextView versionLine = (TextView) dialog.findViewById(R.id.detailVersionLine);
        if (version != null) {
            versionLine.setText(getString(R.string.details_version, version.getVersionName(),
                    Integer.valueOf(version.getVersionCode()), formatSize(version.getSize()),
                    String.valueOf(version.getMinSdk())));
        } else {
            versionLine.setText(R.string.details_no_version);
        }
        ((TextView) dialog.findViewById(R.id.detailVersionsCount)).setText(getString(
                R.string.details_versions_count, Integer.valueOf(app.getVersions().size())));

        LinearLayout reasons = (LinearLayout) dialog.findViewById(R.id.detailReasons);
        populateReasons(reasons, result, hasNewerIncompatible(app, version));

        final AppAction action = actionFor(app, version);
        TextView actionButton = (TextView) dialog.findViewById(R.id.detailActionButton);
        actionButton.setText(action.labelRes);
        actionButton.setEnabled(action.enabled);
        actionButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (ExternalSource.isDownloadable(app, version)) {
                    ExternalSource.download(MainActivity.this, app, version);
                }
            }
        });
        dialog.findViewById(R.id.detailCloseButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int width = screenW - Ui.dp(this, 24);
        int height = Math.min(Ui.dp(this, 560), screenH - Ui.dp(this, 56));
        if (width < Ui.dp(this, 200)) {
            width = screenW;
        }
        if (height < Ui.dp(this, 200)) {
            height = screenH;
        }
        showSizedDialog(dialog, width, height);
    }

    // ---- Device -----------------------------------------------------------------

    private void setupDeviceView() {
        LinearLayout rows = (LinearLayout) findViewById(R.id.deviceRows);
        addDeviceRow(rows, R.string.device_manufacturer, orUnknown(profile.getManufacturer()));
        addDeviceRow(rows, R.string.device_model, orUnknown(profile.getModel()));
        addDeviceRow(rows, R.string.device_android, orUnknown(profile.getAndroidRelease()));
        addDeviceRow(rows, R.string.device_api, String.valueOf(profile.getSdkInt()));
        addDeviceRow(rows, R.string.device_abi, abiText());
        addDeviceRow(rows, R.string.device_screen, profile.getDensityDpi() > 0
                ? getString(R.string.dpi_value, Integer.valueOf(profile.getDensityDpi()))
                : getString(R.string.unknown));
        addDeviceRow(rows, R.string.device_ram, profile.getRamMb() > 0
                ? getString(R.string.mb_value, Integer.valueOf(profile.getRamMb()))
                : getString(R.string.unknown));
        addDeviceRow(rows, R.string.device_storage, profile.getFreeStorageMb() >= 0
                ? getString(R.string.mb_value, Integer.valueOf(profile.getFreeStorageMb()))
                : getString(R.string.unknown));

        LinearLayout aboutRows = (LinearLayout) findViewById(R.id.aboutRows);
        addDeviceRow(aboutRows, R.string.about_version, getString(R.string.about_version_value));
        addDeviceRow(aboutRows, R.string.about_sources, getString(R.string.about_sources_value));
        addDeviceRow(aboutRows, R.string.about_author, getString(R.string.about_author_value),
                new View.OnClickListener() {
                    public void onClick(View v) {
                        startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse(GITHUB_PROFILE_URL)));
                    }
                });
    }

    private void addDeviceRow(LinearLayout parent, int labelRes, String value) {
        addDeviceRow(parent, labelRes, value, null);
    }

    private void addDeviceRow(LinearLayout parent, int labelRes, String value,
                              final View.OnClickListener clickListener) {
        View row = getLayoutInflater().inflate(R.layout.item_device_row, parent, false);
        Ui.applySystemFont(row);
        ((TextView) row.findViewById(R.id.deviceRowLabel)).setText(labelRes);
        TextView valueText = (TextView) row.findViewById(R.id.deviceRowValue);
        valueText.setText(value);
        if (clickListener != null) {
            valueText.setOnClickListener(clickListener);
        }
        parent.addView(row);
    }

    private String orUnknown(String value) {
        if (value == null || value.trim().length() == 0) {
            return getString(R.string.unknown);
        }
        return value.trim();
    }

    private String abiText() {
        List<String> abis = profile.getAbis();
        if (abis == null || abis.isEmpty()) {
            return getString(R.string.unknown);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < abis.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(abis.get(i));
        }
        return sb.toString();
    }

    private void registerDownloadReceiver() {
        downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null || !DownloadManager.ACTION_DOWNLOAD_COMPLETE
                        .equals(intent.getAction())) {
                    return;
                }
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                if (id < 0) {
                    return;
                }

                DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                DownloadManager.Query query = new DownloadManager.Query().setFilterById(id);
                Cursor cursor = dm.query(query);
                if (cursor != null) {
                    try {
                        if (cursor.moveToFirst()) {
                            int statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                            int status = cursor.getInt(statusIndex);
                            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                                Uri uri = dm.getUriForDownloadedFile(id);
                                if (uri != null) {
                                    Intent install = new Intent(Intent.ACTION_VIEW);
                                    install.setDataAndType(uri,
                                            "application/vnd.android.package-archive");
                                    install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    try {
                                        startActivity(install);
                                    } catch (Exception ignored) {
                                        Ui.toast(MainActivity.this, R.string.source_open_failed);
                                    }
                                }
                            }
                        }
                    } finally {
                        cursor.close();
                    }
                }
            }
        };
        registerReceiver(downloadReceiver,
                new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
    }

    @Override
    protected void onDestroy() {
        if (downloadReceiver != null) {
            try {
                unregisterReceiver(downloadReceiver);
            } catch (Exception ignored) {
            }
            downloadReceiver = null;
        }
        super.onDestroy();
    }

    // ---- Dialogs ----------------------------------------------------------------

    private void showSizedDialog(Dialog dialog, int width, int height) {
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(0x00000000));
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.72f);
        dialog.show();
        window.setLayout(width, height);
    }
}
