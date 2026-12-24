package com.adit.app;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CaptionEngineTest {
    @Test
    public void estimatesPersianWords() {
        List<CaptionEngine.Word> words = CaptionEngine.estimate("همین الان این");
        assertEquals(3, words.size());
        assertEquals("همین", words.get(0).text);
        assertTrue(words.get(0).end > words.get(0).start);
        assertTrue(CaptionEngine.isRtl("همین الان این"));
    }

    @Test
    public void exportsAllSubtitleFormats() {
        List<CaptionEngine.Word> words = CaptionEngine.estimate("hello world");
        assertTrue(CaptionEngine.toSrt(words).contains("00:00:00,000 -->"));
        assertTrue(CaptionEngine.toVtt(words).startsWith("WEBVTT"));
        String ass = CaptionEngine.toAss(words);
        assertTrue(ass.contains("[Events]"));
        assertTrue(ass.contains("\\kf"));
        assertTrue(ass.contains("\\fscx125"));
    }

    @Test
    public void formatsTimesWithCarry() {
        assertEquals("00:00:01,000", CaptionEngine.formatSrtTime(1.0));
        assertEquals("0:00:01.00", CaptionEngine.formatAssTime(1.0));
    }

    @Test
    public void includesCompleteNativeStyleCatalog() {
        assertEquals(41, CaptionStyle.all().size());
        CaptionStyle rtl = CaptionStyle.get("rtl-glow");
        assertTrue(rtl.rtl);
        assertTrue(rtl.glow);
        String ass = CaptionEngine.toAss(CaptionEngine.estimate("سلام دنیا"), rtl);
        assertTrue(!ass.contains("\\blur"));
        assertTrue(ass.contains("\\kf") || ass.contains("\\frz"));
        assertTrue(ass.contains("PlayResX: 1080"));
    }

    @Test
    public void publishKitAdaptsPlatformLengthAndTags() {
        String source = "یک ایده کاربردی برای تولید محتوا و رشد پیج";
        String instagram = PublishKit.create(source, "instagram");
        String x = PublishKit.create(source, "x");
        assertTrue(instagram.contains("#"));
        assertTrue(x.length() <= 280);
        assertTrue(PublishKit.hashtags(source, 3).split(" ").length <= 3);
    }
}
