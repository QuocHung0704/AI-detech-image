package aidetectimage.hungtruong.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;

public final class Prompts {

    public static final String DEFAULT_VERSION = "landslide-v6";

    public static final double NORMALIZED_SCALE = 1000;

    private static final String USER_TEXT = "Phân tích ảnh này theo hướng dẫn và trả về JSON. ";

    private static final String X_FIRST = "Khung bbox_2d là [x1, y1, x2, y2]; mỗi điểm của polygon là [x, y] (x trước, y sau).";

    private final String version;

    public Prompts(String version) {
        this.version = version == null || version.isBlank() ? DEFAULT_VERSION : version.trim();
        if (!new ClassPathResource(path(this.version + ".md")).exists()) {
            throw new IllegalStateException("Không có prompt " + path(this.version + ".md") + " (AI_PROMPT_VERSION)");
        }
    }

    public String version() {
        return version;
    }

    public String system() {
        return load(version + ".md");
    }

    public String groqFormat() {
        return load(version + "-format.md");
    }

    public String geminiSchema() {
        return load(version + "-schema.json");
    }

    public String geminiUserText() {
        return geminiSchema().contains("\"box_2d\"") ? yFirstUserText() : normalizedUserText();
    }

    public static String yFirstUserText() {
        return USER_TEXT + "Quy ước toạ độ (như khi Gemini phát hiện vật thể): thang 0 đến 1000 theo chiều cao và chiều rộng ảnh, "
                + "gốc ở góc trên bên trái, y = 1000 là mép dưới, x = 1000 là mép phải. Khung box_2d là [ymin, xmin, ymax, xmax]; "
                + "mỗi điểm của polygon là [y, x] (y trước, x sau).";
    }

    public static String normalizedUserText() {
        return USER_TEXT + "Hệ quy chiếu toạ độ: thang 0 đến 1000, x = 1000 là mép phải, y = 1000 là mép dưới ảnh. " + X_FIRST;
    }

    public static String pixelUserText(int width, int height) {
        return USER_TEXT + "Ảnh rộng " + width + " px, cao " + height + " px. Hệ quy chiếu toạ độ: pixel của ảnh, x từ 0 đến "
                + width + ", y từ 0 đến " + height + ". " + X_FIRST;
    }

    private static String path(String name) {
        return "prompts/" + name;
    }

    private static String load(String name) {
        try {
            return new ClassPathResource(path(name)).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được " + path(name), e);
        }
    }
}
