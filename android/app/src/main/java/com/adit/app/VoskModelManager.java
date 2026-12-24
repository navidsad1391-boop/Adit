package com.adit.app;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Downloads and safely installs the optional offline Vosk language models. */
public final class VoskModelManager {
    private VoskModelManager() {
    }

    public static final class Language {
        public final String id;
        public final String label;
        public final String modelId;
        public final String url;
        public final long maxBytes;
        public final String sizeLabel;

        Language(String id, String label, String modelId, String url, long maxBytes,
                 String sizeLabel) {
            this.id = id;
            this.label = label;
            this.modelId = modelId;
            this.url = url;
            this.maxBytes = maxBytes;
            this.sizeLabel = sizeLabel;
        }
    }

    public interface ProgressListener {
        void onProgress(String message);
    }

    public static List<Language> languages() {
        List<Language> result = new ArrayList<>();
        result.add(new Language("fa", "فارسی", "vosk-model-small-fa-0.4",
                "https://alphacephei.com/vosk/models/vosk-model-small-fa-0.4.zip",
                100L * 1024 * 1024, "حدود ۴۷ مگابایت"));
        result.add(new Language("en", "English", "vosk-model-small-en-us-0.15",
                "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
                100L * 1024 * 1024, "حدود ۴۰ مگابایت"));
        result.add(new Language("ar", "العربية", "vosk-model-ar-mgb2-0.4",
                "https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip",
                400L * 1024 * 1024, "حدود ۳۱۸ مگابایت"));
        return result;
    }

    public static Language language(String id) {
        for (Language language : languages()) {
            if (language.id.equals(id)) {
                return language;
            }
        }
        return languages().get(0);
    }

    public static File modelDirectory(Context context, Language language) {
        return new File(new File(context.getFilesDir(), "vosk-models"), language.modelId);
    }

    public static boolean isReady(Context context, Language language) {
        return new File(modelDirectory(context, language), "am/final.mdl").isFile();
    }

    /**
     * Blocking model preparation. Call from a worker thread. Downloads are
     * size-capped and extracted with a canonical-path zip-slip check.
     */
    public static File ensureReady(Context context, Language language,
                                   ProgressListener listener) throws IOException {
        File destination = modelDirectory(context, language);
        if (new File(destination, "am/final.mdl").isFile()) {
            return destination;
        }
        File root = new File(context.getFilesDir(), "vosk-models");
        if (!root.exists() && !root.mkdirs()) {
            throw new IOException("Could not create model directory");
        }
        File zip = new File(root, language.modelId + ".zip.download");
        File temporary = new File(root, language.modelId + ".extracting");
        deleteRecursively(temporary);
        if (!temporary.mkdirs()) {
            throw new IOException("Could not create temporary model directory");
        }
        try {
            if (listener != null) {
                listener.onProgress("در حال دانلود مدل " + language.label + " (" + language.sizeLabel + ")");
            }
            download(language.url, zip, language.maxBytes, listener);
            if (listener != null) {
                listener.onProgress("در حال آماده‌سازی مدل آفلاین…");
            }
            unzipSafely(zip, temporary);
            File modelRoot = findModelRoot(temporary, 0);
            if (modelRoot == null) {
                throw new IOException("The downloaded archive is not a Vosk model");
            }
            deleteRecursively(destination);
            if (!modelRoot.renameTo(destination)) {
                copyDirectory(modelRoot, destination);
            }
            deleteRecursively(temporary);
            if (zip.exists() && !zip.delete()) {
                zip.deleteOnExit();
            }
            if (!new File(destination, "am/final.mdl").isFile()) {
                throw new IOException("Model installation is incomplete");
            }
            return destination;
        } finally {
            if (zip.exists()) {
                zip.delete();
            }
            if (temporary.exists()) {
                deleteRecursively(temporary);
            }
        }
    }

    private static void download(String address, File destination, long maxBytes,
                                 ProgressListener listener) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(60000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("Accept", "application/zip,application/octet-stream");
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException("Model download returned HTTP " + status);
            }
            long total = 0;
            try (InputStream input = connection.getInputStream();
                 OutputStream output = new FileOutputStream(destination)) {
                byte[] buffer = new byte[32 * 1024];
                int count;
                while ((count = input.read(buffer)) >= 0) {
                    if (count == 0) {
                        continue;
                    }
                    total += count;
                    if (total > maxBytes) {
                        throw new IOException("Model download exceeds the safety size limit");
                    }
                    output.write(buffer, 0, count);
                    if (listener != null && total % (4 * 1024 * 1024) < count) {
                        listener.onProgress(String.format("دانلود مدل: %.1f مگابایت", total / 1048576.0));
                    }
                }
            }
            if (total < 1024) {
                throw new IOException("Model download is empty or incomplete");
            }
        } finally {
            connection.disconnect();
        }
    }

    private static void unzipSafely(File zip, File destination) throws IOException {
        String destinationPath = destination.getCanonicalPath() + File.separator;
        try (ZipInputStream input = new ZipInputStream(new FileInputStream(zip))) {
            ZipEntry entry;
            byte[] buffer = new byte[32 * 1024];
            while ((entry = input.getNextEntry()) != null) {
                File output = new File(destination, entry.getName());
                if (!output.getCanonicalPath().startsWith(destinationPath)) {
                    throw new IOException("Unsafe path in model archive");
                }
                if (entry.isDirectory()) {
                    if (!output.exists() && !output.mkdirs()) {
                        throw new IOException("Could not create model directory");
                    }
                } else {
                    File parent = output.getParentFile();
                    if (parent != null && !parent.exists() && !parent.mkdirs()) {
                        throw new IOException("Could not create model directory");
                    }
                    try (OutputStream stream = new FileOutputStream(output)) {
                        int count;
                        while ((count = input.read(buffer)) >= 0) {
                            if (count > 0) {
                                stream.write(buffer, 0, count);
                            }
                        }
                    }
                }
                input.closeEntry();
            }
        }
    }

    private static File findModelRoot(File directory, int depth) {
        if (depth > 5) {
            return null;
        }
        if (new File(directory, "am/final.mdl").isFile()) {
            return directory;
        }
        File[] children = directory.listFiles();
        if (children == null) {
            return null;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                File found = findModelRoot(child, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void copyDirectory(File source, File destination) throws IOException {
        if (!destination.exists() && !destination.mkdirs()) {
            throw new IOException("Could not create model directory");
        }
        File[] children = source.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File target = new File(destination, child.getName());
            if (child.isDirectory()) {
                copyDirectory(child, target);
            } else {
                try (InputStream input = new FileInputStream(child);
                     OutputStream output = new FileOutputStream(target)) {
                    copy(input, output);
                }
            }
        }
    }

    private static void copy(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[32 * 1024];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            if (count > 0) {
                output.write(buffer, 0, count);
            }
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
