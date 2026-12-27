package com.skwayzi.skwmarket;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.compat.CompatibilityEngine;
import com.skwayzi.skwmarket.core.compat.CompatibilityResult;
import com.skwayzi.skwmarket.core.compat.Reason;
import com.skwayzi.skwmarket.core.compat.ReasonCode;
import com.skwayzi.skwmarket.core.compat.Verdict;
import com.skwayzi.skwmarket.core.device.DeviceInfo;
import com.skwayzi.skwmarket.core.device.DeviceProfile;
import com.skwayzi.skwmarket.core.protocol.DeviceSnapshot;
import com.skwayzi.skwmarket.core.protocol.Review;
import com.skwayzi.skwmarket.core.protocol.StaffRole;
import com.skwayzi.skwmarket.core.protocol.UserPublic;
import com.skwayzi.skwmarket.core.protocol.WorksResult;
import com.skwayzi.skwmarket.core.resolve.Selection;
import com.skwayzi.skwmarket.core.resolve.UpdateItem;
import com.skwayzi.skwmarket.core.resolve.UpdatePlan;
import com.skwayzi.skwmarket.core.resolve.VersionResolver;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Single-screen UI sketch of the SkwMarket Legacy client.
 *
 * <p>Catalog entries, chats and reviews are demo data, while compatibility verdicts,
 * version selection and the update plan are computed by the shared core for the real
 * device profile. The first-run welcome panel is preserved from the original skeleton.</p>
 */
public class MainActivity extends Activity {

    private static final String PREFS_NAME = "skwmarket_prefs";
    private static final String KEY_WELCOME_SHOWN = "welcome_shown";

    private static final String CATEGORY_ALL = "all";

    private static final int TAB_CATALOG = 0;
    private static final int TAB_UPDATES = 1;
    private static final int TAB_CHATS = 2;
    private static final int TAB_PROFILE = 3;
    private static final int TAB_COUNT = 4;

    private static final int[] TAB_ICONS = {
            R.drawable.ic_tab_catalog, R.drawable.ic_tab_updates,
            R.drawable.ic_tab_chats, R.drawable.ic_tab_profile
    };
    private static final int[] TAB_ICONS_SELECTED = {
            R.drawable.ic_tab_catalog_on, R.drawable.ic_tab_updates_on,
            R.drawable.ic_tab_chats_on, R.drawable.ic_tab_profile_on
    };
    private static final int[] CATEGORY_CHIP_IDS = {
            R.id.chipAll, R.id.chipTools, R.id.chipGames,
            R.id.chipInternet, R.id.chipMedia, R.id.chipSystem
    };
    private static final String[] CATEGORY_VALUES = {
            CATEGORY_ALL, "tools", "games", "internet", "media", "system"
    };

    private DeviceProfile profile;
    private DeviceInfo deviceInfo;
    private CatalogIndex catalog;
    private CompatibilityEngine engine;
    private VersionResolver resolver;
    private Map<String, Integer> installed;

    private DemoData.DemoChat supportChat;
    private List<DemoData.DemoChat> otherChats;

    private int currentTab = TAB_CATALOG;
    private String selectedCategory = CATEGORY_ALL;
    private String searchQuery = "";

    private final View[] tabViews = new View[TAB_COUNT];
    private final ImageView[] tabIcons = new ImageView[TAB_COUNT];
    private final TextView[] tabLabels = new TextView[TAB_COUNT];
    private final View[] tabIndicators = new View[TAB_COUNT];
    private final View[] tabContents = new View[TAB_COUNT];

    private TextView[] categoryChips;
    private LinearLayout catalogList;
    private TextView catalogCount;
    private View catalogEmpty;
    private TextView chatsBadge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        profile = DeviceProfileCollector.collect(this);
        deviceInfo = profile.toDeviceInfo();
        catalog = DemoData.buildCatalog(this);
        engine = new CompatibilityEngine();
        resolver = new VersionResolver(engine);
        installed = DemoData.installedVersions();
        supportChat = DemoData.supportChat(this);
        otherChats = DemoData.otherChats(this);

