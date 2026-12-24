package com.adit.app;

import java.util.ArrayList;
import java.util.List;

/** Caption design catalog and editable style parameters. */
public final class CaptionStyle {
    public String key;
    public String nameEn;
    public String nameFa;
    public String description;
    public String textColor;
    public String highlightColor;
    public String bgColor;
    public String bgAlpha;
    public String outlineColor;
    public String shadowColor;
    public boolean bold;
    public int outline;
    public int shadow;
    public String layout;
    public String entrance;
    public String activeEffect;
    public boolean glow;
    public boolean blurIn;
    public String emoji;
    public String emojiPosition;
    public String highlightMode;
    public double rotation;
    public boolean rtl;
    public boolean pro;
    public boolean isNew;
    public int trendingRank;

    public CaptionStyle(String key, String nameEn, String nameFa, String description) {
        this.key = key;
        this.nameEn = nameEn;
        this.nameFa = nameFa;
        this.description = description;
        this.textColor = "FFFFFF";
        this.highlightColor = "FFD400";
        this.bgColor = "000000";
        this.bgAlpha = "00";
        this.outlineColor = "000000";
        this.shadowColor = "000000";
        this.bold = true;
        this.outline = 2;
        this.shadow = 1;
        this.layout = "line";
        this.entrance = "pop";
        this.activeEffect = "color";
        this.glow = false;
        this.blurIn = false;
        this.emoji = "";
        this.emojiPosition = "above";
        this.highlightMode = "each";
        this.rotation = 0.0;
        this.rtl = false;
        this.pro = false;
        this.isNew = false;
        this.trendingRank = 0;
    }

    public CaptionStyle textColor(String value) {
        this.textColor = value;
        return this;
    }

    public CaptionStyle highlightColor(String value) {
        this.highlightColor = value;
        return this;
    }

    public CaptionStyle bgColor(String value) {
        this.bgColor = value;
        return this;
    }

    public CaptionStyle bgAlpha(String value) {
        this.bgAlpha = value;
        return this;
    }

    public CaptionStyle outlineColor(String value) {
        this.outlineColor = value;
        return this;
    }

    public CaptionStyle shadowColor(String value) {
        this.shadowColor = value;
        return this;
    }

    public CaptionStyle bold(boolean value) {
        this.bold = value;
        return this;
    }

    public CaptionStyle outline(int value) {
        this.outline = value;
        return this;
    }

    public CaptionStyle shadow(int value) {
        this.shadow = value;
        return this;
    }

    public CaptionStyle layout(String value) {
        this.layout = value;
        return this;
    }

    public CaptionStyle entrance(String value) {
        this.entrance = value;
        return this;
    }

    public CaptionStyle activeEffect(String value) {
        this.activeEffect = value;
        return this;
    }

    public CaptionStyle glow(boolean value) {
        this.glow = value;
        return this;
    }

    public CaptionStyle blurIn(boolean value) {
        this.blurIn = value;
        return this;
    }

    public CaptionStyle emoji(String value) {
        this.emoji = value;
        return this;
    }

    public CaptionStyle emojiPosition(String value) {
        this.emojiPosition = value;
        return this;
    }

    public CaptionStyle highlightMode(String value) {
        this.highlightMode = value;
        return this;
    }

    public CaptionStyle rotation(double value) {
        this.rotation = value;
        return this;
    }

    public CaptionStyle rtl(boolean value) {
        this.rtl = value;
        return this;
    }

    public CaptionStyle pro(boolean value) {
        this.pro = value;
        return this;
    }

    public CaptionStyle isNew(boolean value) {
        this.isNew = value;
        return this;
    }

    public CaptionStyle trendingRank(int value) {
        this.trendingRank = value;
        return this;
    }

    public CaptionStyle copy() {
        CaptionStyle other = new CaptionStyle(key, nameEn, nameFa, description);
        other.textColor = textColor;
        other.highlightColor = highlightColor;
        other.bgColor = bgColor;
        other.bgAlpha = bgAlpha;
        other.outlineColor = outlineColor;
        other.shadowColor = shadowColor;
        other.bold = bold;
        other.outline = outline;
        other.shadow = shadow;
        other.layout = layout;
        other.entrance = entrance;
        other.activeEffect = activeEffect;
        other.glow = glow;
        other.blurIn = blurIn;
        other.emoji = emoji;
        other.emojiPosition = emojiPosition;
        other.highlightMode = highlightMode;
        other.rotation = rotation;
        other.rtl = rtl;
        other.pro = pro;
        other.isNew = isNew;
        other.trendingRank = trendingRank;
        return other;
    }

