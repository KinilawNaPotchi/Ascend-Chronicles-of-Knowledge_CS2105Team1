import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;

class CheckPngAssets {
    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length == 0 ? "resources/assets" : args[0]);
        int checked = 0;
        int failed = 0;
        try (var paths = Files.walk(root)) {
            var images = paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .iterator();
            while (images.hasNext()) {
                Path path = images.next();
                checked++;
                try (var input = ImageIO.createImageInputStream(path.toFile())) {
                    var reader = ImageIO.getImageReadersByFormatName("PNG").next();
                    try {
                        reader.setInput(input);
                        reader.read(0);
                    } finally {
                        reader.dispose();
                    }
                } catch (IOException e) {
                    System.err.println(path + " could not be decoded as a PNG (" + e + ")");
                    failed++;
                }
            }
        }
        System.out.printf("Checked %d PNG files in %s. Found %d unreadable.%n", checked, root, failed);
        if (checked == 0 || failed > 0) {
            System.exit(1);
        }
    }
}
