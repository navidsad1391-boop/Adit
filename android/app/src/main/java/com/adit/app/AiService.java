package com.adit.app;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Small HTTPS client for the keyless Pollinations Classic AI endpoints. */
public final class AiService {
    private AiService() {
    }

    public interface TextCallback {
        void onSuccess(String text);

        void onError(String message);
    }

    public interface ImageCallback {
        void onSuccess(File image);

        void onError(String message);
    }

    /** Generate a text response. The user explicitly initiates this network call. */
    public static void generateText(String prompt, TextCallback callback) {
        new Thread(() -> {
            try {
                callback.onSuccess(requestText(prompt));
            } catch (Exception error) {
                callback.onError(message(error));
            }
        }, "adit-ai-text").start();
    }

    /** Generate and download an image; no API key is embedded in the URL. */
    public static void generateImage(Context context, String prompt, int width, int height,
                                     ImageCallback callback) {
        new Thread(() -> {
            File output = null;
            try {
                int safeWidth = Math.max(256, Math.min(1024, width));
                int safeHeight = Math.max(256, Math.min(1024, height));
                String encoded = URLEncoder.encode(prompt, "UTF-8").replace("+", "%20");
                String address = "https://image.pollinations.ai/prompt/" + encoded
                        + "?width=" + safeWidth + "&height=" + safeHeight
                        + "&safe=true&seed=" + System.currentTimeMillis();
                HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(120000);
                connection.setInstanceFollowRedirects(true);
                try {
                    int status = connection.getResponseCode();
                    if (status < 200 || status >= 300) {
                        throw new IOException(httpError(connection, status));
                    }
                    String type = connection.getContentType();
                    if (type != null && !type.toLowerCase().contains("image")
                            && !type.toLowerCase().contains("octet-stream")) {
                        throw new IOException("AI service returned a non-image response");
                    }
                    output = File.createTempFile("adit-ai-", ".jpg", context.getCacheDir());
                    long total = 0;
                    try (InputStream input = connection.getInputStream();
                         OutputStream stream = new FileOutputStream(output)) {
                        byte[] buffer = new byte[32 * 1024];
                        int count;
                        while ((count = input.read(buffer)) >= 0) {
                            if (count == 0) {
                                continue;
                            }
                            total += count;
                            if (total > 20 * 1024 * 1024) {
                                throw new IOException("AI image is too large");
                            }
                            stream.write(buffer, 0, count);
                        }
                    }
                    if (total < 1024) {
                        throw new IOException("AI image response was empty");
                    }
                } finally {
                    connection.disconnect();
                }
                callback.onSuccess(output);
            } catch (Exception error) {
                if (output != null) {
                    output.delete();
                }
                callback.onError(message(error));
            }
        }, "adit-ai-image").start();
    }

    private static String requestText(String prompt) throws IOException {
        String body = "{\"messages\":["
                + "{\"role\":\"system\",\"content\":" + jsonString(
                "You are a helpful Persian/English social media editor. Return only the requested content.") + "},"
                + "{\"role\":\"user\",\"content\":" + jsonString(prompt) + "}]}";
        HttpURLConnection connection = (HttpURLConnection) new URL("https://text.pollinations.ai/")
                .openConnection();
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(120000);
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        connection.setRequestProperty("Accept", "text/plain");
        try {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(bytes);
            }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException(httpError(connection, status));
            }
            String result;
            try (InputStream input = connection.getInputStream()) {
                result = new String(readAll(input), StandardCharsets.UTF_8).trim();
            }
            if (result.isEmpty()) {
                throw new IOException("AI service returned an empty response");
            }
            return result;
        } finally {
            connection.disconnect();
        }
    }

    private static String httpError(HttpURLConnection connection, int status) throws IOException {
        String detail = "";
        InputStream stream = connection.getErrorStream();
        if (stream != null) {
            try {
                detail = new String(readAll(stream), StandardCharsets.UTF_8).trim();
            } finally {
                stream.close();
            }
        }
        String retry = connection.getHeaderField("Retry-After");
        String message = "AI service HTTP " + status;
        if (retry != null) {
            message += "; retry after " + retry + " seconds";
        }
        if (!detail.isEmpty()) {
            message += ": " + detail;
        }
        return message;
    }

    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[16 * 1024];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            if (count > 0) {
                output.write(buffer, 0, count);
            }
            if (output.size() > 2 * 1024 * 1024) {
                throw new IOException("AI response is too large");
            }
        }
        return output.toByteArray();
    }

    private static String jsonString(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '"':
                    out.append("\\\"");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.append('"').toString();
    }

    private static String message(Exception error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty() ? error.toString() : message;
    }
}
