package aidetectimage.hungtruong.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(Upload upload, Ai ai, RateLimit rateLimit, Cors cors) {

    public record Upload(long maxBytes, List<String> allowedTypes) {}

    public record Ai(String provider, String fallbackProvider, String promptVersion, Gemini gemini, Groq groq) {}

    public record Gemini(String apiKey, String model, Duration timeout) {}

    public record Groq(String apiKey, String model, Duration timeout) {}

    public record RateLimit(int perMinute, int perDay, int totalPerDay) {}

    public record Cors(List<String> allowedOrigins) {}
}
