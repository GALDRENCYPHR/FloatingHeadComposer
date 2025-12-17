package app.video;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import app.util.PathUtil;

public class FfmpegRunner {
    public void run(OverlaySettings settings, Consumer<String> messageConsumer) throws IOException, InterruptedException {
        runWithCallbacks(settings, null, messageConsumer);
    }

    public void runWithCallbacks(OverlaySettings settings,
                                 Consumer<Double> progressConsumer,
                                 Consumer<String> messageConsumer) throws IOException, InterruptedException {
        Objects.requireNonNull(settings, "settings");

        Path ffmpeg = PathUtil.resolveFfmpegExecutable();
        Path outputPath = settings.getOutputPath();
        PathUtil.ensureParentDir(outputPath);

        double durationSeconds = probeDurationSeconds(ffmpeg, settings.getScreenPath());
        String filterComplex = buildFilterComplex(settings);

        List<String> command = new ArrayList<>();
        command.add(ffmpeg.toString());
        command.add("-y");
        command.add("-progress");
        command.add("pipe:1");
        command.add("-nostats");
        command.add("-loglevel");
        command.add("error");
        command.add("-i");
        command.add(settings.getScreenPath().toString());
        command.add("-i");
        command.add(settings.getHeadPath().toString());
        command.add("-filter_complex");
        
        if (settings.getAudioMode() == OverlaySettings.AudioMode.MIX) {
            double screenVol = settings.getScreenVolumePercent() / 100.0;
            double headVol = settings.getHeadVolumePercent() / 100.0;
            String audioFilter = String.format(Locale.US,
                    "[0:a]volume=%.2f[a0];[1:a]volume=%.2f[a1];[a0][a1]amix=inputs=2:duration=longest:dropout_transition=2[a]",
                    screenVol, headVol);
            command.add(filterComplex + ";" + audioFilter);
        } else {
            command.add(filterComplex);
        }
        
        command.add("-map");
        command.add("[v]");
        command.add("-map");
        
        if (settings.getAudioMode() == OverlaySettings.AudioMode.MIX) {
            command.add("[a]");
        } else {
            command.add(mapAudio(settings.getAudioMode()));
        }
        
        command.add("-c:v");
        command.add("libx264");
        command.add("-preset");
        command.add("veryfast");
        command.add("-crf");
        command.add("20");
        command.add("-c:a");
        command.add("aac");
        command.add("-b:a");
        command.add("192k");
        command.add(outputPath.toString());

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);

