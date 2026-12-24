package com.adit.app;

import com.arthenica.ffmpegkit.FFmpegKit;
import com.arthenica.ffmpegkit.FFmpegSession;
import com.arthenica.ffmpegkit.FFmpegSessionCompleteCallback;
import com.arthenica.ffmpegkit.ReturnCode;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * On-device FFmpeg commands used by the native video tools.
 * Every method runs asynchronously except {@link #executeSync(String)}, which
 * is intended for a worker thread (for example Vosk audio preparation).
 */
public final class FFmpegEngine {
    private FFmpegEngine() {
    }

    public interface Callback {
        void onSuccess(File output);

        void onError(String message);
    }

    public static void trim(String input, String output, double startSeconds,
                            double endSeconds, Callback callback) {
        double duration = Math.max(0.1, endSeconds - startSeconds);
        String command = String.format(Locale.US,
                "-y -ss %.3f -i %s -t %.3f -c:v libopenh264 -c:a aac -pix_fmt yuv420p %s",
                Math.max(0, startSeconds), quote(input), duration, quote(output));
        execute(command, new File(output), callback);
    }

    public static void colorCorrect(String input, String output, float brightness,
                                    float contrast, float saturation, float warmth,
                                    Callback callback) {
        float eqBrightness = (brightness - 1.0f) * 0.5f;
        float warm = warmth * 0.25f;
        String filter = String.format(Locale.US,
                "eq=brightness=%.3f:contrast=%.3f:saturation=%.3f,"
                        + "colorbalance=rs=%.3f:gs=0:bs=%.3f",
                eqBrightness, contrast, saturation, warm, -warm);
        String command = "-y -i " + quote(input) + " -vf " + filterQuote(filter)
                + " -c:a copy -c:v libopenh264 -pix_fmt yuv420p " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Natural, Enhanced or Creative auto-color look. */
    public static void autoColor(String input, String output, String look, Callback callback) {
        float brightness = 1.0f;
        float contrast = 1.0f;
        float saturation = 1.0f;
        float warmth = 0.0f;
        if ("enhanced".equalsIgnoreCase(look)) {
            brightness = 1.08f;
            contrast = 1.12f;
            saturation = 1.18f;
        } else if ("creative".equalsIgnoreCase(look)) {
            brightness = 1.04f;
            contrast = 1.08f;
            saturation = 1.35f;
            warmth = 0.22f;
        }
        colorCorrect(input, output, brightness, contrast, saturation, warmth, callback);
    }

    public static void cleanVoice(String input, String output, Callback callback) {
        String filter = "highpass=f=80,lowpass=f=12000,afftdn=nr=12:nf=-25";
        String command = "-y -i " + quote(input) + " -af " + quote(filter)
                + " -c:v copy -c:a aac " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Remove long silence from the audio track; video is copied unchanged. */
    public static void removeSilenceAudio(String input, String output, Callback callback) {
        removeSilenceAudio(input, output, 0.4, callback);
    }

    public static void removeSilenceAudio(String input, String output, double thresholdSeconds,
                                          Callback callback) {
        double duration = Math.max(0.15, thresholdSeconds);
        String filter = String.format(Locale.US,
                "silenceremove=start_periods=1:start_duration=%.2f:start_threshold=-45dB:"
                        + "stop_periods=-1:stop_duration=%.2f:stop_threshold=-45dB",
                duration, duration);
        String command = "-y -i " + quote(input) + " -af " + quote(filter)
                + " -c:v copy -c:a aac -shortest " + quote(output);
        execute(command, new File(output), callback);
    }

    public static void burnAss(String input, String ass, String output, Callback callback) {
        burnAss(input, ass, output, 0, 0, 0, callback);
    }

    /** Burn styled ASS captions and optionally scale/pad to an export size. */
    public static void burnAss(String input, String ass, String output, int width, int height,
                               int fps, Callback callback) {
        StringBuilder filters = new StringBuilder();
        if (width > 0 && height > 0) {
            filters.append("scale=").append(width).append(':').append(height)
                    .append(":force_original_aspect_ratio=decrease,pad=").append(width)
                    .append(':').append(height).append(":(ow-iw)/2:(oh-ih)/2:black,setsar=1");
            if (fps > 0) {
                filters.append(",fps=").append(fps);
            }
            filters.append(',');
        }
        filters.append("ass=").append(quoteFilterPath(ass));
        String command = "-y -i " + quote(input) + " -vf " + filterQuote(filters.toString())
                + " -c:a copy -c:v libopenh264 -pix_fmt yuv420p "
                + (fps > 0 ? "-r " + fps + " " : "") + quote(output);
        execute(command, new File(output), callback);
    }

    /** Render a video with optional ASS and a chosen resolution/frame rate. */
    public static void render(String input, String output, String ass, int width, int height,
                              int fps, Callback callback) {
        if (ass != null && !ass.trim().isEmpty()) {
            burnAss(input, ass, output, width, height, fps, callback);
            return;
        }
        StringBuilder filters = new StringBuilder();
        if (width > 0 && height > 0) {
            filters.append("scale=").append(width).append(':').append(height)
                    .append(":force_original_aspect_ratio=decrease,pad=").append(width)
                    .append(':').append(height).append(":(ow-iw)/2:(oh-ih)/2:black,setsar=1");
        }
        if (fps > 0) {
            if (filters.length() > 0) {
                filters.append(',');
            }
            filters.append("fps=").append(fps);
        }
        String command = "-y -i " + quote(input);
        if (filters.length() > 0) {
            command += " -vf " + filterQuote(filters.toString());
        }
        command += " -c:a copy -c:v libopenh264 -pix_fmt yuv420p "
                + (fps > 0 ? "-r " + fps + " " : "") + quote(output);
        execute(command, new File(output), callback);
    }

    /** Turn a rendered cover PNG into a short motion video. */
    public static void createMotionVideo(String image, String output, int width, int height,
                                         int motionType, Callback callback) {
        String size = width + "x" + height;
        String base = "scale=" + width + ":" + height
                + ":force_original_aspect_ratio=increase,crop=" + width + ":" + height;
        String filter;
        if (motionType == 2) {
            filter = base + ",fade=t=in:st=0:d=0.8,fade=t=out:st=2.2:d=0.8";
        } else if (motionType == 3) {
            filter = base + ",zoompan=z='1.0+0.05*sin(2*PI*on/90)'"
                    + ":x='iw/2-(iw/zoom/2)+10*sin(on/10)'"
                    + ":y='ih/2-(ih/zoom/2)':d=1:s=" + size + ":fps=30";
        } else {
            filter = base + ",zoompan=z='min(zoom+0.001,1.18)':d=1:s=" + size
                    + ":fps=30,fade=t=in:st=0:d=0.25";
        }
        String command = "-y -loop 1 -framerate 30 -i " + quote(image) + " -vf " + filterQuote(filter)
                + " -t 3 -r 30 -c:v libopenh264 -pix_fmt yuv420p -an " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Split a clip into two accurately re-encoded files. */
    public static void split(String input, String firstOutput, String secondOutput,
                             double atSeconds, Callback callback) {
        File first = new File(firstOutput);
        File second = new File(secondOutput);
        String firstCommand = String.format(Locale.US,
                "-y -i %s -t %.3f -c:v libopenh264 -c:a aac -pix_fmt yuv420p %s",
                quote(input), Math.max(0.1, atSeconds), quote(firstOutput));
        String secondCommand = String.format(Locale.US,
                "-y -ss %.3f -i %s -c:v libopenh264 -c:a aac -pix_fmt yuv420p %s",
                Math.max(0, atSeconds), quote(input), quote(secondOutput));
        execute(firstCommand, first, new Callback() {
            @Override
            public void onSuccess(File output) {
                execute(secondCommand, second, callback);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    /** Concatenate clips with matching video/audio streams. */
    public static void concat(List<String> inputs, String output, Callback callback) {
        if (inputs == null || inputs.isEmpty()) {
            callback.onError("No clips selected");
            return;
        }
        StringBuilder command = new StringBuilder("-y");
        StringBuilder filter = new StringBuilder();
        for (int i = 0; i < inputs.size(); i++) {
            command.append(" -i ").append(quote(inputs.get(i)));
            filter.append('[').append(i).append(":v][").append(i).append(":a]");
        }
        filter.append("concat=n=").append(inputs.size()).append(":v=1:a=1[v][a]");
        command.append(" -filter_complex ").append(filterQuote(filter.toString()))
                .append(" -map [v] -map [a] -c:v libopenh264 -c:a aac -pix_fmt yuv420p ")
                .append(quote(output));
        execute(command.toString(), new File(output), callback);
    }

    /** Add or replace the audio track, trimming to the shorter stream. */
    public static void addAudio(String video, String audio, String output, Callback callback) {
        String command = "-y -i " + quote(video) + " -i " + quote(audio)
                + " -map 0:v:0 -map 1:a:0 -c:v copy -c:a aac -shortest " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Crop a clip to a rectangular region (x/y are pixels). */
    public static void crop(String input, String output, int width, int height,
                            int x, int y, Callback callback) {
        String filter = String.format(Locale.US, "crop=%d:%d:%d:%d,setsar=1", width, height, x, y);
        String command = "-y -i " + quote(input) + " -vf " + filterQuote(filter)
                + " -c:a copy -c:v libopenh264 -pix_fmt yuv420p " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Fit the whole picture over a blurred, full-frame version of itself. */
    public static void blurredBackground(String input, String output, int width, int height,
                                         Callback callback) {
        String filter = "[0:v]split=2[bgin][fgin];"
                + "[bgin]scale=" + width + ":" + height
                + ":force_original_aspect_ratio=increase,crop=" + width + ":" + height
                + ",gblur=sigma=28[bg];"
                + "[fgin]scale=" + width + ":" + height
                + ":force_original_aspect_ratio=decrease,setsar=1[fg];"
                + "[bg][fg]overlay=(W-w)/2:(H-h)/2[v]";
        String command = "-y -i " + quote(input) + " -filter_complex " + filterQuote(filter)
                + " -map [v] -map 0:a? -c:a copy -c:v libopenh264 -pix_fmt yuv420p "
                + quote(output);
        execute(command, new File(output), callback);
    }

    /** Apply a named visual look in addition to the manual color controls. */
    public static void applyLook(String input, String output, String look, Callback callback) {
        String filter;
        if ("mono".equalsIgnoreCase(look)) {
            filter = "hue=s=0,eq=contrast=1.08:brightness=0.02";
        } else if ("vintage".equalsIgnoreCase(look)) {
            filter = "colorbalance=rs=.08:bs=-.08:rm=.04:bm=-.04,eq=saturation=.75:contrast=1.05,vignette=PI/5";
        } else if ("cool".equalsIgnoreCase(look)) {
            filter = "colorbalance=rs=-.08:bs=.12,eq=saturation=1.08";
        } else if ("sharpen".equalsIgnoreCase(look)) {
            filter = "unsharp=5:5:1.0:5:5:0.0";
        } else {
            filter = "eq=contrast=1.05:saturation=1.08,vignette=PI/6";
        }
        String command = "-y -i " + quote(input) + " -vf " + filterQuote(filter)
                + " -c:a copy -c:v libopenh264 -pix_fmt yuv420p " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Add a PNG/sticker layer with an optional time window. */
    public static void overlayImage(String video, String image, String output, int x, int y,
                                    double startSeconds, double durationSeconds, Callback callback) {
        double end = startSeconds + Math.max(0.1, durationSeconds);
        String filter = String.format(Locale.US,
                "[0:v][1:v]overlay=x=%d:y=%d:enable='between(t,%.3f,%.3f)'[v]", x, y, startSeconds, end);
        String command = "-y -i " + quote(video) + " -i " + quote(image)
                + " -filter_complex " + filterQuote(filter)
                + " -map [v] -map 0:a? -c:a copy -c:v libopenh264 -pix_fmt yuv420p "
                + quote(output);
        execute(command, new File(output), callback);
    }

    /** Crossfade two clips with a named FFmpeg xfade transition. */
    public static void transition(String first, String second, String output, String transition,
                                  int width, int height, double duration, Callback callback) {
        String allowed = "fade|slideleft|slideright|circleopen|circleclose|dissolve|warp|pixelsize";
        if (!allowed.contains(transition)) {
            transition = "fade";
        }
        double safeDuration = Math.max(0.2, duration);
        String filter = "[0:v]scale=" + width + ":" + height
                + ":force_original_aspect_ratio=decrease,pad=" + width + ":" + height
                + ":(ow-iw)/2:(oh-ih)/2,setsar=1, fps=30[v0];"
                + "[1:v]scale=" + width + ":" + height
                + ":force_original_aspect_ratio=decrease,pad=" + width + ":" + height
                + ":(ow-iw)/2:(oh-ih)/2,setsar=1,fps=30[v1];"
                + "[v0][v1]xfade=transition=" + transition + ":duration=" + safeDuration
                + ":offset=1[v];[0:a][1:a]acrossfade=d=" + safeDuration + "[a]";
        String command = "-y -i " + quote(first) + " -i " + quote(second)
                + " -filter_complex " + filterQuote(filter)
                + " -map [v] -map [a] -c:v libopenh264 -c:a aac -pix_fmt yuv420p "
                + quote(output);
        execute(command, new File(output), callback);
    }

    /** Decode any media to 16 kHz mono signed 16-bit PCM for offline Vosk STT. */
    public static void extractPcmSync(String input, String output) throws IOException {
        String command = "-y -i " + quote(input)
                + " -vn -ac 1 -ar 16000 -f s16le " + quote(output);
        executeSync(command);
        File file = new File(output);
        if (!file.exists() || file.length() == 0) {
            throw new IOException("FFmpeg produced no audio");
        }
    }

    /** Blocking variant for worker threads; never call it on the UI thread. */
    public static String executeSync(String command) throws IOException {
        FFmpegSession session = FFmpegKit.execute(command);
        if (!ReturnCode.isSuccess(session.getReturnCode())) {
            String message = session.getOutput();
            throw new IOException(message == null || message.trim().isEmpty()
                    ? "FFmpeg command failed" : message);
        }
        return session.getOutput();
    }

    private static void execute(String command, File output, Callback callback) {
        File parent = output.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            callback.onError("Could not create output directory");
            return;
        }
        FFmpegKit.executeAsync(command, new FFmpegSessionCompleteCallback() {
            @Override
            public void apply(FFmpegSession session) {
                if (ReturnCode.isSuccess(session.getReturnCode()) && output.exists()
                        && output.length() > 0) {
                    callback.onSuccess(output);
                } else {
                    String message = session.getOutput();
                    if (message == null || message.trim().isEmpty()) {
                        message = "FFmpeg command failed: " + session.getReturnCode();
                    }
                    callback.onError(message);
                }
            }
        });
    }

    /** Quote one command argument without invoking a shell. */
    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /** Quote a complete filter graph while preserving filter-parser escapes. */
    private static String filterQuote(String value) {
        return "\"" + value.replace("\"", "\\\"") + "\"";
    }

    /** Escape a path embedded in the ASS filter's filter-graph parser. */
    private static String quoteFilterPath(String value) {
        String escaped = value.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace(":", "\\:")
                .replace(",", "\\,")
                .replace("[", "\\[")
                .replace("]", "\\]");
        return "'" + escaped + "'";
    }
}
