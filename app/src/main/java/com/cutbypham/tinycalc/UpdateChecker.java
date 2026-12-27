package com.cutbypham.tinycalc;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.View;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Tiny zero-dependency GitHub Releases update checker.
 * Checks at most once every 12 hours on a background thread and fails silently offline.
 */
final class UpdateChecker {

    private static final String API_URL =
            "https://api.github.com/repos/cutbypham/tiny-calc/releases/latest";
    private static final String FALLBACK_RELEASES_URL =
            "https://github.com/cutbypham/tiny-calc/releases/latest";
    private static final String PREFS_NAME = "tiny_calc_prefs";
    private static final String KEY_LAST_CHECK = "update_last_check";
    private static final String KEY_LATEST_TAG = "update_latest_tag";
    private static final String KEY_LATEST_URL = "update_latest_url";
    private static final long CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L;

    private UpdateChecker() {}

    static void check(final Activity activity, final TextView badge) {
        final SharedPreferences prefs =
                activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        final String currentVersion = getCurrentVersion(activity);

        // Immediately show cached update banner if a newer tag was already discovered
        String cachedTag = prefs.getString(KEY_LATEST_TAG, "");
        String cachedUrl = prefs.getString(KEY_LATEST_URL, FALLBACK_RELEASES_URL);
        if (isNewer(cachedTag, currentVersion)) {
            showBadge(activity, badge, cachedTag, cachedUrl);
        }

        long lastCheck = prefs.getLong(KEY_LAST_CHECK, 0L);
        if (System.currentTimeMillis() - lastCheck < CHECK_INTERVAL_MS) {
            return;
        }

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(API_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "tiny-calc-android");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    return;
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader =
                             new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                }

                JSONObject json = new JSONObject(sb.toString());
                final String tag = json.optString("tag_name", "").trim();
                final String releaseUrl = json.optString("html_url", FALLBACK_RELEASES_URL).trim();

                prefs.edit()
                        .putLong(KEY_LAST_CHECK, System.currentTimeMillis())
                        .putString(KEY_LATEST_TAG, tag)
                        .putString(KEY_LATEST_URL, releaseUrl)
                        .apply();

                if (isNewer(tag, currentVersion)) {
                    activity.runOnUiThread(() -> {
                        if (!activity.isFinishing() && !activity.isDestroyed()) {
                            showBadge(activity, badge, tag, releaseUrl);
                        }
                    });
                }
            } catch (Exception ignored) {
                // Offline or rate-limited: fail silently.
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private static void showBadge(
            final Activity activity, final TextView badge, String tag, final String url) {
        String label = tag.startsWith("v") ? tag : "v" + tag;
        badge.setText("UPDATE " + label);
        badge.setVisibility(View.VISIBLE);
        badge.setOnClickListener(v -> {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception ignored) {
                // No browser installed.
            }
        });
    }

    private static String getCurrentVersion(Context context) {
        try {
            return context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0.0.0";
        }
    }

    static boolean isNewer(String remoteTag, String localVersion) {
        if (remoteTag == null || remoteTag.isEmpty() || localVersion == null) return false;
        int[] remote = parseSemver(remoteTag);
        int[] local = parseSemver(localVersion);
        for (int i = 0; i < 3; i++) {
            if (remote[i] != local[i]) return remote[i] > local[i];
        }
        return false;
    }

    private static int[] parseSemver(String raw) {
        String clean = raw.trim();
        if (clean.startsWith("v") || clean.startsWith("V")) {
            clean = clean.substring(1);
        }
        int dash = clean.indexOf('-');
        if (dash >= 0) clean = clean.substring(0, dash);
        String[] parts = clean.split("\\.");
        int[] result = new int[]{0, 0, 0};
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            try {
                result[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ignored) {
                return new int[]{0, 0, 0};
            }
        }
        return result;
    }
}
