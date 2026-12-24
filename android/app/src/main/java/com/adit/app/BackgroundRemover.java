package com.adit.app;

import android.graphics.Bitmap;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;

/** On-device subject/background segmentation through Google Play services ML Kit. */
public final class BackgroundRemover {
    private BackgroundRemover() {
    }

    public interface Callback {
        void onSuccess(Bitmap foreground);

        void onError(String message);
    }

    /** Remove the background from people, pets or prominent objects in a still image. */
    public static void removeBackground(Bitmap source, Callback callback) {
        if (source == null) {
            callback.onError("اول یک تصویر انتخاب کنید");
            return;
        }
        final SubjectSegmenter segmenter;
        try {
            SubjectSegmenterOptions options = new SubjectSegmenterOptions.Builder()
                    .enableForegroundBitmap()
                    .build();
            segmenter = SubjectSegmentation.getClient(options);
            InputImage image = InputImage.fromBitmap(source, 0);
            segmenter.process(image)
                    .addOnSuccessListener(result -> {
                        try {
                            Bitmap foreground = result.getForegroundBitmap();
                            if (foreground == null) {
                                callback.onError("سوژه‌ای در تصویر پیدا نشد");
                            } else {
                                callback.onSuccess(foreground);
                            }
                        } finally {
                            segmenter.close();
                        }
                    })
                    .addOnFailureListener(error -> {
                        segmenter.close();
                        String message = error.getMessage();
                        callback.onError(message == null ? "ML Kit segmentation failed" : message);
                    });
        } catch (Exception error) {
            String message = error.getMessage();
            callback.onError(message == null ? "ML Kit is unavailable" : message);
        }
    }
}
