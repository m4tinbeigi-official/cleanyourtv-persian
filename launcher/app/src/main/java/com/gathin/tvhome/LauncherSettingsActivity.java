package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Remote-friendly settings owned by the launcher; system settings stay one row away. */
public final class LauncherSettingsActivity extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    private SharedPreferences choices;
    private final TextView[] columnChoices = new TextView[4];
    private final TextView[] rowChoices = new TextView[4];
    private static final int[] DOCK_OPACITIES = {100, 70, 50, 30};
    private final TextView[] dockChoices = new TextView[DOCK_OPACITIES.length];
    private static final String[] CLOCK_FORMATS = {"system", "12", "24"};
    private final TextView[] clockChoices = new TextView[CLOCK_FORMATS.length];
    private static final String[] LANG_CODES = {"", "fa", "en"};
    private final TextView[] langChoices = new TextView[LANG_CODES.length];
    private TextView shamsiDateChoice;
    private TextView vpnAppChoice;
    private TextView hiddenAppsChoice;
    private TextView showStatsChoice;
    private TextView alwaysShowNamesChoice;
    private TextView autoNightDimChoice;
    private TextView parentalPinChoice;
    private TextView wallpaperChoice;
    private TextView animationsChoice;
    private TextView advancedChoice;
    private TextView followThemeChoice;
    private TextView openOnStartChoice;
    private int columns;
    private int rowsBelowDock;
    private int dockOpacity;
    private String clockFormat;
    private String language;
    private String vpnApp;
    private boolean shamsiDate;
    private boolean showStats;
    private boolean alwaysShowNames;
    private boolean autoNightDim;
    private boolean animations;
    private boolean advancedEffects;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_launcher_settings);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = Config.load(this);
        View reorderChoice = findViewById(R.id.reorderChoice);
        reorderChoice.setVisibility(config.launcherSettingsButton ? View.VISIBLE : View.GONE);
        reorderChoice.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        columns = config.columns;
        rowsBelowDock = config.rowsBelowDock;
        dockOpacity = config.dockOpacity;
        clockFormat = config.clockFormat;
        language = config.locale;
        vpnApp = config.vpnApp;
        shamsiDate = config.shamsiDate;
        showStats = config.showStats;
        alwaysShowNames = config.alwaysShowNames;
        autoNightDim = choices.getBoolean(Config.AUTO_NIGHT_DIM_KEY, false);
        animations = config.animations;
        advancedEffects = config.animations && config.advancedEffects;

        int[] ids = {R.id.columns4, R.id.columns5, R.id.columns6, R.id.columns7};
        for (int i = 0; i < ids.length; i++) {
            final int value = i + 4;
            columnChoices[i] = findViewById(ids[i]);
            columnChoices[i].setOnClickListener(v -> {
                if (columns == value) return;
                columns = value;
                choices.edit().putInt("columns", value).apply();
                changed();
                refresh();
            });
        }
        int[] rowIds = {R.id.rows0, R.id.rows1, R.id.rows2, R.id.rows3};
        for (int i = 0; i < rowIds.length; i++) {
            final int value = i;
            rowChoices[i] = findViewById(rowIds[i]);
            rowChoices[i].setOnClickListener(v -> {
                if (rowsBelowDock == value) return;
                rowsBelowDock = value;
                choices.edit().putInt(Config.ROWS_BELOW_DOCK_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] dockIds = {R.id.dock100, R.id.dock70, R.id.dock50, R.id.dock30};
        for (int i = 0; i < dockIds.length; i++) {
            final int value = DOCK_OPACITIES[i];
            dockChoices[i] = findViewById(dockIds[i]);
            dockChoices[i].setOnClickListener(v -> {
                if (dockOpacity == value) return;
                dockOpacity = value;
                choices.edit().putInt(Config.DOCK_OPACITY_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] clockIds = {R.id.clockSystem, R.id.clock12, R.id.clock24};
        for (int i = 0; i < clockIds.length; i++) {
            final String value = CLOCK_FORMATS[i];
            clockChoices[i] = findViewById(clockIds[i]);
            clockChoices[i].setOnClickListener(v -> {
                if (value.equals(clockFormat)) return;
                clockFormat = value;
                choices.edit().putString(Config.CLOCK_FORMAT_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] langIds = {R.id.langSystem, R.id.langFa, R.id.langEn};
        for (int i = 0; i < langIds.length; i++) {
            final String value = LANG_CODES[i];
            langChoices[i] = findViewById(langIds[i]);
            langChoices[i].setOnClickListener(v -> {
                if (value.equals(language)) return;
                language = value;
                if (value.isEmpty()) choices.edit().remove(Config.LOCALE_KEY).apply();
                else choices.edit().putString(Config.LOCALE_KEY, value).apply();
                changed();
                recreate();
            });
        }
        // Mirror text alignment without globally opting the launcher into RTL. Numeric rows
        // still need explicit ordering in Android's no-supportsRtl compatibility mode.
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getResources().getBoolean(R.bool.rtl_app_grid)) {
            reverseRow(columnChoices);
            reverseRow(rowChoices);
            reverseRow(dockChoices);
            reverseRow(clockChoices);
            reverseRow(langChoices);
        }
        shamsiDateChoice = findViewById(R.id.shamsiDateChoice);
        shamsiDateChoice.setOnClickListener(v -> {
            shamsiDate = !shamsiDate;
            choices.edit().putBoolean(Config.SHAMSI_DATE_KEY, shamsiDate).apply();
            changed();
            refresh();
        });
        vpnAppChoice = findViewById(R.id.vpnAppChoice);
        vpnAppChoice.setOnClickListener(v -> showVpnAppPicker());
        hiddenAppsChoice = findViewById(R.id.hiddenAppsChoice);
        hiddenAppsChoice.setOnClickListener(v -> showHiddenAppsPicker());
        showStatsChoice = findViewById(R.id.showStatsChoice);
        showStatsChoice.setOnClickListener(v -> {
            showStats = !showStats;
            choices.edit().putBoolean(Config.SHOW_STATS_KEY, showStats).apply();
            changed();
            refresh();
        });
        alwaysShowNamesChoice = findViewById(R.id.alwaysShowNamesChoice);
        alwaysShowNamesChoice.setOnClickListener(v -> {
            alwaysShowNames = !alwaysShowNames;
            choices.edit().putBoolean(Config.ALWAYS_SHOW_NAMES_KEY, alwaysShowNames).apply();
            changed();
            refresh();
        });
        autoNightDimChoice = findViewById(R.id.autoNightDimChoice);
        autoNightDimChoice.setOnClickListener(v -> {
            autoNightDim = !autoNightDim;
            choices.edit().putBoolean(Config.AUTO_NIGHT_DIM_KEY, autoNightDim).apply();
            changed();
            refresh();
        });
        parentalPinChoice = findViewById(R.id.parentalPinChoice);
        parentalPinChoice.setOnClickListener(v -> ParentalPin.promptSetOrRemove(this, this::refresh));
        wallpaperChoice = findViewById(R.id.wallpaperChoice);
        wallpaperChoice.setOnClickListener(v -> showWallpaperPicker());
        findViewById(R.id.backupExportChoice).setOnClickListener(v -> exportSettings());
        findViewById(R.id.backupImportChoice).setOnClickListener(v -> importSettings());
        animationsChoice = findViewById(R.id.animationsChoice);
        animationsChoice.setOnClickListener(v -> {
            animations = !animations;
            if (!animations) advancedEffects = false;
            choices.edit().putBoolean("animations", animations)
                    .putBoolean("advanced_effects", advancedEffects).apply();
            changed();
            refresh();
        });
        advancedChoice = findViewById(R.id.advancedChoice);
        advancedChoice.setOnClickListener(v -> {
            if (advancedEffects) {
                setAdvanced(false);
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.advanced_effects)
                        .setMessage(R.string.advanced_effects_warning)
                        .setPositiveButton(R.string.enable, (dialog, which) -> setAdvanced(true))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        });
        openOnStartChoice = findViewById(R.id.openOnStartChoice);
        if (config.openOnStartChoice) {
            openOnStartChoice.setVisibility(View.VISIBLE);
            openOnStartChoice.setOnClickListener(v -> showOpenOnStartPicker());
        }
        followThemeChoice = findViewById(R.id.followThemeChoice);
        followThemeChoice.setOnClickListener(v -> {
            if (!hasOnTvChoices()) return;
            choices.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY).remove("animations")
                    .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
                    .remove(Config.DOCK_OPACITY_KEY).remove(Config.CLOCK_FORMAT_KEY)
                    .remove(Config.SHAMSI_DATE_KEY).remove(Config.LOCALE_KEY)
                    .remove(Config.VPN_APP_KEY).remove(Config.SHOW_STATS_KEY)
                    .remove(Config.ALWAYS_SHOW_NAMES_KEY).remove(Config.AUTO_NIGHT_DIM_KEY)
                    .remove(OpenOnStart.KEY).commit();
            Config current = Config.load(this);
            columns = current.columns;
            rowsBelowDock = current.rowsBelowDock;
            dockOpacity = current.dockOpacity;
            clockFormat = current.clockFormat;
            language = current.locale;
            vpnApp = current.vpnApp;
            shamsiDate = current.shamsiDate;
            showStats = current.showStats;
            alwaysShowNames = current.alwaysShowNames;
            autoNightDim = false;
            animations = current.animations;
            advancedEffects = current.animations && current.advancedEffects;
            changed();
            refresh();
        });
        findViewById(R.id.defaultHomeChoice).setOnClickListener(v ->
                open(new Intent(this, HomeSettingsActivity.class)));
        findViewById(R.id.tvSettingsChoice).setOnClickListener(v ->
                open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));
        refresh();
        if (config.launcherSettingsButton) reorderChoice.requestFocus();
        else columnChoices[Math.max(0, Math.min(columns - 4, 3))].requestFocus();
    }

    private void reverseRow(TextView[] views) {
        LinearLayout row = (LinearLayout) views[0].getParent();
        row.removeAllViews();
        for (int i = views.length - 1; i >= 0; i--) row.addView(views[i]);
    }

    private void showWallpaperPicker() {
        File dir = Config.dir(this);
        List<File> images = new java.util.ArrayList<>(WallpaperRotation.images(
                dir == null ? null : new File(dir, "wallpapers")));
        // A theme with a single wallpaper.jpg offers that picture too (Config maps the choice back to it).
        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);
        String[] labels = new String[images.size() + 1];
        for (int i = 0; i < images.size(); i++) labels[i] = images.get(i).getName();
        labels[images.size()] = getString(R.string.wallpaper_none);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        int checked = "none".equals(current) ? images.size()
                : indexOf(images, current);
        new AlertDialog.Builder(this)
                .setTitle(R.string.wallpaper_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == images.size()) {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, "none").apply();
                    } else {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY,
                                images.get(which).getName()).apply();
                    }
                    changed();
                    Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNeutralButton(R.string.wallpaper_theme_default, (dialog, which) -> {
                    choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private List<String[]> installedTvApps() {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        return apps;
    }

    /** Off, then every app with a TV entry point by name. Saved at once; it is read on the next boot. */
    private void showOpenOnStartPicker() {
        List<String[]> apps = installedTvApps();
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.open_on_start_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) choices.edit().remove(OpenOnStart.KEY).apply();
                    else {
                        OpenOnStart.skipThisBoot(this);
                        choices.edit().putString(OpenOnStart.KEY, apps.get(which - 1)[1]).apply();
                    }
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Off, then every installed TV app by name so the owner can choose their VPN app from the remote. */
    private void showVpnAppPicker() {
        List<String[]> apps = installedTvApps();
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(vpnApp)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.vpn_app_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    vpnApp = which == 0 ? "" : apps.get(which - 1)[1];
                    choices.edit().putString(Config.VPN_APP_KEY, vpnApp).apply();
                    changed();
                    refresh();
                })
                .setNeutralButton(R.string.wallpaper_theme_default, (dialog, which) -> {
                    choices.edit().remove(Config.VPN_APP_KEY).apply();
                    vpnApp = Config.load(this).vpnApp;
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Lists apps hidden by the owner on the TV so any single app or all of them can be shown again. */
    private void showHiddenAppsPicker() {
        Set<String> saved = new HashSet<>(choices.getStringSet(Config.USER_HIDDEN_APPS_KEY, Collections.emptySet()));
        if (saved.isEmpty()) return;
        List<String[]> apps = new ArrayList<>();
        for (String pkg : saved) apps.add(new String[]{appLabel(pkg), pkg});
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) labels[i] = apps.get(i)[0];
        new AlertDialog.Builder(this)
                .setTitle(R.string.hidden_apps_title)
                .setItems(labels, (dialog, which) -> {
                    saved.remove(apps.get(which)[1]);
                    choices.edit().putStringSet(Config.USER_HIDDEN_APPS_KEY, saved).apply();
                    changed();
                    refresh();
                })
                .setNeutralButton(R.string.hidden_apps_restore_all, (dialog, which) -> {
                    choices.edit().remove(Config.USER_HIDDEN_APPS_KEY).apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The app's label, or its package name if it was uninstalled. */
    private String appLabel(String pkg) {
        if (pkg == null || pkg.isEmpty()) return getString(R.string.off);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    /** The picked app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        return appLabel(choices.getString(OpenOnStart.KEY, ""));
    }

    private static int indexOf(List<File> images, String name) {
        if (name == null) return -1;
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    private void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    private void setAdvanced(boolean enabled) {
        advancedEffects = enabled;
        choices.edit().putBoolean("advanced_effects", enabled).apply();
        changed();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < columnChoices.length; i++) {
            columnChoices[i].setSelected(columns == i + 4);
        }
        for (int i = 0; i < rowChoices.length; i++) {
            rowChoices[i].setSelected(rowsBelowDock == i);
        }
        for (int i = 0; i < dockChoices.length; i++) {
            dockChoices[i].setSelected(dockOpacity == DOCK_OPACITIES[i]);
        }
        for (int i = 0; i < clockChoices.length; i++) {
            clockChoices[i].setSelected(CLOCK_FORMATS[i].equals(clockFormat));
        }
        for (int i = 0; i < langChoices.length; i++) {
            langChoices[i].setSelected(LANG_CODES[i].equals(language));
        }
        shamsiDateChoice.setText(getString(R.string.shamsi_date_state,
                getString(shamsiDate ? R.string.on : R.string.off)));
        vpnAppChoice.setText(getString(R.string.vpn_app_state, appLabel(vpnApp)));
        int hiddenCount = choices.getStringSet(Config.USER_HIDDEN_APPS_KEY, Collections.emptySet()).size();
        hiddenAppsChoice.setVisibility(hiddenCount > 0 ? View.VISIBLE : View.GONE);
        if (hiddenCount > 0) hiddenAppsChoice.setText(getString(R.string.hidden_apps_state, hiddenCount));
        showStatsChoice.setText(getString(R.string.show_stats_state,
                getString(showStats ? R.string.on : R.string.off)));
        alwaysShowNamesChoice.setText(getString(R.string.always_show_names_state,
                getString(alwaysShowNames ? R.string.on : R.string.off)));
        autoNightDimChoice.setText(getString(R.string.auto_night_dim_state,
                getString(autoNightDim ? R.string.on : R.string.off)));
        parentalPinChoice.setText(getString(R.string.pin_state,
                getString(ParentalPin.isSet(this) ? R.string.on : R.string.off)));
        animationsChoice.setText(getString(R.string.animations_state,
                getString(animations ? R.string.on : R.string.off)));
        advancedChoice.setText(getString(R.string.advanced_effects_state,
                getString(advancedEffects ? R.string.on : R.string.off)));
        advancedChoice.setEnabled(animations);
        advancedChoice.setAlpha(animations ? 1f : 0.5f);
        String wallpaperCurrent = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        wallpaperChoice.setText(getString(R.string.wallpaper_state,
                "none".equals(wallpaperCurrent) ? getString(R.string.wallpaper_none)
                        : wallpaperCurrent != null ? wallpaperCurrent
                        : getString(R.string.wallpaper_theme_default)));
        openOnStartChoice.setText(getString(R.string.open_on_start_state, openOnStartLabel()));
        followThemeChoice.setSelected(!hasOnTvChoices());
    }

    private File backupFile() {
        File dir = getExternalFilesDir(null);
        return new File(dir != null ? dir : getFilesDir(), "cleanyourtv-settings.json");
    }

    private void exportSettings() {
        try {
            JSONObject obj = new JSONObject();
            for (Map.Entry<String, ?> e : choices.getAll().entrySet()) {
                String k = e.getKey();
                if (Config.SETTINGS_REVISION_KEY.equals(k) || Config.THEME_SIGNATURE_KEY.equals(k)) continue;
                Object v = e.getValue();
                if (v instanceof Set<?>) {
                    JSONArray arr = new JSONArray();
                    for (Object item : (Set<?>) v) if (item != null) arr.put(String.valueOf(item));
                    obj.put(k, arr);
                } else {
                    obj.put(k, v);
                }
            }
            try (FileOutputStream out = new FileOutputStream(backupFile())) {
                out.write(obj.toString(2).getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, R.string.backup_exported, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void importSettings() {
        File file = backupFile();
        if (!file.isFile()) {
            Toast.makeText(this, R.string.backup_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            byte[] data = new byte[(int) file.length()];
            try (FileInputStream in = new FileInputStream(file)) {
                int read = 0;
                while (read < data.length) {
                    int n = in.read(data, read, data.length - read);
                    if (n < 0) break;
                    read += n;
                }
            }
            JSONObject obj = new JSONObject(new String(data, StandardCharsets.UTF_8));
            SharedPreferences.Editor editor = choices.edit();
            Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = obj.get(k);
                if (v instanceof Boolean) editor.putBoolean(k, (Boolean) v);
                else if (v instanceof Integer) editor.putInt(k, (Integer) v);
                else if (v instanceof Long) editor.putLong(k, (Long) v);
                else if (v instanceof String) editor.putString(k, (String) v);
                else if (v instanceof JSONArray) {
                    JSONArray arr = (JSONArray) v;
                    Set<String> set = new HashSet<>();
                    for (int i = 0; i < arr.length(); i++) set.add(arr.optString(i));
                    editor.putStringSet(k, set);
                }
            }
            editor.commit();
            changed();
            Toast.makeText(this, R.string.backup_imported, Toast.LENGTH_SHORT).show();
            recreate();
        } catch (Exception e) {
            Toast.makeText(this, R.string.backup_failed, Toast.LENGTH_LONG).show();
        }
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains("animations") || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY) || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY) || choices.contains(Config.SHAMSI_DATE_KEY)
                || choices.contains(Config.LOCALE_KEY) || choices.contains(Config.VPN_APP_KEY)
                || choices.contains(Config.SHOW_STATS_KEY) || choices.contains(Config.ALWAYS_SHOW_NAMES_KEY)
                || choices.contains(Config.AUTO_NIGHT_DIM_KEY) || choices.contains(OpenOnStart.KEY);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
