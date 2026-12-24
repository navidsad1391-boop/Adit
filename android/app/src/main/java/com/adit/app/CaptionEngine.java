package com.adit.app;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dependency-free caption model and SRT/WebVTT/ASS exporters.
 *
 * <p>The Android speech recognizer can supply real word timestamps through
 * {@link VoskTranscriber}. Text-only captions use {@link #estimate(String)} so
 * that the design tools remain usable without a media file.</p>
 */
public final class CaptionEngine {
    private CaptionEngine() {
    }

    public static final class Word implements Serializable {
        private static final long serialVersionUID = 1L;

        public final String text;
        public final double start;
        public final double end;

        public Word(String text, double start, double end) {
            this.text = text == null ? "" : text;
            this.start = Math.max(0.0, start);
            this.end = Math.max(this.start, end);
        }

        public double duration() {
            return Math.max(0.0, end - start);
        }

        public Word withText(String value) {
            return new Word(value, start, end);
        }

        public Word withTimes(double newStart, double newEnd) {
            return new Word(text, newStart, newEnd);
        }
    }

    /** A readable line of words, used for line-level exports. */
    public static final class Segment {
        public final double start;
        public final double end;
        public final List<Word> words;

        Segment(double start, double end, List<Word> words) {
            this.start = start;
            this.end = end;
            this.words = words;
        }
    }

    public static List<Word> estimate(String text) {
        List<Word> result = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return result;
        }
        String[] tokens = text.trim().split("\\s+");
        double cursor = 0.0;
        for (String token : tokens) {
            int letters = token.replaceAll("[\\p{P}\\p{S}]", "").length();
            double duration = Math.max(0.15, Math.min(0.9, Math.max(1, letters) / 14.0));
            result.add(new Word(token, cursor, cursor + duration));
            cursor += duration;
        }
        return result;
    }

    public static List<Segment> groupIntoSegments(List<Word> words, int maxWords) {
        List<Segment> result = new ArrayList<>();
        if (words == null || words.isEmpty()) {
            return result;
        }
        int size = Math.max(1, maxWords);
        for (int from = 0; from < words.size(); from += size) {
            List<Word> group = new ArrayList<>(words.subList(from,
                    Math.min(words.size(), from + size)));
            result.add(new Segment(group.get(0).start, group.get(group.size() - 1).end, group));
        }
        return result;
    }

    public static List<Word> shift(List<Word> words, double deltaSeconds) {
        List<Word> result = new ArrayList<>();
        for (Word word : words) {
            result.add(new Word(word.text, word.start + deltaSeconds, word.end + deltaSeconds));
        }
        return result;
    }

    public static boolean isRtl(String text) {
        if (text == null) {
            return false;
        }
        int rtl = 0;
        int latin = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 0x0600 && c <= 0x06FF)
                    || (c >= 0x0750 && c <= 0x077F)
                    || (c >= 0xFB50 && c <= 0xFDFF)
                    || (c >= 0xFE70 && c <= 0xFEFF)) {
                rtl++;
            } else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                latin++;
            }
        }
        return rtl > latin;
    }

    public static String toSrt(List<Word> words) {
        return toSrt(words, CaptionStyle.defaultStyle(), true);
    }

    public static String toSrt(List<Word> words, CaptionStyle style, boolean wordLevel) {
        StringBuilder out = new StringBuilder();
        int index = 1;
        if (wordLevel) {
            for (Word word : words) {
                out.append(index++).append('\n');
                out.append(formatSrtTime(word.start)).append(" --> ")
                        .append(formatSrtTime(word.end)).append('\n');
                out.append(srtWord(word, style, true)).append("\n\n");
            }
        } else {
            for (Segment segment : groupIntoSegments(words, 7)) {
                out.append(index++).append('\n');
                out.append(formatSrtTime(segment.start)).append(" --> ")
                        .append(formatSrtTime(segment.end)).append('\n');
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < segment.words.size(); i++) {
                    if (i > 0) {
                        line.append(' ');
                    }
                    line.append(srtWord(segment.words.get(i), style, i == segment.words.size() - 1));
                }
                out.append(line).append("\n\n");
            }
        }
        return out.toString();
    }

    private static String srtWord(Word word, CaptionStyle style, boolean active) {
        String text = escapeXml(word.text);
        if (active && style.activeEffect != null && !"none".equals(style.activeEffect)) {
            text = "<font color=\"#" + safeHex(style.highlightColor) + "\"><b>" + text + "</b></font>";
            if (style.emoji != null && !style.emoji.isEmpty()) {
                text = style.emoji + " " + text;
            }
        }
        return text;
    }

    public static String toVtt(List<Word> words) {
        return toVtt(words, CaptionStyle.defaultStyle(), true);
    }

    public static String toVtt(List<Word> words, CaptionStyle style, boolean wordLevel) {
        StringBuilder out = new StringBuilder("WEBVTT\n\n");
        out.append("STYLE\n::cue(.hl) {\n  color: #").append(safeHex(style.highlightColor))
                .append(";\n  font-weight: bold;\n}\n");
        if (hasBackground(style)) {
            out.append("::cue(.box) {\n  background-color: ").append(cssBackground(style))
                    .append(";\n  border-radius: 6px;\n}\n");
        }
        out.append('\n');
        if (wordLevel) {
            for (Word word : words) {
                out.append(formatVttTime(word.start)).append(" --> ")
                        .append(formatVttTime(word.end)).append('\n');
                String cls = "hl" + (hasBackground(style) ? " box" : "");
                String line = "<c." + cls + ">" + escapeXml(word.text) + "</c>";
                if (style.emoji != null && !style.emoji.isEmpty()
                        && style.activeEffect != null && !"none".equals(style.activeEffect)) {
                    line = style.emoji + " " + line;
                }
                out.append(line).append("\n\n");
            }
        } else {
            for (Segment segment : groupIntoSegments(words, 7)) {
                out.append(formatVttTime(segment.start)).append(" --> ")
                        .append(formatVttTime(segment.end)).append('\n');
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < segment.words.size(); i++) {
                    if (i > 0) {
                        line.append(' ');
                    }
                    Word word = segment.words.get(i);
                    if (i == segment.words.size() - 1 && style.activeEffect != null
                            && !"none".equals(style.activeEffect)) {
                        line.append("<c.hl>").append(escapeXml(word.text)).append("</c.hl>");
                    } else {
                        line.append(escapeXml(word.text));
                    }
                }
                out.append(line).append("\n\n");
            }
        }
        return out.toString();
    }

    public static String toAss(List<Word> words) {
        return toAss(words, CaptionStyle.defaultStyle(), 1080, 1920);
    }

    public static String toAss(List<Word> words, CaptionStyle style) {
        return toAss(words, style, 1080, 1920);
    }

    /** Export animated ASS with real word events and override transforms. */
    public static String toAss(List<Word> words, CaptionStyle style, int width, int height) {
        if (style == null) {
            style = CaptionStyle.defaultStyle();
        }
        int playWidth = Math.max(16, width);
        int playHeight = Math.max(16, height);
        StringBuilder out = new StringBuilder();
        out.append("[Script Info]\n");
        out.append("Title: Adit captions\n");
        out.append("ScriptType: v4.00+\n");
        out.append("WrapStyle: 0\n");
        out.append("ScaledBorderAndShadow: yes\n");
        out.append("PlayResX: ").append(playWidth).append('\n');
        out.append("PlayResY: ").append(playHeight).append("\n\n");
        out.append("[V4+ Styles]\n");
        out.append("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\n");
        boolean colorEffect = isColorEffect(style.activeEffect);
        String primary = assColor(colorEffect ? style.highlightColor : style.textColor);
        String secondary = assColor(style.textColor);
        String back = assColor(style.bgColor, hasBackground(style) ? safeAlpha(style.bgAlpha) : "FF");
        int borderStyle = hasBackground(style) ? 3 : 1;
        int align = style.rtl || isRtl(joinWords(words)) ? 3 : 2;
        float fontSize = Math.max(18.0f, playHeight * 0.045f);
        out.append("Style: Default,Arial,").append(String.format(Locale.US, "%.1f", fontSize))
                .append(',').append(primary).append(',').append(secondary).append(',')
                .append(assColor(style.outlineColor)).append(',').append(back).append(',')
                .append(style.bold ? -1 : 0).append(",0,0,0,100,100,0,0,")
                .append(borderStyle).append(',').append(style.outline).append(',')
                .append(style.shadow).append(',').append(align).append(",40,40,60,1\n\n");
        out.append("[Events]\n");
        out.append("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n");
        for (Segment segment : groupIntoSegments(words, 8)) {
            appendSegmentAss(out, segment, style);
        }
        return out.toString();
    }

    private static void appendSegmentAss(StringBuilder out, Segment segment, CaptionStyle style) {
        if (segment.words.isEmpty()) {
            return;
        }
        String mode = style.highlightMode == null ? "each" : style.highlightMode;
        String effect = style.activeEffect == null ? "none" : style.activeEffect;
        if ("none".equals(mode) || "none".equals(effect)) {
            String text = renderAssLine(segment, style, -1, -1, false, 1, 0);
            out.append(dialogue(segment.start, segment.end, text, 1)).append('\n');
        } else if ("first".equals(mode) || "last".equals(mode)) {
            int target = "first".equals(mode) ? 0 : segment.words.size() - 1;
            int offset = (int) Math.max(0, Math.round((segment.words.get(target).start - segment.start) * 1000));
            String text = renderAssLine(segment, style, target, -1, false, 1, offset);
            if ("fade".equals(style.entrance)) {
                text = "{\\fad(120,120)}" + text;
            }
            out.append(dialogue(segment.start, segment.end, text, 1)).append('\n');
            if (hasAboveEmoji(style)) {
                out.append(dialogue(segment.start, segment.end, emojiOverlay(style, false), 2)).append('\n');
            }
        } else {
            for (int i = 0; i < segment.words.size(); i++) {
                double[] window = wordWindow(segment, i);
                int duration = Math.max(1, (int) Math.round((window[1] - window[0]) * 100));
                String text = renderAssLine(segment, style, i, i, true, duration, 0);
                out.append(dialogue(window[0], window[1], text, 1)).append('\n');
                if (hasAboveEmoji(style)) {
                    out.append(dialogue(window[0], window[1], emojiOverlay(style, true), 2)).append('\n');
                }
            }
        }
        if ("wave".equals(style.entrance)) {
            appendWaveform(out, segment, style);
        }
    }

    private static double[] wordWindow(Segment segment, int index) {
        Word word = segment.words.get(index);
        double start = word.start;
        double end = index + 1 < segment.words.size()
                ? segment.words.get(index + 1).start : segment.end;
        if (end <= start) {
            end = Math.max(word.end, start + 0.10);
        }
        return new double[]{start, end};
    }

    private static String renderAssLine(Segment segment, CaptionStyle style, int activeIndex,
                                        int currentIndex, boolean dynamic, int durationCs, int offsetMs) {
        List<String> rendered = new ArrayList<>();
        int activeRenderIndex = -1;
        for (int j = 0; j < segment.words.size(); j++) {
            if ("single".equals(style.highlightMode) && currentIndex >= 0 && j != currentIndex) {
                continue;
            }
            if ("typewriter".equals(style.entrance) && currentIndex >= 0 && j > currentIndex) {
                continue;
            }
            boolean active = activeIndex >= 0 && j == activeIndex;
            rendered.add(renderAssWord(style, segment.words.get(j), active, dynamic, durationCs, offsetMs));
            if (active) {
                activeRenderIndex = rendered.size() - 1;
            }
        }
        if ("typewriter".equals(style.entrance) && activeRenderIndex >= 0) {
            String cursor = "{\\r" + assColorTag(style.highlightColor, "1c") + "}|";
            rendered.set(activeRenderIndex, rendered.get(activeRenderIndex) + cursor);
        }
        if (rendered.isEmpty()) {
            return "";
        }
        if ("stacked".equals(style.layout)) {
            return join(rendered, "\\N");
        }
        if ("two_line".equals(style.layout) && rendered.size() > 1) {
            return rendered.get(0) + "\\N" + join(rendered.subList(1, rendered.size()), " ");
        }
        return join(rendered, " ");
    }

    private static String renderAssWord(CaptionStyle style, Word word, boolean active,
                                        boolean dynamic, int durationCs, int offsetMs) {
        String text = escapeAss(word.text);
        if (!active) {
            return "{\\r" + assColorTag(style.textColor, "1c") + baseTags(style) + "}" + text;
        }
        String tags = activeTags(style, durationCs, dynamic, offsetMs);
        if ("bracket".equals(style.activeEffect)) {
            text = "[" + text + "]";
        }
        if (style.emoji != null && !style.emoji.isEmpty()) {
            if ("before".equals(style.emojiPosition)) {
                text = style.emoji + " " + text;
            } else if ("after".equals(style.emojiPosition)) {
                text = text + " " + style.emoji;
            }
        }
        return tags + text;
    }

    private static String baseTags(CaptionStyle style) {
        StringBuilder tags = new StringBuilder();
        if ("blur".equals(style.entrance) || style.blurIn) {
            tags.append("\\blur6");
        }
        if (style.rotation != 0) {
            tags.append("\\frz").append(number(style.rotation));
        }
        return tags.toString();
    }

    private static String activeTags(CaptionStyle style, int durationCs, boolean dynamic, int offsetMs) {
        StringBuilder tags = new StringBuilder("{\\r");
        String effect = style.activeEffect == null ? "none" : style.activeEffect;
        if (dynamic && isColorEffect(effect)) {
            tags.append("\\kf").append(Math.max(1, durationCs));
        } else if ("box".equals(effect) || "pill".equals(effect) || "none".equals(effect)) {
            tags.append(assColorTag(style.textColor, "1c"));
        } else {
            tags.append(assColorTag(style.highlightColor, "1c"));
        }
        if ("box".equals(effect) || "pill".equals(effect)) {
            tags.append("\\bord").append(Math.max(4, style.outline + 4))
                    .append(assColorTag(style.highlightColor, "3c")).append("\\shad0");
        } else if ("underline".equals(effect)) {
            tags.append("\\u1");
        }
        if (style.glow || "glow".equals(effect)) {
            tags.append("\\bord").append(Math.max(2, style.outline + 1))
                    .append("\\shad").append(Math.max(2, style.shadow + 1))
                    .append(assColorTag(style.highlightColor, "3c"))
                    .append(assColorTag(style.highlightColor, "4c")).append("\\be1");
        }
        int t1 = Math.max(0, offsetMs);
        String entrance = style.entrance == null ? "none" : style.entrance;
        if ("pop".equals(entrance) || "wave".equals(entrance)) {
            tags.append("\\fscx70\\fscy70")
                    .append("\\t(").append(t1).append(',').append(t1 + 80)
                    .append(",\\fscx125\\fscy125)")
                    .append("\\t(").append(t1 + 80).append(',').append(t1 + 160)
                    .append(",\\fscx100\\fscy100)")
                    .append(assAlpha(255)).append("\\t(").append(t1).append(',').append(t1 + 80)
                    .append(',').append(assAlpha(0)).append(')');
        } else if ("rise".equals(entrance)) {
            if (style.rotation != 0) {
                tags.append("\\frz").append(number(style.rotation))
                        .append("\\t(").append(t1).append(',').append(t1 + 180).append(",\\frz0)");
            } else {
                tags.append("\\frz-6\\t(").append(t1).append(',').append(t1 + 160).append(",\\frz0)");
            }
            tags.append(assAlpha(255)).append("\\t(").append(t1).append(',').append(t1 + 160)
                    .append(',').append(assAlpha(0)).append(')');
        } else if ("fade".equals(entrance) || "typewriter".equals(entrance)) {
            int duration = "fade".equals(entrance) ? 120 : 100;
            tags.append(assAlpha(255)).append("\\t(").append(t1).append(',').append(t1 + duration)
                    .append(',').append(assAlpha(0)).append(')');
        } else if ("blur".equals(entrance) || style.blurIn) {
            tags.append("\\blur6\\t(").append(t1).append(',').append(t1 + 200).append(",\\blur0)");
        } else if (style.rotation != 0) {
            tags.append("\\frz").append(number(style.rotation))
                    .append("\\t(").append(t1).append(',').append(t1 + 180).append(",\\frz0)");
        }
        if (style.rotation != 0 && !"rise".equals(entrance)) {
            tags.append("\\frz").append(number(style.rotation))
                    .append("\\t(").append(t1).append(',').append(t1 + 180).append(",\\frz0)");
        }
        return tags.append('}').toString();
    }

    private static String emojiOverlay(CaptionStyle style, boolean dynamic) {
        StringBuilder tags = new StringBuilder("{\\pos(540,48)\\an8\\fad(80,80)");
        if (dynamic) {
            tags.append("\\fscx60\\fscy60\\t(0,100,\\fscx125\\fscy125)")
                    .append("\\t(100,200,\\fscx100\\fscy100)");
        }
        return tags.append('}').append(escapeAss(style.emoji)).toString();
    }

    private static void appendWaveform(StringBuilder out, Segment segment, CaptionStyle style) {
        int[] heights = {8, 14, 22, 12, 28, 18, 32, 20, 26, 14, 30, 18, 24, 12, 20, 10, 16};
        int durationMs = Math.max(100, (int) Math.round((segment.end - segment.start) * 1000));
        int half = Math.max(1, durationMs / 2);
        int startX = 540 - (heights.length * 8) / 2;
        for (int i = 0; i < heights.length; i++) {
            int height = heights[i];
            int x = startX + i * 8;
            int y = 1700 - height * 4;
            String tags = "{\\pos(" + x + "," + y + ")\\an7\\fs1\\p1\\1c"
                    + assColor(style.highlightColor) + "&\\bord0\\shad0\\fscx100\\fscy100"
                    + "\\t(0," + half + ",\\fscy180)\\t(" + half + "," + durationMs
                    + ",\\fscy100)" + "}";
            String drawing = "m 0 0 l 3 0 3 " + (height * 4) + " 0 " + (height * 4);
            out.append(dialogue(segment.start, segment.end, tags + drawing + "{\\p0}", 0)).append('\n');
        }
    }

    private static String dialogue(double start, double end, String text, int layer) {
        return "Dialogue: " + layer + "," + formatAssTime(start) + "," + formatAssTime(end)
                + ",Default,,0,0,0,," + text;
    }

    private static boolean hasAboveEmoji(CaptionStyle style) {
        return style.emoji != null && !style.emoji.isEmpty() && "above".equals(style.emojiPosition);
    }

    private static boolean isColorEffect(String effect) {
        return "color".equals(effect) || "emoji".equals(effect) || "glow".equals(effect)
                || "scale".equals(effect);
    }

    private static boolean hasBackground(CaptionStyle style) {
        return ("pill".equals(style.layout) || "bubble".equals(style.layout) || "box".equals(style.layout))
                && !"FF".equalsIgnoreCase(style.bgAlpha);
    }

    private static String cssBackground(CaptionStyle style) {
        int r = Integer.parseInt(safeHex(style.bgColor).substring(0, 2), 16);
        int g = Integer.parseInt(safeHex(style.bgColor).substring(2, 4), 16);
        int b = Integer.parseInt(safeHex(style.bgColor).substring(4, 6), 16);
        int alpha = 255 - Integer.parseInt(safeAlpha(style.bgAlpha), 16);
        return String.format(Locale.US, "rgba(%d, %d, %d, %.3f)", r, g, b, alpha / 255.0);
    }

    private static String safeHex(String value) {
        if (value == null) {
            return "FFFFFF";
        }
        String hex = value.replace("#", "").toUpperCase(Locale.US);
        return hex.matches("[0-9A-F]{6}") ? hex : "FFFFFF";
    }

    private static String safeAlpha(String value) {
        if (value == null || !value.matches("[0-9A-Fa-f]{2}")) {
            return "00";
        }
        return value.toUpperCase(Locale.US);
    }

    private static String assColor(String color) {
        return assColor(color, "00");
    }

    private static String assColor(String color, String alpha) {
        String hex = safeHex(color);
        return "&H" + safeAlpha(alpha) + hex.substring(4, 6) + hex.substring(2, 4) + hex.substring(0, 2);
    }

    private static String assColorTag(String color, String tag) {
        return "\\" + tag + assColor(color) + "&";
    }

    private static String assAlpha(int alpha) {
        return String.format(Locale.US, "\\alpha&H%02X&", Math.max(0, Math.min(255, alpha)));
    }

    private static String number(double value) {
        return String.format(Locale.US, "%s", value == Math.rint(value)
                ? Long.toString((long) value) : Double.toString(value));
    }

    private static String join(List<String> values, String separator) {
        StringBuilder out = new StringBuilder();
        for (String value : values) {
            if (out.length() > 0) {
                out.append(separator);
            }
            out.append(value);
        }
        return out.toString();
    }

    private static String joinWords(List<Word> words) {
        List<String> values = new ArrayList<>();
        for (Word word : words) {
            values.add(word.text);
        }
        return join(values, " ");
    }

    private static String escapeXml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String escapeAss(String value) {
        return value.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}");
    }

    public static String formatSrtTime(double seconds) {
        long totalMs = Math.max(0, Math.round(seconds * 1000));
        long hours = totalMs / 3600000;
        long minutes = (totalMs % 3600000) / 60000;
        long secs = (totalMs % 60000) / 1000;
        long ms = totalMs % 1000;
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, secs, ms);
    }

    public static String formatVttTime(double seconds) {
        return formatSrtTime(seconds).replace(',', '.');
    }

    public static String formatAssTime(double seconds) {
        long totalCs = Math.max(0, Math.round(seconds * 100));
        long hours = totalCs / 360000;
        long minutes = (totalCs % 360000) / 6000;
        long secs = (totalCs % 6000) / 100;
        long cs = totalCs % 100;
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, secs, cs);
    }
}
