package com.adit.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Offline speech-to-text with real per-word start/end timestamps from Vosk. */
public final class VoskTranscriber {
    private VoskTranscriber() {
    }

    public interface Callback {
        void onStatus(String message);

        void onSuccess(List<CaptionEngine.Word> words);

        void onError(String message);
    }

    /** Run media decoding, model preparation and recognition off the UI thread. */
    public static void transcribe(Context context, String mediaPath, String languageId,
                                  Callback callback) {
        Context application = context.getApplicationContext();
        Thread worker = new Thread(() -> {
            File pcm = null;
            try {
                VoskModelManager.Language language = VoskModelManager.language(languageId);
                callback.onStatus("آماده‌سازی مدل تشخیص گفتار " + language.label);
                File modelDirectory = VoskModelManager.ensureReady(application, language,
                        message -> callback.onStatus(message));
                pcm = File.createTempFile("adit-stt-", ".pcm", application.getCacheDir());
                callback.onStatus("در حال استخراج صدا…");
                FFmpegEngine.extractPcmSync(mediaPath, pcm.getAbsolutePath());
                callback.onStatus("در حال رونویسی و تایمینگ کلمه‌به‌کلمه…");
                List<CaptionEngine.Word> words = recognize(modelDirectory, pcm);
                if (words.isEmpty()) {
                    throw new IOException("No speech words were recognized; try clearer audio");
                }
                callback.onSuccess(words);
            } catch (Exception error) {
                String message = error.getMessage();
                callback.onError(message == null || message.trim().isEmpty()
                        ? "Speech recognition failed" : message);
            } finally {
                if (pcm != null && pcm.exists()) {
                    pcm.delete();
                }
            }
        }, "adit-vosk-transcriber");
        worker.start();
    }

    private static List<CaptionEngine.Word> recognize(File modelDirectory, File pcm)
            throws IOException {
        List<CaptionEngine.Word> words = new ArrayList<>();
        try (Model model = new Model(modelDirectory.getAbsolutePath());
             Recognizer recognizer = new Recognizer(model, 16000.0f);
             InputStream input = new FileInputStream(pcm)) {
            recognizer.setWords(true);
            byte[] buffer = new byte[8000];
            int count;
            while ((count = input.read(buffer)) >= 0) {
                if (count == 0) {
                    continue;
                }
                if (recognizer.acceptWaveForm(buffer, count)) {
                    parseWords(recognizer.getResult(), words);
                }
            }
            parseWords(recognizer.getFinalResult(), words);
        }
        Collections.sort(words, new Comparator<CaptionEngine.Word>() {
            @Override
            public int compare(CaptionEngine.Word first, CaptionEngine.Word second) {
                return Double.compare(first.start, second.start);
            }
        });
        return words;
    }

    private static void parseWords(String json, List<CaptionEngine.Word> destination)
            throws IOException {
        if (json == null || json.trim().isEmpty()) {
            return;
        }
        try {
            JSONObject object = new JSONObject(json);
            JSONArray result = object.optJSONArray("result");
            if (result == null) {
                return;
            }
            for (int i = 0; i < result.length(); i++) {
                JSONObject item = result.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                String word = item.optString("word", "").trim();
                double start = item.optDouble("start", -1);
                double end = item.optDouble("end", -1);
                if (word.isEmpty() || "[unk]".equals(word) || start < 0 || end < 0) {
                    continue;
                }
                destination.add(new CaptionEngine.Word(word, start, end));
            }
        } catch (Exception error) {
            throw new IOException("Could not read Vosk word timestamps", error);
        }
    }
}
