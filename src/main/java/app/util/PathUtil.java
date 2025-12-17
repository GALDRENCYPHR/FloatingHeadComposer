package app.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class PathUtil {
    private PathUtil() {
    }

    public static Path resolveFfmpegExecutable() {
        Path bundled = Paths.get("assets", "ffmpeg", "ffmpeg.exe");
        if (Files.isRegularFile(bundled)) {
            return bundled.toAbsolutePath().normalize();
        }

        Optional<Path> fromPath = findOnPath("ffmpeg.exe");
        if (fromPath.isPresent()) {
            return fromPath.get();
        }

        Optional<Path> fromPathNoExt = findOnPath("ffmpeg");
        if (fromPathNoExt.isPresent()) {
            return fromPathNoExt.get();
        }

        throw new IllegalStateException("FFmpeg not found. Place ffmpeg.exe into assets/ffmpeg or add it to PATH.");
    }

    private static Optional<Path> findOnPath(String executableName) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return Optional.empty();
        }

        String[] segments = pathEnv.split(";");
        List<Path> candidates = new ArrayList<>();
        for (String segment : segments) {
            if (segment == null || segment.isBlank()) {
                continue;
            }
            Path candidate = Paths.get(segment.trim(), executableName);
            candidates.add(candidate);
        }

        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
                return Optional.of(candidate.toAbsolutePath().normalize());
            }
        }
        return Optional.empty();
    }

    public static String quote(Path path) {
        // Wrap path in quotes for Windows-safe command-line invocation.
        return String.format(Locale.US, "\"%s\"", path.toAbsolutePath().normalize());
    }

    public static void ensureParentDir(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
    }
}
