package app.video;

import java.nio.file.Path;
import java.util.Objects;

public class OverlaySettings {
    public enum Position {
        BOTTOM_RIGHT,
        BOTTOM_LEFT,
        TOP_RIGHT,
        TOP_LEFT
    }

    public enum AudioMode {
        SCREEN_ONLY,
        HEAD_ONLY,
        MIX
    }

    public enum Preset {
        CUSTOM,
        YOUTUBE_1080P,
        YOUTUBE_4K,
        TIKTOK_VERTICAL_1080x1920,
        SHORTS_VERTICAL_1080x1920
    }

    private final Path screenPath;
    private final Path headPath;
    private final Path outputDir;
    private final Path outputPath;
    private final Position position;
    private final int scalePercent;
    private final int marginPx;
    private final AudioMode audioMode;
    private final int screenVolumePercent;
    private final int headVolumePercent;
    private final boolean circleMaskEnabled;
    private final int maskFeatherPx;

    public OverlaySettings(Path screenPath,
                           Path headPath,
                           Path outputDir,
                           Path outputPath,
                           Position position,
                           int scalePercent,
                           int marginPx,
                           AudioMode audioMode,
                           int screenVolumePercent,
                           int headVolumePercent,
                           boolean circleMaskEnabled,
                           int maskFeatherPx) {
        this.screenPath = Objects.requireNonNull(screenPath, "screenPath");
        this.headPath = Objects.requireNonNull(headPath, "headPath");
        this.outputDir = Objects.requireNonNull(outputDir, "outputDir");
        this.outputPath = Objects.requireNonNull(outputPath, "outputPath");
        this.position = Objects.requireNonNull(position, "position");
        this.audioMode = Objects.requireNonNull(audioMode, "audioMode");
        if (scalePercent < 10 || scalePercent > 60) {
            throw new IllegalArgumentException("scalePercent must be between 10 and 60");
        }
        if (marginPx < 0 || marginPx > 80) {
            throw new IllegalArgumentException("marginPx must be between 0 and 80");
        }
        if (screenVolumePercent < 0 || screenVolumePercent > 200) {
            throw new IllegalArgumentException("screenVolumePercent must be between 0 and 200");
        }
        if (headVolumePercent < 0 || headVolumePercent > 200) {
            throw new IllegalArgumentException("headVolumePercent must be between 0 and 200");
        }
        if (maskFeatherPx < 0 || maskFeatherPx > 20) {
            throw new IllegalArgumentException("maskFeatherPx must be between 0 and 20");
        }
        this.scalePercent = scalePercent;
        this.marginPx = marginPx;
        this.screenVolumePercent = screenVolumePercent;
        this.headVolumePercent = headVolumePercent;
        this.circleMaskEnabled = circleMaskEnabled;
        this.maskFeatherPx = maskFeatherPx;
    }

    public Path getScreenPath() {
        return screenPath;
    }

    public Path getHeadPath() {
        return headPath;
    }

    public Path getOutputDir() {
        return outputDir;
    }

    public Path getOutputPath() {
        return outputPath;
    }

    public Position getPosition() {
        return position;
    }

    public int getScalePercent() {
        return scalePercent;
    }

    public int getMarginPx() {
        return marginPx;
    }

    public AudioMode getAudioMode() {
        return audioMode;
    }

    public int getScreenVolumePercent() {
        return screenVolumePercent;
    }

    public int getHeadVolumePercent() {
        return headVolumePercent;
    }

    public boolean isCircleMaskEnabled() {
        return circleMaskEnabled;
    }

    public int getMaskFeatherPx() {
        return maskFeatherPx;
    }
}
