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
}
