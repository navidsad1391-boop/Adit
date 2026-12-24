package com.adit.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Small, dependency-free caption engine used by the Android app.
 * Timings are estimated from text length until a real STT word-timestamp
 * provider is connected.
 */
public final class CaptionEngine {
    private CaptionEngine() {
    }

    public static final class Word {
        public final String text;
        public final double start;
        public final double end;

        public Word(String text, double start, double end) {
            this.text = text;
            this.start = start;
            this.end = end;
        }

        public double duration() {
            return Math.max(0.0, end - start);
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
        StringBuilder out = new StringBuilder();
        int index = 1;
        for (Word word : words) {
            out.append(index++).append('\n');
            out.append(formatSrtTime(word.start)).append(" --> ")
                    .append(formatSrtTime(word.end)).append('\n');
            out.append("<font color=\"#FFD400\"><b>")
                    .append(escapeXml(word.text)).append("</b></font>\n\n");
        }
        return out.toString();
    }

    public static String toVtt(List<Word> words) {
        StringBuilder out = new StringBuilder("WEBVTT\n\n");
        out.append("STYLE\n::cue(.hl) { color: #FFD400; font-weight: bold; }\n\n");
        for (Word word : words) {
            out.append(formatVttTime(word.start)).append(" --> ")
                    .append(formatVttTime(word.end)).append('\n');
            out.append("<c.hl>").append(escapeXml(word.text)).append("</c.hl>\n\n");
        }
        return out.toString();
    }

    public static String toAss(List<Word> words) {
        StringBuilder out = new StringBuilder();
        out.append("[Script Info]\n");
        out.append("Title: Adit captions\n");
        out.append("ScriptType: v4.00+\n");
        out.append("WrapStyle: 0\n");
        out.append("ScaledBorderAndShadow: yes\n");
        out.append("PlayResX: 1080\nPlayResY: 1920\n\n");
        out.append("[V4+ Styles]\n");
        out.append("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\n");
        out.append("Style: Default,Arial,64,&H0000D4FF,&H00FFFFFF,&H00000000,&H80000000,-1,0,0,0,100,100,0,0,1,3,2,2,2,40,40,60,1\n\n");
        out.append("[Events]\n");
        out.append("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n");

        boolean rtl = !words.isEmpty() && isRtl(joinWords(words));
        String reset = rtl ? "\\r\\an3" : "\\r";
        for (int from = 0; from < words.size(); from += 4) {
            int to = Math.min(words.size(), from + 4);
            List<Word> segment = words.subList(from, to);
            for (int active = 0; active < segment.size(); active++) {
                Word word = segment.get(active);
                double end = active + 1 < segment.size()
                        ? segment.get(active + 1).start : segment.get(segment.size() - 1).end;
                if (end <= word.start) {
                    end = word.start + 0.10;
                }
                int durationCs = Math.max(1, (int) Math.round((end - word.start) * 100));
                StringBuilder text = new StringBuilder();
                for (int j = 0; j < segment.size(); j++) {
                    Word item = segment.get(j);
                    if (j == active) {
                        text.append('{').append(reset)
                                .append("\\kf").append(durationCs)
                                .append("\\fscx70\\fscy70")
                                .append("\\t(0,80,\\fscx125\\fscy125)")
                                .append("\\t(80,160,\\fscx100\\fscy100)")
                                .append('}').append(escapeAss(item.text));
                    } else {
                        text.append('{').append(reset)
                                .append("\\1c&H00FFFFFF&}")
                                .append(escapeAss(item.text));
                    }
                    if (j + 1 < segment.size()) {
                        text.append(' ');
                    }
                }
                out.append("Dialogue: 0,").append(formatAssTime(word.start))
                        .append(',').append(formatAssTime(end))
                        .append(",Default,,0,0,0,,").append(text).append('\n');
            }
        }
        return out.toString();
    }

    private static String joinWords(List<Word> words) {
        StringBuilder text = new StringBuilder();
        for (Word word : words) {
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(word.text);
        }
        return text.toString();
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
