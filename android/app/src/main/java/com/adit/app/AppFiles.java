package com.adit.app;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** File import, private output, MediaStore and FileProvider sharing helpers. */
public final class AppFiles {
    private AppFiles() {
    }

    public static File copyUriToCache(Context context, Uri uri, String prefix) throws IOException {
        String name = displayName(context, uri);
        String extension = extension(name, context.getContentResolver().getType(uri));
        File directory = new File(context.getCacheDir(), "imports");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create import directory");
        }
        File output = File.createTempFile(prefix + "-", extension, directory);
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) {
                throw new IOException("Unable to open selected file");
            }
            try (OutputStream stream = new FileOutputStream(output)) {
                copy(input, stream);
            }
        } catch (IOException error) {
            output.delete();
            throw error;
        }
        return output;
    }

    public static File writeCacheFile(Context context, String directoryName, String name,
                                      byte[] bytes) throws IOException {
        File directory = new File(context.getCacheDir(), directoryName);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create output directory");
        }
        File output = new File(directory, name);
        try (OutputStream stream = new FileOutputStream(output)) {
            stream.write(bytes);
        }
        return output;
    }

    public static File writeTextCache(Context context, String directoryName, String name,
                                      String value) throws IOException {
        return writeCacheFile(context, directoryName, name, value.getBytes(StandardCharsets.UTF_8));
    }

    public static String saveToMediaStore(Context context, File source, String mimeType)
            throws IOException {
        String name = source.getName();
        if (Build.VERSION.SDK_INT >= 29) {
            boolean image = mimeType != null && mimeType.startsWith("image/");
            boolean video = mimeType != null && mimeType.startsWith("video/");
            Uri collection = image ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    : video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    : MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            String relative = image ? Environment.DIRECTORY_PICTURES + "/Adit"
                    : video ? Environment.DIRECTORY_MOVIES + "/Adit"
                    : Environment.DIRECTORY_DOWNLOADS + "/Adit";
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType == null
                    ? "application/octet-stream" : mimeType);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, relative);
            Uri uri = context.getContentResolver().insert(collection, values);
            if (uri == null) {
                throw new IOException("Storage unavailable");
            }
            try (InputStream input = new FileInputStream(source);
                 OutputStream output = context.getContentResolver().openOutputStream(uri)) {
                if (output == null) {
                    throw new IOException("Could not open output");
                }
                copy(input, output);
            } catch (IOException error) {
                context.getContentResolver().delete(uri, null, null);
                throw error;
            }
            return relative + "/" + name;
        }
        String type = mimeType != null && mimeType.startsWith("image/")
                ? Environment.DIRECTORY_PICTURES : mimeType != null && mimeType.startsWith("video/")
                ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_DOWNLOADS;
        File external = context.getExternalFilesDir(type);
        if (external == null) {
            external = context.getFilesDir();
        }
        File directory = new File(external, "Adit");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create output directory");
        }
        File destination = new File(directory, name);
        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(destination)) {
            copy(input, output);
        }
        return destination.getAbsolutePath();
    }

    public static void share(Context context, File file, String mimeType) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(mimeType == null ? "application/octet-stream" : mimeType);
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری خروجی Adit")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    public static String displayName(Context context, Uri uri) {
        String name = null;
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                name = cursor.getString(0);
            }
        } catch (Exception ignored) {
            // Some document providers do not implement the display-name column.
        }
        if (name == null || name.trim().isEmpty()) {
            String path = uri.getPath();
            name = path == null ? "media" : new File(path).getName();
        }
        return name.replaceAll("[^a-zA-Z0-9._()\\- ]", "_");
    }

    private static String extension(String name, String mimeType) {
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot + 1 < name.length()) {
            return name.substring(dot);
        }
        if (mimeType != null) {
            String mimeExtension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
            if (mimeExtension != null) {
                return "." + mimeExtension;
            }
        }
        return ".media";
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
}
