package thirdeye.v2;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Lightweight sketch-to-face matcher.
 *
 * "Training" here means: build an index of sketch hashes mapped to face images.
 * This avoids external ML dependencies and works well for demos with paired data.
 */
public final class SketchFaceMatcher {

    public static final class Match {
        public final String id;
        public final Path facePath;
        public final int distance;

        private Match(String id, Path facePath, int distance) {
            this.id = id;
            this.facePath = facePath;
            this.distance = distance;
        }
    }

    private static final class Entry {
        final String id;
        final Path facePath;
        final long sketchHash;

        Entry(String id, Path facePath, long sketchHash) {
            this.id = id;
            this.facePath = facePath;
            this.sketchHash = sketchHash;
        }
    }

    private final List<Entry> entries;

    private SketchFaceMatcher(List<Entry> entries) {
        this.entries = entries;
    }

    public int getEntryCount() {
        return entries.size();
    }

    public Optional<Match> match(File uploadedSketchFile, int maxHammingDistance) throws IOException {
        if (uploadedSketchFile == null) return Optional.empty();
        BufferedImage uploaded = ImageIO.read(uploadedSketchFile);
        if (uploaded == null) return Optional.empty();

        long uploadedHash = dHash(uploaded);

        Entry best = entries.stream()
                .min(Comparator.comparingInt(e -> hammingDistance(uploadedHash, e.sketchHash)))
                .orElse(null);

        if (best == null) return Optional.empty();
        int dist = hammingDistance(uploadedHash, best.sketchHash);
        if (dist > maxHammingDistance) return Optional.empty();

        return Optional.of(new Match(best.id, best.facePath, dist));
    }

    public static SketchFaceMatcher trainDefault() throws IOException {
        Path dataDir = resolveDefaultDataDir();
        return trainFromDataDir(dataDir);
    }

    public static SketchFaceMatcher trainFromDataDir(Path dataDir) throws IOException {
        Path facesDir = dataDir.resolve("faces");
        Path sketchesDir = dataDir.resolve("sketches");

        if (!Files.isDirectory(facesDir)) {
            throw new IOException("Missing faces directory: " + facesDir);
        }
        if (!Files.isDirectory(sketchesDir)) {
            throw new IOException("Missing sketches directory: " + sketchesDir);
        }

        Map<String, Path> faceById = new HashMap<>();
        try (Stream<Path> stream = Files.list(facesDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(SketchFaceMatcher::isImageFile)
                    .forEach(p -> faceById.put(normalizeId(stripExtension(p.getFileName().toString())), p));
        }

        List<Entry> entries = new ArrayList<>();
        try (Stream<Path> stream = Files.list(sketchesDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(SketchFaceMatcher::isImageFile)
                    .forEach(sketchPath -> {
                        String id = normalizeId(stripExtension(sketchPath.getFileName().toString()));
                        Path facePath = faceById.get(id);
                        if (facePath == null) {
                            return;
                        }
                        try {
                            BufferedImage sketch = ImageIO.read(sketchPath.toFile());
                            if (sketch == null) return;
                            long hash = dHash(sketch);
                            entries.add(new Entry(id, facePath, hash));
                        } catch (IOException ignored) {
                            // Skip unreadable images
                        }
                    });
        }

        if (entries.isEmpty()) {
            throw new IOException("No matched sketch/face pairs found under: " + dataDir);
        }

        return new SketchFaceMatcher(entries);
    }

    private static Path resolveDefaultDataDir() throws IOException {
        // Typical layout for this project (running from project root with sources present)
        Path[] candidates = new Path[] {
                Paths.get("src", "thirdeye", "v2", "data"),
                Paths.get("data"),
        };

        for (Path p : candidates) {
            if (Files.isDirectory(p.resolve("faces")) && Files.isDirectory(p.resolve("sketches"))) {
                return p;
            }
        }

        throw new IOException("Cannot locate data directory. Expected ./data or ./src/thirdeye/v2/data");
    }

    private static boolean isImageFile(Path p) {
        String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".gif");
    }

    private static String stripExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx >= 0 ? filename.substring(0, idx) : filename;
    }

    private static String normalizeId(String raw) {
        if (raw == null) return "";
        String id = raw.trim().toLowerCase(Locale.ROOT);

        // Remove sketch-specific suffixes
        id = id.replaceAll("-sz\\d+$", "");

        // Map CUFS-style set2 prefixes to face naming used in this repo
        id = id.replaceFirst("^f2-", "f-");
        id = id.replaceFirst("^m2-", "m-");

        // a-sharukh-1 / a-sharukh-2 -> a-sharukh
        id = id.replaceAll("-\\d+$", "");

        return id;
    }

    /**
     * 64-bit dHash on a 9x8 grayscale resize.
     */
    private static long dHash(BufferedImage input) {
        BufferedImage img = resizeToGray(input, 9, 8);

        long hash = 0L;
        int bit = 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int left = img.getRGB(x, y) & 0xFF;
                int right = img.getRGB(x + 1, y) & 0xFF;
                if (left > right) {
                    hash |= (1L << bit);
                }
                bit++;
            }
        }
        return hash;
    }

    private static int hammingDistance(long a, long b) {
        return Long.bitCount(a ^ b);
    }

    private static BufferedImage resizeToGray(BufferedImage src, int width, int height) {
        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g2 = resized.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.drawImage(src, 0, 0, width, height, null);
        } finally {
            g2.dispose();
        }
        return resized;
    }
}
