package aidetectimage.hungtruong.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(Upload upload, Ai ai, Cors cors) {

    public record Upload(long maxBytes, List<String> allowedTypes) {}

    public record Ai(String provider, Gemini gemini) {}

    public record Gemini(String apiKey, String model) {}

    public record Cors(List<String> allowedOrigins) {}
}
