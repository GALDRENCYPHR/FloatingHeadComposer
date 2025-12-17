package app.video;

public class PresetManager {
    
    public static class PresetConfig {
        public final OverlaySettings.Position position;
        public final int scalePercent;
        public final int marginPx;
        
        public PresetConfig(OverlaySettings.Position position, int scalePercent, int marginPx) {
            this.position = position;
            this.scalePercent = scalePercent;
            this.marginPx = marginPx;
        }
    }
    
    public static PresetConfig getPresetConfig(OverlaySettings.Preset preset) {
        return switch (preset) {
            case YOUTUBE_1080P -> new PresetConfig(
                    OverlaySettings.Position.BOTTOM_RIGHT,
                    22,
                    24
            );
            case YOUTUBE_4K -> new PresetConfig(
                    OverlaySettings.Position.BOTTOM_RIGHT,
                    18,
                    32
            );
            case TIKTOK_VERTICAL_1080x1920 -> new PresetConfig(
                    OverlaySettings.Position.TOP_LEFT,
                    26,
                    24
            );
            case SHORTS_VERTICAL_1080x1920 -> new PresetConfig(
                    OverlaySettings.Position.TOP_LEFT,
                    24,
                    24
            );
            case CUSTOM -> null;
        };
    }
}