        Process process = pb.start();
        try (BufferedReader stdout = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = stdout.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("out_time_ms=")) {
                    double fraction = parseProgressFraction(line, durationSeconds);
                    if (progressConsumer != null && fraction >= 0) {
                        progressConsumer.accept(fraction);
                    }
                    if (messageConsumer != null && fraction >= 0) {
                        messageConsumer.accept(String.format(Locale.US, "Progress: %.0f%%", fraction * 100));
                    }
                } else if (line.startsWith("progress=") && line.endsWith("end")) {
                    if (progressConsumer != null) {
                        progressConsumer.accept(1.0);
                    }
                    if (messageConsumer != null) {
                        messageConsumer.accept("Completed");
                    }
                } else if (messageConsumer != null && !line.isBlank()) {
                    messageConsumer.accept(line);
                }
            }
        }

        int exit = process.waitFor();
        if (exit != 0) {
            throw new IOException("FFmpeg failed with exit code " + exit + ". Check input files and ffmpeg availability.");
        }
    }

    private double parseProgressFraction(String line, double durationSeconds) {
        if (durationSeconds <= 0) {
            return -1;
        }
        try {
            String value = line.substring("out_time_ms=".length());
            long outTimeMs = Long.parseLong(value.trim());
            double fraction = outTimeMs / 1000.0 / durationSeconds;
            return Math.min(Math.max(fraction, 0.0), 1.0);
        } catch (Exception ex) {
            return -1;
        }
    }

    private double probeDurationSeconds(Path ffmpegPath, Path input) {
        try {
            Path ffprobePath = ffmpegPath.getParent().resolve("ffprobe.exe");
            if (!ffprobePath.toFile().isFile()) {
                ffprobePath = ffmpegPath.getParent().resolve("ffprobe");
            }
            if (!ffprobePath.toFile().isFile()) {
                return -1; // Fall back to no-duration mode; progress will be message-only.
            }

            ProcessBuilder pb = new ProcessBuilder(ffprobePath.toString(),
                    "-v", "error",
                    "-show_entries", "format=duration",
                    "-of", "default=nk=1:nw=1",
                    input.toString());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String output;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                output = reader.readLine();
            }
            int exit = process.waitFor();
            if (exit != 0 || output == null || output.isBlank()) {
                return -1;
            }
            return Double.parseDouble(output.trim());
        } catch (Exception ex) {
            return -1;
        }
    }

    private String formatScale(int scalePercent) {
        double scale = scalePercent / 100.0;
        return String.format(Locale.US, "%.4f", scale);
    }

    private String buildXExpr(OverlaySettings.Position position, int margin) {
        return switch (position) {
            case BOTTOM_RIGHT, TOP_RIGHT -> "main_w-overlay_w-" + margin;
            case BOTTOM_LEFT, TOP_LEFT -> Integer.toString(margin);
        };
    }

    private String buildYExpr(OverlaySettings.Position position, int margin) {
        return switch (position) {
            case BOTTOM_RIGHT, BOTTOM_LEFT -> "main_h-overlay_h-" + margin;
            case TOP_RIGHT, TOP_LEFT -> Integer.toString(margin);
        };
    }

    private String mapAudio(OverlaySettings.AudioMode audioMode) {
        return switch (audioMode) {
            case SCREEN_ONLY -> "0:a:0?";
            case HEAD_ONLY -> "1:a:0?";
            case MIX -> throw new IllegalStateException("MIX mode should be handled separately");
        };
    }

    public void generatePreviewPng(OverlaySettings settings, double timestampSeconds) throws IOException, InterruptedException {
        Objects.requireNonNull(settings, "settings");

        Path ffmpeg = PathUtil.resolveFfmpegExecutable();
        Path outputPath = settings.getOutputPath();
        PathUtil.ensureParentDir(outputPath);

        String filterComplex = buildFilterComplex(settings);

        List<String> command = new ArrayList<>();
        command.add(ffmpeg.toString());
        command.add("-y");
        command.add("-ss");
        command.add(String.format(Locale.US, "%.2f", timestampSeconds));
        command.add("-i");
        command.add(settings.getScreenPath().toString());
        command.add("-ss");
        command.add(String.format(Locale.US, "%.2f", timestampSeconds));
        command.add("-i");
        command.add(settings.getHeadPath().toString());
        command.add("-filter_complex");
        command.add(filterComplex);
        command.add("-map");
        command.add("[v]");
        command.add("-frames:v");
        command.add("1");
        command.add(outputPath.toString());

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);

        Process process = pb.start();
        process.getInputStream().readAllBytes(); // Consume output

        int exit = process.waitFor();
        if (exit != 0) {
            throw new IOException("FFmpeg preview generation failed with exit code " + exit + ". Check input files and ffmpeg availability.");
        }
    }

    private String buildFilterComplex(OverlaySettings settings) {
        String scaleFactor = formatScale(settings.getScalePercent());
        String xExpr = buildXExpr(settings.getPosition(), settings.getMarginPx());
        String yExpr = buildYExpr(settings.getPosition(), settings.getMarginPx());

        if (settings.isCircleMaskEnabled()) {
            // Circle mask with optional feathering
            if (settings.getMaskFeatherPx() > 0) {
                return String.format(Locale.US,
                        "[1:v]scale=iw*%s:ih*%s,format=rgba,split=2[hv][hm];" +
                        "[hm]geq=lum='if(lte((X-W/2)^2+(Y-H/2)^2,(min(W,H)/2)^2),255,0)',boxblur=%d:%d[mask];" +
                        "[hv][mask]alphamerge[head];" +
                        "[0:v][head]overlay=%s:%s:format=auto[v]",
                        scaleFactor, scaleFactor, 
                        settings.getMaskFeatherPx(), settings.getMaskFeatherPx(),
                        xExpr, yExpr);
            } else {
                return String.format(Locale.US,
                        "[1:v]scale=iw*%s:ih*%s,format=rgba,split=2[hv][hm];" +
                        "[hm]geq=lum='if(lte((X-W/2)^2+(Y-H/2)^2,(min(W,H)/2)^2),255,0)'[mask];" +
                        "[hv][mask]alphamerge[head];" +
                        "[0:v][head]overlay=%s:%s:format=auto[v]",
                        scaleFactor, scaleFactor, xExpr, yExpr);
            }
        } else {
            // Standard rectangular overlay
            return String.format(Locale.US,
                    "[1:v]scale=iw*%s:ih*%s[head];[0:v][head]overlay=%s:%s:format=auto[v]",
                    scaleFactor, scaleFactor, xExpr, yExpr);
        }
    }
}
