package com.adit.app;

import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

/** A small, editable design preset inspired by the supplied cover gallery. */
public final class CoverTemplate {
    public static final String REEL = "reel";
    public static final String STORY = "story";
    public static final String YOUTUBE = "youtube";

    public final String id;
    public final String name;
    public final String title;
    public final String subtitle;
    public final String category;
    public final int background;
    public final int accent;
    public final int secondary;
    public final int layout;

    public CoverTemplate(String id, String name, String title, String subtitle,
                         String category, int background, int accent, int secondary,
                         int layout) {
        this.id = id;
        this.name = name;
        this.title = title;
        this.subtitle = subtitle;
        this.category = category;
        this.background = background;
        this.accent = accent;
        this.secondary = secondary;
        this.layout = layout;
    }

    public static List<CoverTemplate> all() {
        List<CoverTemplate> items = new ArrayList<>();
        items.add(new CoverTemplate("trend", "ترند رشد", "ترند رشد", "کسب‌وکار",
                REEL, rgb(8, 45, 50), rgb(76, 222, 128), Color.WHITE, 1));
        items.add(new CoverTemplate("professional", "کاور حرفه‌ای", "کاور حرفه‌ای", "بازدید بیشتر بگیر",
                REEL, rgb(50, 8, 120), rgb(255, 193, 7), Color.WHITE, 2));
        items.add(new CoverTemplate("creative", "ایده‌های خلاقانه", "ایده‌های کسب‌وکار", "خلاق",
                REEL, rgb(60, 35, 24), rgb(255, 183, 77), Color.WHITE, 3));
        items.add(new CoverTemplate("formula", "فرمول موفقیت", "فرمول موفقیت", "کسب‌وکار",
                REEL, rgb(10, 40, 25), rgb(102, 187, 106), Color.WHITE, 4));
        items.add(new CoverTemplate("focus", "تمرکز", "تمرکز روی هدف", "قدم‌های کوچک",
                REEL, rgb(35, 40, 12), rgb(255, 235, 59), Color.WHITE, 5));
        items.add(new CoverTemplate("street", "استایل خیابانی", "راهنمای استایل", "خیابانی",
                REEL, rgb(60, 20, 100), rgb(255, 213, 79), Color.WHITE, 6));
        items.add(new CoverTemplate("income", "درآمد", "درآمد دلاری", "از خونه",
                REEL, rgb(30, 65, 85), rgb(255, 213, 79), Color.WHITE, 7));
        items.add(new CoverTemplate("glass", "کپسول شیشه‌ای", "بیست رو حرفه‌ای کن", "قسمت اول",
                REEL, rgb(10, 20, 40), rgb(128, 223, 255), Color.WHITE, 8));
        items.add(new CoverTemplate("path", "مسیر", "راه‌های مهاجرت", "از طریق مدرک تحصیلی",
                REEL, rgb(60, 15, 25), rgb(255, 82, 82), Color.WHITE, 9));
        items.add(new CoverTemplate("podcast", "پادکست", "پادکست حرفه‌ای شو", "بخش‌نامه وزارت بهداشت",
                REEL, rgb(10, 60, 45), rgb(255, 213, 79), Color.WHITE, 10));
        items.add(new CoverTemplate("skin", "راز پوست", "راز پوست شیشه‌ای", "روتین ۳ مرحله‌ای من",
                REEL, rgb(128, 60, 80), rgb(255, 179, 200), Color.WHITE, 11));
        items.add(new CoverTemplate("properties", "مشخصات", "آپارتمان ۱۲۰ متری", "توافقی، تماس بگیرید",
                STORY, rgb(180, 170, 155), rgb(76, 175, 80), rgb(30, 30, 30), 12));
        items.add(new CoverTemplate("delivery", "وضعیت ارسال", "ارسال‌های امروز", "مرسوله امروز رفت",
                STORY, rgb(245, 222, 180), rgb(0, 150, 136), rgb(50, 40, 25), 13));
        items.add(new CoverTemplate("poll", "نظر داغ", "کار تیمی بهتره", "موافق یا مخالف؟",
                STORY, rgb(15, 35, 60), rgb(77, 182, 172), Color.WHITE, 14));
        items.add(new CoverTemplate("youtube-ai", "تامبنیل آموزشی", "LEARN AI", "FROM SCRATCH",
                YOUTUBE, rgb(19, 90, 140), rgb(255, 213, 79), Color.WHITE, 15));
        items.add(new CoverTemplate("youtube-vs", "تامبنیل مقایسه", "SORELO VS OTHER AI", "AI",
                YOUTUBE, rgb(30, 20, 90), rgb(76, 175, 80), Color.WHITE, 16));
        items.add(new CoverTemplate("youtube-news", "تامبنیل خبر", "BREAKING NEWS", "IMPOSSIBLE CHALLENGE",
                YOUTUBE, rgb(150, 20, 30), rgb(255, 235, 59), Color.WHITE, 17));
        return items;
    }

    private static int rgb(int r, int g, int b) {
        return Color.rgb(Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)), Math.max(0, Math.min(255, b)));
    }
}
