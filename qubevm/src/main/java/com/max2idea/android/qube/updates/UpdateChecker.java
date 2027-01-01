/*
Copyright (C) Max Kastanas 2012
Copyright (C) Rhn 2026
 */
package com.max2idea.android.qube.updates;

import android.app.Activity;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.qube.emu.lib.R;
import com.max2idea.android.qube.main.Config;
import com.max2idea.android.qube.main.QubeApplication;
import com.max2idea.android.qube.main.QubeSettingsManager;
import com.max2idea.android.qube.network.NetworkUtils;

import java.nio.charset.StandardCharsets;

/** Software Update notifier for checking if a new version is published.
  */
public class UpdateChecker {
    private static final String TAG = "UpdateChecker";

    public static void checkNewVersion(final Activity activity) {
        if (!QubeSettingsManager.getPromptUpdateVersion(activity)) {
            return;
        }

        try {
            byte[] streamData = NetworkUtils.getContentFromUrl(Config.versionLink);
            final String versionStr = new String(streamData, StandardCharsets.UTF_8).trim();
            String versionName = getVersionName(versionStr);

            String currentVersion = QubeApplication.getQubeVersionString();
            boolean newer = currentVersion == null || currentVersion.trim().isEmpty()
                    ? getVersionCode(versionStr) > QubeApplication.getQubeVersion()
                    : isNewerVersion(versionName, currentVersion);
            if (newer) {
                final String finalVersionName = versionName;
                final String changelog = getChangelogForVersion(getChangelog(), finalVersionName);
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        promptNewVersion(activity, finalVersionName, changelog);
                    }
                });
            }
        } catch (Exception ex) {
            Log.w(TAG, "Could not get new version: " + ex.getMessage());
            if (Config.debug)
                ex.printStackTrace();
        }
    }

    private static String getChangelog() {
        try {
            byte[] changelogData = NetworkUtils.getContentFromUrl(Config.changelogLink);
            String changelog = new String(changelogData, StandardCharsets.UTF_8).trim();
            if (!changelog.isEmpty()) {
                return changelog;
            }
        } catch (Exception ex) {
            Log.w(TAG, "Could not get changelog: " + ex.getMessage());
            if (Config.debug)
                ex.printStackTrace();
        }
        return QubeApplication.getInstance().getString(R.string.ChangelogFetchFailed);
    }

    private static String getChangelogForVersion(String changelog, String versionName) {
        String[] lines = changelog.split("\\R");
        String appName = QubeApplication.getInstance().getString(R.string.app_name);
        String versionHeader = appName + " v" + versionName;
        String markdownHeader = "## " + versionName;
        int start = -1;
        boolean markdown = false;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.contains(versionHeader)) {
                start = i;
                markdown = false;
                break;
            }
            if (line.equals(markdownHeader) || line.startsWith(markdownHeader + " ")
                    || line.startsWith(markdownHeader + "\t")) {
                start = i;
                markdown = true;
                break;
            }
        }

        if (start == -1) {
            return QubeApplication.getInstance().getString(R.string.ChangelogNotFound);
        }

        int end = start + 1;
        while (end < lines.length) {
            String line = lines[end].trim();
            if ((markdown && line.startsWith("## "))
                    || (!markdown && line.startsWith("* " + appName + " v"))) {
                break;
            }
            end++;
        }

        StringBuilder releaseChangelog = new StringBuilder();
        for (int i = start; i < end; i++) {
            if (releaseChangelog.length() > 0) {
                releaseChangelog.append('\n');
            }
            releaseChangelog.append(lines[i]);
        }
        return releaseChangelog.toString().trim();
    }

    private static int getVersionCode(String versionStr) {
        int[] segments = parseVersion(versionStr);
        if (segments == null) {
            return -1;
        }
        return segments[0] * 10000 + segments[1] * 100 + segments[2];
    }

    private static String getVersionName(String versionStr) {
        String value = versionStr == null ? "" : versionStr.trim();
        String[] parts = value.split("\\.");
        if (parts.length >= 3) {
            return parts[0] + "." + parts[1] + "." + parts[2];
        }
        if (parts.length == 2) {
            try {
                int encoded = Integer.parseInt(parts[0]);
                int patch = Integer.parseInt(parts[1]);
                // QubeVM used values such as 701.09 for version 7.1.9.
                if (encoded >= 100) {
                    return (encoded / 100) + "." + (encoded % 100) + "." + patch;
                }
            } catch (NumberFormatException ignored) {
                // Let the comparator reject malformed input below.
            }
        }
        return value;
    }

    private static boolean isNewerVersion(String candidate, String current) {
        int[] candidateParts = parseVersion(candidate);
        int[] currentParts = parseVersion(current);
        if (candidateParts == null || currentParts == null) {
            return false;
        }
        for (int i = 0; i < candidateParts.length; i++) {
            if (candidateParts[i] != currentParts[i]) {
                return candidateParts[i] > currentParts[i];
            }
        }
        return false;
    }

    private static int[] parseVersion(String value) {
        String normalized = getVersionName(value);
        String[] parts = normalized.split("\\.");
        if (parts.length == 0 || parts.length > 3) {
            return null;
        }
        int[] result = {0, 0, 0};
        try {
            for (int i = 0; i < parts.length; i++) {
                result[i] = Integer.parseInt(parts[i]);
                if (result[i] < 0) {
                    return null;
                }
            }
        } catch (NumberFormatException ignored) {
            return null;
        }
        return result;
    }

    public static void promptNewVersion(final Activity activity, String version, String changelog) {

        TextView stateView = new TextView(activity);
        stateView.setText(changelog);
        stateView.setPadding(20, 20, 20, 20);
        stateView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView changelogView = new ScrollView(activity);
        changelogView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        changelogView.addView(stateView);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.NewVersion) + " " + version)
                .setIcon(R.drawable.info_24px)
                .setView(changelogView)
                .setPositiveButton(activity.getString(R.string.GenNewVersion),
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                NetworkUtils.openURL(activity, Config.newVersionLink + version);
                            }
                        })
                .setNegativeButton(activity.getString(R.string.DoNotShowAgain),
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                QubeSettingsManager.setPromptUpdateVersion(activity, false);
                            }
                        });
        builder.show();
    }
}
