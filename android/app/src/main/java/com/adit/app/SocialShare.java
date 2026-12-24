package com.adit.app;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;

/** User-initiated sharing to installed mobile apps; no silent cloud upload. */
public final class SocialShare {
    private SocialShare() {
    }

    public static boolean shareTextAndMedia(Context context, String caption, File media,
                                            String mimeType, String platform) {
        if (caption != null && !caption.trim().isEmpty()) {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(
                    Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Adit caption", caption));
            }
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        String type = media == null ? "text/plain" : mimeType;
        intent.setType(type == null ? "application/octet-stream" : type);
        if (caption != null && !caption.trim().isEmpty()) {
            intent.putExtra(Intent.EXTRA_TEXT, caption);
        }
        if (media != null && media.exists()) {
            Uri uri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".fileprovider", media);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        String packageName = packageFor(platform);
        if ("tiktok".equals(platform) && packageName != null
                && !isInstalled(context, packageName)) {
            packageName = "com.ss.android.ugc.trill";
        }
        if (packageName != null && isInstalled(context, packageName)) {
            intent.setPackage(packageName);
            try {
                context.startActivity(intent);
                return true;
            } catch (ActivityNotFoundException ignored) {
                intent.setPackage(null);
            }
        }
        context.startActivity(Intent.createChooser(intent, "انتشار با Adit")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return false;
    }

    public static String packageFor(String platform) {
        if (platform == null) {
            return null;
        }
        switch (platform) {
            case "instagram":
                return "com.instagram.android";
            case "tiktok":
                return "com.zhilang.tiktok";
            case "telegram":
                return "org.telegram.messenger";
            case "linkedin":
                return "com.linkedin.android";
            case "x":
                return "com.twitter.android";
            case "youtube":
                return "com.google.android.youtube";
            default:
                return null;
        }
    }

    private static boolean isInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException error) {
            return false;
        }
    }
}
