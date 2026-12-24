package com.adit.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Deterministic, editable publish-kit formatting for major social platforms. */
public final class PublishKit {
    private PublishKit() {
    }

    public static String create(String source, String platform) {
        String text = clean(source);
        if (text.isEmpty()) {
            text = "محتوای تازه و کاربردی برای شما";
        }
        String tags = hashtags(text, 6);
        if ("x".equals(platform)) {
            return truncate(text + " " + tags, 280);
        }
        if ("linkedin".equals(platform)) {
            return "نکته حرفه‌ای:\n" + text + "\n\nچالش یا تجربه خود را در کامنت بنویسید.\n" + tags;
        }
        if ("tiktok".equals(platform)) {
            return text + "\n\n#برای_شما #ترند " + tags;
        }
        if ("telegram".equals(platform)) {
            return "📢 " + text + "\n\n" + tags + "\n\nبرای دریافت مطالب بیشتر عضو شوید.";
        }
        return text + "\n\nنظر خود را با ما به اشتراک بگذارید.\n" + tags;
    }

    public static String hashtags(String source, int maximum) {
        Set<String> unique = new LinkedHashSet<>();
        String[] tokens = clean(source).split("\\s+");
        for (String token : tokens) {
            String word = token.replaceAll("^[#\\p{P}]+|[\\p{P}]+$", "");
            if (word.length() < 3 || word.matches("\\d+")) {
                continue;
            }
            unique.add("#" + word.replace(' ', '_'));
            if (unique.size() >= Math.max(1, maximum)) {
                break;
            }
        }
        if (unique.isEmpty()) {
            unique.add("#Adit");
            unique.add("#محتوا");
        }
        StringBuilder result = new StringBuilder();
        for (String tag : unique) {
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(tag);
        }
        return result.toString();
    }

    private static String clean(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }

    private static String truncate(String value, int maximum) {
        if (value.length() <= maximum) {
            return value;
        }
        return value.substring(0, Math.max(1, maximum - 1)).trim() + "…";
    }
}
