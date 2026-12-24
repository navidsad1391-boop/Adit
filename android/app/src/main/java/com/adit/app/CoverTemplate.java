package com.adit.app;

import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

/** A small, editable design preset inspired by the supplied cover gallery. */
public final class CoverTemplate {
    public static final String REEL = "reel";
    public static final String STORY = "story";
    public static final String YOUTUBE = "youtube";
    public static final String POST = "post";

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
        // The remaining reel, story, thumbnail and image-post looks from the
        // researched Sorelo catalog. Each remains fully editable in CoverView.
        items.add(new CoverTemplate("nobody-says", "هیچکس نمیگه", "هیچکس نمیگه!", "راز موفقیت",
                REEL, rgb(25, 20, 35), rgb(255, 82, 128), Color.WHITE, 9));
        items.add(new CoverTemplate("solution", "راه حل", "راه حل ساده", "قسمت جدید",
                REEL, rgb(8, 35, 65), rgb(255, 213, 79), Color.WHITE, 4));
        items.add(new CoverTemplate("common-mistake", "اشتباه رایج", "اشتباه رایج", "عدد ۱ را ببین",
                REEL, rgb(55, 55, 60), rgb(255, 213, 79), Color.WHITE, 2));
        items.add(new CoverTemplate("glass-card", "کارت شیشه‌ای", "همین حالا ببین", "گیمینگ و تکنولوژی",
                REEL, rgb(25, 15, 55), rgb(128, 223, 255), Color.WHITE, 8));
        items.add(new CoverTemplate("bar", "نوار", "کتاب و یادگیری", "سوال امروز",
                REEL, rgb(220, 200, 160), rgb(255, 213, 79), rgb(30, 30, 30), 7));
        items.add(new CoverTemplate("anniversary", "سالگرد", "سالگرد مشترک", "قدردانی از همراهی",
                STORY, rgb(75, 20, 45), rgb(255, 120, 160), Color.WHITE, 5));
        items.add(new CoverTemplate("here", "اینجا", "اینجا", "گفتگو و کامنت",
                STORY, rgb(20, 45, 65), rgb(77, 182, 172), Color.WHITE, 13));
        items.add(new CoverTemplate("hafez", "فال حافظ", "فال امروز", "نیت خود را بگو",
                STORY, rgb(70, 35, 20), rgb(255, 193, 7), Color.WHITE, 10));
        items.add(new CoverTemplate("before-after", "قبل / بعد", "قبل / بعد", "نتایج جلسه",
                STORY, rgb(40, 55, 65), rgb(76, 222, 128), Color.WHITE, 12));
        items.add(new CoverTemplate("right-wrong", "درست و غلط", "درست یا غلط؟", "آموزش پوست",
                STORY, rgb(35, 45, 40), rgb(76, 222, 128), Color.WHITE, 14));
        items.add(new CoverTemplate("word-today", "کلمه امروز", "کلمه امروز", "تعریف و مثال",
                STORY, rgb(45, 35, 65), rgb(179, 136, 255), Color.WHITE, 8));
        items.add(new CoverTemplate("working-hours", "ساعت کاری", "ساعت کاری", "الان باز هستیم",
                STORY, rgb(25, 55, 55), rgb(255, 213, 79), Color.WHITE, 16));
        items.add(new CoverTemplate("youtube-tech", "بررسی تکنولوژی", "iPHONE VS PIXEL", "TECH REVIEW",
                YOUTUBE, rgb(20, 45, 75), rgb(76, 222, 255), Color.WHITE, 15));
        items.add(new CoverTemplate("youtube-top", "بهترین‌ها", "TOP 10 DESTINATIONS", "TRAVEL",
                YOUTUBE, rgb(20, 65, 65), rgb(255, 213, 79), Color.WHITE, 16));
        items.add(new CoverTemplate("youtube-gaming", "گیمینگ", "THIS BOSS IS INSANE", "GAMING",
                YOUTUBE, rgb(45, 15, 65), rgb(255, 82, 128), Color.WHITE, 17));
        items.add(new CoverTemplate("youtube-reaction", "واکنش", "I CAN'T BELIEVE THIS", "REACTION",
                YOUTUBE, rgb(75, 20, 25), rgb(255, 235, 59), Color.WHITE, 2));
        items.add(new CoverTemplate("youtube-doc", "مستند", "THE UNTOLD STORY", "DOCUMENTARY",
                YOUTUBE, rgb(20, 25, 35), rgb(255, 193, 7), Color.WHITE, 5));
        items.add(new CoverTemplate("youtube-podcast", "پادکست", "I BEAT THE HARDEST BOSS", "PODCAST AI",
                YOUTUBE, rgb(15, 55, 45), rgb(76, 222, 128), Color.WHITE, 10));
        items.add(new CoverTemplate("product-launch", "لانچ محصول", "NEW PRODUCT LAUNCH", "فروش ویژه",
                POST, rgb(35, 25, 55), rgb(255, 193, 7), Color.WHITE, 8));
        items.add(new CoverTemplate("product-sale", "پست فروش", "SALE TODAY", "تخفیف محدود",
                POST, rgb(100, 25, 35), rgb(255, 235, 59), Color.WHITE, 2));
        items.add(new CoverTemplate("unboxing", "آنباکسینگ", "UNBOXING", "اولین نگاه",
                POST, rgb(25, 55, 65), rgb(128, 223, 255), Color.WHITE, 12));
        items.add(new CoverTemplate("fashion-editorial", "مد و زیبایی", "FASHION EDITORIAL", "استایل ویژه",
                POST, rgb(65, 45, 55), rgb(255, 179, 200), Color.WHITE, 13));
        items.add(new CoverTemplate("food-restaurant", "رستوران", "TASTE THE MOMENT", "غذای امروز",
                POST, rgb(75, 40, 20), rgb(255, 183, 77), Color.WHITE, 7));
        items.add(new CoverTemplate("portrait", "پرتره", "PORTRAIT STORY", "شخصی",
                POST, rgb(35, 35, 45), rgb(255, 255, 255), Color.WHITE, 5));
        items.add(new CoverTemplate("creator-brand", "برند شخصی", "I AM A CREATOR", "برند من",
                POST, rgb(25, 35, 55), rgb(76, 222, 255), Color.WHITE, 16));
        items.add(new CoverTemplate("poster-ad", "پوستر تبلیغاتی", "MAKE IT HAPPEN", "پیشنهاد ویژه",
                POST, rgb(45, 20, 65), rgb(255, 213, 79), Color.WHITE, 15));
        return items;
    }

    public int outputWidth() {
        return YOUTUBE.equals(category) ? 1280 : 1080;
    }

    public int outputHeight() {
        if (YOUTUBE.equals(category)) {
            return 720;
        }
        return POST.equals(category) ? 1350 : 1920;
    }

    private static int rgb(int r, int g, int b) {
        return Color.rgb(Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)), Math.max(0, Math.min(255, b)));
    }
}