        setupHeader();
        setupTabs();
        setupCatalogView();
        setupUpdatesView();
        setupChatsView();
        setupProfileView();
        selectTab(TAB_CATALOG);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_WELCOME_SHOWN, false)) {
            showWelcomeDialog(prefs);
        }
    }

    // ---- Header -----------------------------------------------------------------

    private void setupHeader() {
        TextView summary = (TextView) findViewById(R.id.deviceSummary);
        summary.setText(getString(R.string.device_summary, deviceName(),
                profile.getAndroidRelease(), Integer.valueOf(profile.getSdkInt())));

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

    private String deviceName() {
        String manufacturer = profile.getManufacturer().trim();
        String model = profile.getModel().trim();
        if (manufacturer.length() > 0 && model.length() > 0) {
            return manufacturer + " " + model;
        }
        if (model.length() > 0) {
            return model;
        }
        if (manufacturer.length() > 0) {
            return manufacturer;
        }
        return getString(R.string.unknown);
    }

    // ---- Tabs -------------------------------------------------------------------

    private void setupTabs() {
        tabViews[0] = findViewById(R.id.tabCatalog);
        tabViews[1] = findViewById(R.id.tabUpdates);
        tabViews[2] = findViewById(R.id.tabChats);
        tabViews[3] = findViewById(R.id.tabProfile);

        tabIcons[0] = (ImageView) findViewById(R.id.iconCatalog);
        tabIcons[1] = (ImageView) findViewById(R.id.iconUpdates);
        tabIcons[2] = (ImageView) findViewById(R.id.iconChats);
        tabIcons[3] = (ImageView) findViewById(R.id.iconProfile);

        tabLabels[0] = (TextView) findViewById(R.id.labelCatalog);
        tabLabels[1] = (TextView) findViewById(R.id.labelUpdates);
        tabLabels[2] = (TextView) findViewById(R.id.labelChats);
        tabLabels[3] = (TextView) findViewById(R.id.labelProfile);

        tabIndicators[0] = findViewById(R.id.indicatorCatalog);
        tabIndicators[1] = findViewById(R.id.indicatorUpdates);
        tabIndicators[2] = findViewById(R.id.indicatorChats);
        tabIndicators[3] = findViewById(R.id.indicatorProfile);

        tabContents[0] = findViewById(R.id.viewCatalog);
        tabContents[1] = findViewById(R.id.viewUpdates);
        tabContents[2] = findViewById(R.id.viewChats);
        tabContents[3] = findViewById(R.id.viewProfile);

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
        int activeColor = getResources().getColor(R.color.accent_light);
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
        catalogEmpty = findViewById(R.id.catalogEmpty);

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
        for (AppEntry app : catalog.getApps()) {
            if (!matchesCategory(app, selectedCategory) || !matchesQuery(app, searchQuery)) {
                continue;
            }
            catalogList.addView(buildAppCard(app));
            count++;
        }
        catalogCount.setText(getString(R.string.catalog_count, Integer.valueOf(count)));
        catalogEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private View buildAppCard(final AppEntry app) {
        View card = getLayoutInflater().inflate(R.layout.item_app_card, catalogList, false);
        Selection selection = resolver.resolve(profile, app);
        AppVersion version = selection.getVersion();
        CompatibilityResult result = selection.getResult();

        TextView icon = (TextView) card.findViewById(R.id.appIcon);
        Ui.styleAppIcon(this, icon, app.getName(), app.getPackageName());

        ((TextView) card.findViewById(R.id.appName)).setText(app.getName());
        ((TextView) card.findViewById(R.id.appMeta)).setText(getString(
                R.string.details_meta, app.getPackageName(), categoryLabel(app.getCategory())));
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
                Ui.toast(MainActivity.this, R.string.demo_toast);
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
        LinearLayout skippedList = (LinearLayout) findViewById(R.id.updatesSkipped);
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
            updateAll.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Ui.toast(MainActivity.this, R.string.demo_toast);
                }
            });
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
                Ui.toast(MainActivity.this, R.string.demo_toast);
            }
        });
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

        Selection selection = resolver.resolve(profile, app);
        final AppVersion version = selection.getVersion();
        CompatibilityResult result = selection.getResult();

        TextView icon = (TextView) dialog.findViewById(R.id.detailIcon);
        Ui.styleAppIcon(this, icon, app.getName(), app.getPackageName());
        ((TextView) dialog.findViewById(R.id.detailName)).setText(app.getName());
        ((TextView) dialog.findViewById(R.id.detailMeta)).setText(getString(
                R.string.details_meta, app.getPackageName(), categoryLabel(app.getCategory())));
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

        List<Review> reviews = DemoData.reviewsFor(this, app.getPackageName(),
                version != null ? version.getVersionCode() : 0);
        ((TextView) dialog.findViewById(R.id.detailReviewsCount)).setText(getString(
                R.string.details_reviews_count, Integer.valueOf(reviews.size())));
        dialog.findViewById(R.id.detailGuestNote).setVisibility(View.VISIBLE);

        LinearLayout reviewsList = (LinearLayout) dialog.findViewById(R.id.detailReviewsList);
        for (Review review : reviews) {
            reviewsList.addView(buildReview(review, reviewsList));
        }

        final AppAction action = actionFor(app, version);
        TextView actionButton = (TextView) dialog.findViewById(R.id.detailActionButton);
        actionButton.setText(action.labelRes);
        actionButton.setEnabled(action.enabled);
        actionButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Ui.toast(MainActivity.this, R.string.demo_toast);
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

    private View buildReview(Review review, LinearLayout parent) {
        View row = getLayoutInflater().inflate(R.layout.item_review, parent, false);
        UserPublic author = review.getAuthor();
        if (author != null) {
            ((TextView) row.findViewById(R.id.reviewAuthor)).setText(getString(
                    R.string.review_author_meta, author.getNick(), roleLabel(author)));
        } else {
            ((TextView) row.findViewById(R.id.reviewAuthor)).setText(getString(R.string.profile_guest));
        }

        TextView works = (TextView) row.findViewById(R.id.reviewWorks);
        WorksResult worksResult = review.getWorks();
        if (worksResult != null) {
            works.setText(worksLabel(worksResult));
            works.setTextColor(getResources().getColor(worksColor(worksResult)));
            works.setVisibility(View.VISIBLE);
        } else {
            works.setVisibility(View.GONE);
        }

        TextView rating = (TextView) row.findViewById(R.id.reviewRating);
        if (review.getRating() > 0) {
            rating.setText(getString(R.string.review_rating, Integer.valueOf(review.getRating())));
            rating.setVisibility(View.VISIBLE);
        } else {
            rating.setVisibility(View.GONE);
        }

        ((TextView) row.findViewById(R.id.reviewText)).setText(review.getText());

        DeviceSnapshot device = review.getDevice();
        ((TextView) row.findViewById(R.id.reviewDevice)).setText(getString(R.string.review_device,
                device.getManufacturer() + " " + device.getModel(),
                device.getAndroidRelease(), device.getAbi()));
        return row;
    }

    private String roleLabel(UserPublic user) {
        if (user.getStaffRole() == StaffRole.ADMIN) {
            return getString(R.string.role_admin);
        }
        if (user.getStaffRole() == StaffRole.CREATOR) {
            return getString(R.string.role_creator);
        }
        if (user.isSponsor()) {
            return getString(R.string.role_sponsor);
        }
        switch (user.getRank()) {
            case MEMBER:
                return getString(R.string.role_member);
            case PERMANENT:
                return getString(R.string.role_permanent);
            default:
                return getString(R.string.role_newbie);
        }
    }

    private int worksLabel(WorksResult works) {
        switch (works) {
            case STARTED:
                return R.string.review_works_started;
            case PARTIAL:
                return R.string.review_works_partial;
            case CRASHES:
                return R.string.review_works_crashes;
            default:
                return R.string.review_works_not_installed;
        }
    }

    private int worksColor(WorksResult works) {
        switch (works) {
            case STARTED:
                return R.color.success;
            case PARTIAL:
                return R.color.warning;
            case CRASHES:
                return R.color.error;
            default:
                return R.color.text_secondary;
        }
    }

    // ---- Chats ------------------------------------------------------------------

    private void setupChatsView() {
        chatsBadge = (TextView) findViewById(R.id.chatsBadge);
        final TextView supportUnread = (TextView) findViewById(R.id.supportUnread);
        supportUnread.setText(String.valueOf(supportChat.unread));
        supportUnread.setVisibility(supportChat.unread > 0 ? View.VISIBLE : View.GONE);

        View supportCard = findViewById(R.id.supportCard);
        supportCard.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                supportChat.unread = 0;
                supportUnread.setVisibility(View.GONE);
                updateChatsTabBadge();
                openChat(supportChat);
            }
        });

        findViewById(R.id.chatsLoginButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Ui.toast(MainActivity.this, R.string.login_demo_toast);
            }
        });

        LinearLayout chatsList = (LinearLayout) findViewById(R.id.chatsList);
        for (DemoData.DemoChat chat : otherChats) {
            chatsList.addView(buildChatRow(chat, chatsList));
        }
        updateChatsTabBadge();
    }

    private View buildChatRow(final DemoData.DemoChat chat, LinearLayout parent) {
        View row = getLayoutInflater().inflate(R.layout.item_chat, parent, false);
        TextView avatar = (TextView) row.findViewById(R.id.chatAvatarLetter);
        avatar.setBackgroundResource(chat.avatarRes);
        avatar.setText(chat.letter);
        ((TextView) row.findViewById(R.id.chatTitle)).setText(chat.title);
        ((TextView) row.findViewById(R.id.chatTime)).setText(chat.time);
        ((TextView) row.findViewById(R.id.chatSubtitle)).setText(chat.listPreview);

        final TextView unread = (TextView) row.findViewById(R.id.chatUnread);
        unread.setText(String.valueOf(chat.unread));
        unread.setVisibility(chat.unread > 0 ? View.VISIBLE : View.GONE);

        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chat.unread = 0;
                unread.setVisibility(View.GONE);
                updateChatsTabBadge();
                openChat(chat);
            }
        });
        return row;
    }

    private void updateChatsTabBadge() {
        if (chatsBadge == null) {
            return;
        }
        int unread = supportChat.unread;
        for (DemoData.DemoChat chat : otherChats) {
            unread += chat.unread;
        }
        if (unread > 0) {
            chatsBadge.setText(String.valueOf(unread));
            chatsBadge.setVisibility(View.VISIBLE);
        } else {
            chatsBadge.setVisibility(View.GONE);
        }
    }

    private void openChat(final DemoData.DemoChat chat) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_chat);

        TextView avatar = (TextView) dialog.findViewById(R.id.chatDialogAvatar);
        avatar.setBackgroundResource(chat.avatarRes);
        avatar.setText(chat.letter);
        ((TextView) dialog.findViewById(R.id.chatDialogTitle)).setText(chat.title);
        ((TextView) dialog.findViewById(R.id.chatDialogSubtitle)).setText(chat.subtitle);

        final ScrollView scroll = (ScrollView) dialog.findViewById(R.id.chatScroll);
        final LinearLayout messages = (LinearLayout) dialog.findViewById(R.id.chatMessages);
        for (DemoData.DemoMessage message : chat.messages) {
            addMessage(messages, message);
        }

        final EditText input = (EditText) dialog.findViewById(R.id.chatInput);
        dialog.findViewById(R.id.chatCloseButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        dialog.findViewById(R.id.chatSendButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // The sketch is always in guest mode: guests can read but not send.
                Ui.toast(MainActivity.this, R.string.guest_send_toast);
            }
        });

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int width = screenW - Ui.dp(this, 16);
        int height = (int) (screenH * 0.82f);
        if (width < Ui.dp(this, 200)) {
            width = screenW;
        }
        Window window = dialog.getWindow();
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        showSizedDialog(dialog, width, height);
        scroll.post(new Runnable() {
            public void run() {
                scroll.fullScroll(View.FOCUS_DOWN);
            }
        });
        input.clearFocus();
    }

    private void addMessage(LinearLayout container, DemoData.DemoMessage message) {
        if (message.kind == DemoData.DemoMessage.KIND_SYSTEM) {
            TextView system = new TextView(this);
            system.setText(message.text);
            system.setTextSize(11f);
            system.setTextColor(getResources().getColor(R.color.text_secondary));
            system.setGravity(Gravity.CENTER);
            system.setPadding(Ui.dp(this, 8), Ui.dp(this, 4),
                    Ui.dp(this, 8), Ui.dp(this, 10));
            system.setLineSpacing(Ui.dp(this, 2), 1f);
            container.addView(system, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            return;
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (message.kind == DemoData.DemoMessage.KIND_OUT) {
            row.setGravity(Gravity.RIGHT);
            TextView bubble = new TextView(this);
            bubble.setText(message.text);
            bubble.setTextSize(13f);
            bubble.setTextColor(getResources().getColor(R.color.white));
            bubble.setBackgroundResource(R.drawable.bg_bubble_out);
            bubble.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            bubble.setLineSpacing(Ui.dp(this, 2), 1f);
            bubble.setMaxWidth(Ui.dp(this, 250));
            row.addView(bubble, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            row.setGravity(Gravity.LEFT);
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);

            if (message.author != null && message.author.length() > 0) {
                TextView author = new TextView(this);
                author.setText(message.author);
                author.setTextSize(11f);
                author.setTextColor(getResources().getColor(R.color.accent_light));
                author.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 2));
                column.addView(author, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }

            TextView bubble = new TextView(this);
            bubble.setText(message.text);
            bubble.setTextSize(13f);
            bubble.setTextColor(getResources().getColor(R.color.text_primary));
            bubble.setBackgroundResource(R.drawable.bg_bubble_in);
            bubble.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            bubble.setLineSpacing(Ui.dp(this, 2), 1f);
            bubble.setMaxWidth(Ui.dp(this, 250));
            column.addView(bubble, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            row.addView(column, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 8);
        container.addView(row, params);
    }

    // ---- Profile ----------------------------------------------------------------

    private void setupProfileView() {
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

        View.OnClickListener loginClick = new View.OnClickListener() {
            public void onClick(View v) {
                Ui.toast(MainActivity.this, R.string.login_demo_toast);
            }
        };
        findViewById(R.id.loginButton).setOnClickListener(loginClick);
        findViewById(R.id.registerButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Ui.toast(MainActivity.this, R.string.register_demo_toast);
            }
        });
        findViewById(R.id.roleChipNewbie).setSelected(true);
    }

    private void addDeviceRow(LinearLayout parent, int labelRes, String value) {
        View row = getLayoutInflater().inflate(R.layout.item_device_row, parent, false);
        ((TextView) row.findViewById(R.id.deviceRowLabel)).setText(labelRes);
        ((TextView) row.findViewById(R.id.deviceRowValue)).setText(value);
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

    // ---- Dialogs ----------------------------------------------------------------

    private void showSizedDialog(Dialog dialog, int width, int height) {
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(0x00000000));
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.72f);
        dialog.show();
        window.setLayout(width, height);
    }

    private void showWelcomeDialog(final SharedPreferences prefs) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_welcome);
        dialog.setCancelable(false);

        TextView deviceText = (TextView) dialog.findViewById(R.id.welcomeDeviceText);
        deviceText.setText(deviceInfo.toDisplayString());

        dialog.findViewById(R.id.welcomeGuestButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean(KEY_WELCOME_SHOWN, true).commit();
                dialog.dismiss();
            }
        });
        dialog.findViewById(R.id.welcomeLoginButton).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean(KEY_WELCOME_SHOWN, true).commit();
                dialog.dismiss();
                Ui.toast(MainActivity.this, R.string.login_demo_toast);
            }
        });

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int width = screenW - Ui.dp(this, 32);
        if (width < Ui.dp(this, 200)) {
            width = screenW;
        }
        showSizedDialog(dialog, width, WindowManager.LayoutParams.WRAP_CONTENT);
    }
}
