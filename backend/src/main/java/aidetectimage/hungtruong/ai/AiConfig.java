package aidetectimage.hungtruong.ai;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import aidetectimage.hungtruong.ai.gemini.GeminiAnalyzer;
import aidetectimage.hungtruong.ai.groq.GroqAnalyzer;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    @ConditionalOnExpression("'${app.ai.provider:fake}' != 'fake'")
    VisionAnalyzer visionAnalyzer(AppProperties props, ObjectMapper mapper) {
        return build(props, mapper);
    }

    static VisionAnalyzer build(AppProperties props, ObjectMapper mapper) {
        String primaryName = name(props.ai().provider());
        VisionAnalyzer primary = create(primaryName, props, mapper);
        String fallbackName = name(props.ai().fallbackProvider());
        if (fallbackName.isEmpty() || fallbackName.equals("none") || fallbackName.equals(primaryName)) {
            log.info("AI: {} (không có dự phòng)", primaryName);
            return primary;
        }
        try {
            VisionAnalyzer fallback = create(fallbackName, props, mapper);
            log.info("AI: {}, dự phòng {}", primaryName, fallbackName);
            return new FallbackAnalyzer(primaryName, primary, fallbackName, fallback);
        } catch (RuntimeException e) {
            log.warn("Không bật được AI dự phòng {}: {}. Chỉ dùng {}", fallbackName, e.getMessage(), primaryName);
            return primary;
        }
    }

    private static VisionAnalyzer create(String name, AppProperties props, ObjectMapper mapper) {
        return switch (name) {
            case "gemini" -> new GeminiAnalyzer(props, mapper);
            case "groq" -> new GroqAnalyzer(props, mapper);
            default -> throw new IllegalStateException("AI_PROVIDER không hợp lệ: \"" + name + "\" (fake, gemini hoặc groq)");
        };
    }

    private static String name(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