    public static List<CaptionStyle> all() {
        List<CaptionStyle> items = new ArrayList<>();
        items.add(new CaptionStyle("frost-capsule", "Frost Capsule", "کپسول شیشه‌ای", "Frosted-glass capsule behind the line; the spoken word pops in gold.")
                .bgColor("3A2A1A")
                .bgAlpha("40")
                .outline(1)
                .shadow(0)
                .layout("pill")
                .pro(true)
                .trendingRank(1));
        items.add(new CaptionStyle("wild-type-flow", "Wild Type Flow", "تایپ روان", "Flowing kinetic typography; words stream in with a smooth rise.")
                .shadow(2)
                .entrance("rise")
                .activeEffect("scale")
                .pro(true)
                .trendingRank(2));
        items.add(new CaptionStyle("bold-highlight", "Bold Highlight", "هایلایت پررنگ", "White bold text; the spoken word pops in yellow. The classic viral look.")
                .trendingRank(3));
        items.add(new CaptionStyle("glass-style", "Glass Style", "استایل شیشه‌ای", "Frosted translucent box behind soft cyan-highlighted words.")
                .highlightColor("7FE7FF")
                .bgColor("0A2A3A")
                .bgAlpha("60")
                .outline(1)
                .shadow(0)
                .layout("pill")
                .entrance("fade")
                .trendingRank(4));
        items.add(new CaptionStyle("writer-line", "Writer Line", "خط نویسنده", "Clean editorial look; the active word turns pink.")
                .highlightColor("FF7AB8")
                .outline(1)
                .shadow(0)
                .entrance("fade")
                .trendingRank(5));
        items.add(new CaptionStyle("plain-bold", "Plain Bold", "پررنگ ساده", "Just bold white text. No effects — pure and readable.")
                .entrance("none")
                .activeEffect("none"));
        items.add(new CaptionStyle("gold-capsule", "Gold Capsule", "کپسول طلایی", "Brown-gold capsule with gold text — premium and warm.")
                .textColor("FFD98A")
                .highlightColor("FFB300")
                .bgColor("2A1A0A")
                .bgAlpha("30")
                .outline(1)
                .shadow(0)
                .layout("pill")
                .pro(true));
        items.add(new CaptionStyle("focus-blur", "Focus", "فوکوس", "The whole line sits soft and out of focus; each word pulls sharp as it is spoken.")
                .highlightColor("FFFFFF")
                .entrance("blur")
                .blurIn(true));
        items.add(new CaptionStyle("sticker-pop", "Sticker Pop", "استیکر پاپ", "A 🔥 sticker drops onto the spoken word, which flashes green.")
                .highlightColor("39FF6A")
                .activeEffect("emoji")
                .emoji("🔥")
                .pro(true));
        items.add(new CaptionStyle("glow-pill-top", "Glow Pill Top", "کپسول درخشان بالا", "Two lines: the first word glows in a blue pill on top, the rest below.")
                .highlightColor("4DA6FF")
                .bgColor("0A1A3A")
                .bgAlpha("20")
                .shadow(2)
                .layout("two_line")
                .activeEffect("pill")
                .glow(true)
                .highlightMode("first")
                .pro(true)
                .isNew(true));
        items.add(new CaptionStyle("red-first-word", "Red First Word", "کلمه اول قرمز", "Two lines: the first word in bold red, the rest in white below.")
                .highlightColor("FF3B30")
                .layout("two_line")
                .highlightMode("first")
                .pro(true));
        items.add(new CaptionStyle("marker-box", "Marker Box", "هایلایت ماژیکی", "A red highlighter box swipes behind the whole line.")
                .highlightColor("FF2D2D")
                .bgColor("FF2D2D")
                .outline(0)
                .shadow(0)
                .layout("box")
                .entrance("fade")
                .activeEffect("box")
                .isNew(true));
        items.add(new CaptionStyle("split-boxes", "Split Boxes", "باکس‌های جدا", "A red box behind the first word, a white box behind the rest — slightly tilted.")
                .highlightColor("FF2D2D")
                .bgColor("FF2D2D")
                .outline(0)
                .shadow(0)
                .layout("box")
                .activeEffect("box")
                .rotation(4.0)
                .pro(true));
        items.add(new CaptionStyle("white-pill", "White Pill", "کپسول سفید", "A clean white pill outline wraps the line.")
                .bgAlpha("FF")
                .outlineColor("FFFFFF")
                .outline(3)
                .shadow(0)
                .layout("pill")
                .pro(true));
        items.add(new CaptionStyle("yellow-word", "Yellow Word", "کلمه زرد", "The spoken word turns yellow; the rest stays white."));
        items.add(new CaptionStyle("neon-green", "Neon Green", "سبز نئونی", "The spoken word burns with a green neon glow.")
                .highlightColor("39FF6A")
                .shadow(3)
                .activeEffect("glow")
                .glow(true)
                .pro(true));
        items.add(new CaptionStyle("yellow-last", "Yellow Last", "آخرین کلمه زرد", "Only the final word lands in yellow — a clean punchline.")
                .highlightMode("last")
                .isNew(true));
        items.add(new CaptionStyle("red-underline", "Red Underline", "زیرخط قرمز", "A red underline sweeps under the spoken word.")
                .highlightColor("FF3B30")
                .entrance("fade")
                .activeEffect("underline"));
        items.add(new CaptionStyle("waveform", "Waveform", "موج صدا", "Green audio bars pulse behind the line as you speak.")
                .highlightColor("39FF6A")
                .entrance("wave")
                .pro(true)
                .isNew(true));
        items.add(new CaptionStyle("typewriter", "Typewriter", "تایپ‌رایتر", "Words type in with a blinking cursor after the active word.")
                .entrance("typewriter"));
        items.add(new CaptionStyle("green-box-pill", "Green Box Pill", "باکس سبز در کپسول", "The spoken word sits in a green box inside a white pill.")
                .highlightColor("39FF6A")
                .bgColor("39FF6A")
                .shadow(0)
                .layout("pill")
                .activeEffect("box"));
        items.add(new CaptionStyle("gray-gradient", "Gray Gradient", "گرادیان خاکستری", "Soft gray gradient text — quiet and premium.")
                .textColor("C0C0C0")
                .highlightColor("FFFFFF")
                .outline(1)
                .shadow(0)
                .entrance("fade")
                .pro(true));
        items.add(new CaptionStyle("neon-ring", "Neon Ring", "حلقه نئونی", "A purple-blue neon ring wraps the line.")
                .highlightColor("B388FF")
                .bgColor("1A0A3A")
                .bgAlpha("40")
                .outline(3)
                .shadow(3)
                .layout("pill")
                .activeEffect("glow")
                .glow(true)
                .pro(true));
        items.add(new CaptionStyle("chat-bubble", "Chat Bubble", "حباب چت", "A white speech bubble with the line and a 🔥 inside — like a message.")
                .textColor("1A1A1A")
                .highlightColor("FF6B00")
                .bgColor("FFFFFF")
                .outline(0)
                .shadow(2)
                .layout("bubble")
                .activeEffect("emoji")
                .emoji("🔥")
                .emojiPosition("before")
                .pro(true));
        items.add(new CaptionStyle("orange-underline", "Orange Underline", "زیرخط نارنجی", "An orange underline marks the spoken word.")
                .highlightColor("FF9500")
                .entrance("fade")
                .activeEffect("underline"));
        items.add(new CaptionStyle("red-brackets", "Red Brackets", "براکت قرمز", "The spoken word is framed in red brackets [word].")
                .highlightColor("FF3B30")
                .activeEffect("bracket")
                .pro(true));
        items.add(new CaptionStyle("stacked", "Stacked", "چیده عمودی", "Words stack vertically, one per line; the spoken word turns yellow.")
                .layout("stacked")
                .entrance("rise")
                .pro(true));
        items.add(new CaptionStyle("cyan-fire", "Cyan Fire", "فیروزه‌ای آتشین", "The spoken word in cyan with a 🔥 drop above it.")
                .highlightColor("00E5FF")
                .shadow(2)
                .activeEffect("emoji")
                .glow(true)
                .emoji("🔥")
                .pro(true)
                .isNew(true));
        items.add(new CaptionStyle("single-word", "Single Word", "تک‌کلمه", "One giant word at a time — maximum punch.")
                .textColor("FFD400")
                .outline(3)
                .shadow(2)
                .activeEffect("scale")
                .highlightMode("single"));
        items.add(new CaptionStyle("cyan-glow", "Cyan Glow", "درخشش فیروزه‌ای", "The spoken word glows cyan.")
                .highlightColor("00E5FF")
                .shadow(3)
                .activeEffect("glow")
                .glow(true));
        items.add(new CaptionStyle("dark-pill", "Dark Pill", "کپسول تیره", "A dark capsule behind white bold text.")
                .bgColor("111111")
                .bgAlpha("20")
                .outline(1)
                .shadow(0)
                .layout("pill")
                .entrance("fade"));
        items.add(new CaptionStyle("paper-collage", "Paper Collage", "کلاژ کاغذی", "Torn-paper collage look; words stick on like cut-outs.")
                .textColor("1A1A1A")
                .highlightColor("FF6B00")
                .bgColor("FFF3E0")
                .outline(0)
                .shadow(2)
                .layout("box")
                .activeEffect("box"));
        items.add(new CaptionStyle("sorelo-orbit", "Sorelo Orbit", "مدار سورلو", "Words orbit in with a gentle rotation.")
                .highlightColor("B388FF")
                .shadow(2)
                .entrance("rise")
                .activeEffect("scale")
                .rotation(18.0)
                .pro(true));
        items.add(new CaptionStyle("scrapbook", "Scrapbook", "اسکرپ‌بوک", "Handmade scrapbook feel with tilted, taped words.")
                .textColor("1A1A1A")
                .highlightColor("FF3B30")
                .bgColor("FFF8E1")
                .outline(0)
                .shadow(2)
                .layout("box")
                .activeEffect("box")
                .rotation(-5.0)
                .pro(true));
        items.add(new CaptionStyle("chat", "Chat", "چت", "Chat-style bubbles; each line lands like a message.")
                .textColor("1A1A1A")
                .highlightColor("4DA6FF")
                .bgColor("FFFFFF")
                .outline(0)
                .shadow(2)
                .layout("bubble")
                .pro(true));
        items.add(new CaptionStyle("marker", "Marker", "ماژیک", "A hand-style highlighter stroke swipes across the spoken word.")
                .textColor("1A1A1A")
                .bgColor("FFD400")
                .outline(0)
                .shadow(0)
                .layout("box")
                .entrance("fade")
                .activeEffect("box"));
        items.add(new CaptionStyle("rtl-classic", "RTL Classic", "کلاسیک راست‌چین", "Persian/Arabic right-to-left captions with joined letters and a yellow pop.")
                .rtl(true));
        items.add(new CaptionStyle("rtl-glow", "RTL Glow", "درخشش راست‌چین", "Right-to-left captions with a glowing active word.")
                .highlightColor("00E5FF")
                .shadow(3)
                .activeEffect("glow")
                .glow(true)
                .rtl(true));
        items.add(new CaptionStyle("rtl-marker", "RTL Marker", "ماژیک راست‌چین", "Right-to-left captions with a highlighter box behind the spoken word.")
                .textColor("1A1A1A")
                .bgColor("FFD400")
                .outline(0)
                .shadow(0)
                .layout("box")
                .entrance("fade")
                .activeEffect("box")
                .rtl(true));
        items.add(new CaptionStyle("neon-glow", "Neon Glow", "درخشش نئونی", "Cyberpunk neon green with a heavy glow on the active word.")
                .highlightColor("39FF6A")
                .shadow(4)
                .activeEffect("glow")
                .glow(true));
        items.add(new CaptionStyle("emoji-pop", "Emoji Pop", "ایموجی پاپ", "Drops a ✨ sticker next to the word being spoken.")
                .activeEffect("emoji")
                .emoji("✨")
                .emojiPosition("before"));
        return items;
    }

    public static CaptionStyle get(String key) {
        for (CaptionStyle style : all()) {
            if (style.key.equals(key)) {
                return style;
            }
        }
        throw new IllegalArgumentException("Unknown caption style: " + key);
    }

    public static CaptionStyle defaultStyle() {
        return get("bold-highlight");
    }
}
