package com.gathin.tvhome;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Offline 4-digit parental PIN stored as a SHA-256 hash in launcher_settings.
 * Protects Launcher Settings and any app locked from the tile long-press menu.
 */
final class ParentalPin {

    static final String PIN_HASH_KEY = "parental_pin_hash";
    static final String LOCKED_APPS_KEY = "parental_locked_apps";
    private static final String SALT = "cleanyourtv-pin-v1:";

    private ParentalPin() {
    }

    static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    static boolean isSet(Context ctx) {
        return !prefs(ctx).getString(PIN_HASH_KEY, "").isEmpty();
    }

    static boolean isLocked(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty() || !isSet(ctx)) return false;
        Set<String> locked = prefs(ctx).getStringSet(LOCKED_APPS_KEY, Collections.emptySet());
        return locked != null && locked.contains(pkg);
    }

    static boolean toggleLocked(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        SharedPreferences p = prefs(ctx);
        Set<String> locked = new HashSet<>(p.getStringSet(LOCKED_APPS_KEY, Collections.emptySet()));
        boolean nowLocked = !locked.contains(pkg);
        if (nowLocked) locked.add(pkg);
        else locked.remove(pkg);
        p.edit().putStringSet(LOCKED_APPS_KEY, locked).apply();
        return nowLocked;
    }

    static boolean verify(Context ctx, String pin) {
        String stored = prefs(ctx).getString(PIN_HASH_KEY, "");
        return !stored.isEmpty() && stored.equals(hash(pin));
    }

    static void setPin(Context ctx, String pin) {
        prefs(ctx).edit().putString(PIN_HASH_KEY, hash(pin)).apply();
    }

    static void clearPin(Context ctx) {
        prefs(ctx).edit().remove(PIN_HASH_KEY).remove(LOCKED_APPS_KEY).apply();
    }

    static String hash(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((SALT + (pin == null ? "" : pin)).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    static void promptIfSet(Context ctx, Runnable onSuccess) {
        if (!isSet(ctx)) {
            onSuccess.run();
            return;
        }
        prompt(ctx, R.string.pin_enter_title, onSuccess);
    }

    static void prompt(Context ctx, int titleRes, Runnable onSuccess) {
        EditText input = pinInput(ctx);
        new AlertDialog.Builder(ctx)
                .setTitle(titleRes)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    if (verify(ctx, input.getText().toString())) {
                        onSuccess.run();
                    } else {
                        Toast.makeText(ctx, R.string.pin_wrong, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    static void promptSetOrRemove(Context ctx, Runnable onChanged) {
        if (isSet(ctx)) {
            prompt(ctx, R.string.pin_enter_title, () -> {
                clearPin(ctx);
                Toast.makeText(ctx, R.string.pin_removed, Toast.LENGTH_SHORT).show();
                onChanged.run();
            });
            return;
        }
        EditText input = pinInput(ctx);
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.pin_set_title)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String pin = input.getText().toString();
                    if (pin.length() != 4) {
                        Toast.makeText(ctx, R.string.pin_length_error, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    setPin(ctx, pin);
                    Toast.makeText(ctx, R.string.pin_saved, Toast.LENGTH_SHORT).show();
                    onChanged.run();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static EditText pinInput(Context ctx) {
        EditText input = new EditText(ctx);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        input.setHint("••••");
        return input;
    }
}
