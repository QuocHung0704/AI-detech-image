package aidetectimage.hungtruong.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;

public final class Prompts {

    public static final String VERSION = "landslide-v2";

    public static final double NORMALIZED_SCALE = 1000;

    private static final String USER_TEXT = "Phân tích ảnh này theo hướng dẫn và trả về JSON. ";

    private Prompts() {
    }

    public static String system() {
        return load(VERSION + ".md");
    }

    public static String normalizedUserText() {
        return USER_TEXT + "Hệ quy chiếu toạ độ: thang 0 đến 1000, x = 1000 là mép phải, y = 1000 là mép dưới ảnh.";
    }

    public static String pixelUserText(int width, int height) {
        return USER_TEXT + "Ảnh rộng " + width + " px, cao " + height + " px. Hệ quy chiếu toạ độ: pixel của ảnh, x từ 0 đến "
                + width + ", y từ 0 đến " + height + ".";
    }

    public static String load(String name) {
        String path = "prompts/" + name;
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được " + path, e);
        }
    }
}
