package com.adit.app;

import com.arthenica.ffmpegkit.FFmpegKit;
import com.arthenica.ffmpegkit.FFmpegSession;
import com.arthenica.ffmpegkit.FFmpegSessionCompleteCallback;
import com.arthenica.ffmpegkit.ReturnCode;

import java.io.File;
import java.util.Locale;

/** FFmpeg commands used by the native video tools. All work happens on device. */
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
                "-y -ss %.3f -i %s -t %.3f -c copy %s",
                startSeconds, quote(input), duration, quote(output));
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
        String command = "-y -i " + quote(input) + " -vf " + quote(filter)
                + " -c:a copy " + quote(output);
        execute(command, new File(output), callback);
    }

    public static void cleanVoice(String input, String output, Callback callback) {
        String filter = "highpass=f=80,lowpass=f=12000,afftdn=nr=12:nf=-25";
        String command = "-y -i " + quote(input) + " -af " + quote(filter)
                + " -c:v copy -c:a aac " + quote(output);
        execute(command, new File(output), callback);
    }

    /** Remove long silence from the audio track; video is copied unchanged. */
    public static void removeSilenceAudio(String input, String output, Callback callback) {
        String filter = "silenceremove=start_periods=1:start_duration=0.4:start_threshold=-45dB:"
                + "stop_periods=-1:stop_duration=0.4:stop_threshold=-45dB";
        String command = "-y -i " + quote(input) + " -af " + quote(filter)
                + " -c:v copy -c:a aac -shortest " + quote(output);
        execute(command, new File(output), callback);
    }

    public static void burnAss(String input, String ass, String output, Callback callback) {
        String filter = "ass=" + ass;
        String command = "-y -i " + quote(input) + " -vf " + quote(filter)
                + " -c:a copy -c:v libx264 -pix_fmt yuv420p " + quote(output);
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
        String command = "-y -loop 1 -i " + quote(image) + " -vf " + quote(filter)
                + " -t 3 -r 30 -c:v libx264 -pix_fmt yuv420p -an " + quote(output);
        execute(command, new File(output), callback);
    }

    private static void execute(String command, File output, Callback callback) {
        FFmpegKit.executeAsync(command, new FFmpegSessionCompleteCallback() {
            @Override
            public void apply(FFmpegSession session) {
                if (ReturnCode.isSuccess(session.getReturnCode()) && output.exists()) {
                    callback.onSuccess(output);
                } else {
                    String message = session.getOutput();
                    if (message == null || message.trim().isEmpty()) {
                        message = "FFmpeg command failed";
                    }
                    callback.onError(message);
                }
            }
        });
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
