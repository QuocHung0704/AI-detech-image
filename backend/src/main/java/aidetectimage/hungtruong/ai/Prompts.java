package aidetectimage.hungtruong.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;

public final class Prompts {

    public static final String VERSION = "landslide-v1";

    public static final String USER_TEXT = "Phân tích ảnh này theo hướng dẫn và trả về JSON.";

    private Prompts() {
    }

    public static String system() {
        return load(VERSION + ".md");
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
