package aidetectimage.hungtruong.ai.gemini;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.VisionAnalyzer;
import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "gemini")
public class GeminiAnalyzer implements VisionAnalyzer {

    static final String PROMPT_VERSION = "landslide-v1";

    private static final Logger log = LoggerFactory.getLogger(GeminiAnalyzer.class);

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final String USER_TEXT = "Phân tích ảnh này theo hướng dẫn và trả về JSON.";
    private static final int MAX_ATTEMPTS = 2;

    private final RestClient client;
    private final ObjectMapper mapper;
    private final GeminiResponseParser parser;
    private final String model;
    private final Duration retryDelay;
    private final String prompt;
    private final JsonNode schema;

    @Autowired
    public GeminiAnalyzer(AppProperties props, ObjectMapper mapper) {
        this(RestClient.builder().baseUrl(BASE_URL).requestFactory(requestFactory(props.ai().gemini().timeout())),
                props.ai().gemini(), mapper, Duration.ofSeconds(2));
    }

    GeminiAnalyzer(RestClient.Builder builder, AppProperties.Gemini gemini, ObjectMapper mapper, Duration retryDelay) {
        if (gemini == null || gemini.apiKey() == null || gemini.apiKey().isBlank()) {
            throw new IllegalStateException("AI_PROVIDER=gemini nhưng chưa có GEMINI_API_KEY trong backend/.env");
        }
        if (gemini.model() == null || gemini.model().isBlank()) {
            throw new IllegalStateException("AI_PROVIDER=gemini nhưng chưa có GEMINI_MODEL");
        }
        this.client = builder.defaultHeader("x-goog-api-key", gemini.apiKey().trim()).build();
        this.mapper = mapper;
        this.parser = new GeminiResponseParser(mapper);
        this.model = gemini.model().trim();
        this.retryDelay = retryDelay;
        this.prompt = resource("prompts/" + PROMPT_VERSION + ".md");
        this.schema = mapper.readTree(resource("prompts/landslide-schema.json"));
    }

    @Override
    public AiAnalysis analyze(byte[] image, String mimeType) {
        String request = mapper.writeValueAsString(buildRequest(image, mimeType));
        for (int attempt = 1; ; attempt++) {
            boolean last = attempt >= MAX_ATTEMPTS;
            try {
                return parser.parse(call(request), model + "/" + PROMPT_VERSION);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (status == 429) {
                    log.warn("Gemini hết hạn mức: {}", shorten(e.getResponseBodyAsString()));
                    throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_QUOTA_EXCEEDED",
                            "AI đang hết lượt phân tích miễn phí. Vui lòng thử lại sau ít phút.");
                }
                if (e.getStatusCode().is5xxServerError() && !last) {
                    log.warn("Gemini lỗi {} ở lần {}, thử lại", status, attempt);
                    pause();
                    continue;
                }
                if (e.getStatusCode().is5xxServerError()) {
                    throw ApiException.serviceUnavailable("AI đang quá tải. Vui lòng thử lại sau.");
                }
                log.error("Gemini từ chối yêu cầu ({}): {}", status, shorten(e.getResponseBodyAsString()));
                throw ApiException.serviceUnavailable("Hệ thống AI tạm thời không dùng được. Vui lòng thử lại sau.");
            } catch (ResourceAccessException e) {
                log.warn("Không gọi được Gemini: {}", e.getMessage());
                throw ApiException.serviceUnavailable(
                        "AI phản hồi quá lâu hoặc không kết nối được. Vui lòng thử lại sau.");
            } catch (ApiException e) {
                if (!"AI_BAD_RESPONSE".equals(e.code()) || last) {
                    throw e;
                }
                log.warn("Gemini trả JSON không hợp lệ ở lần {}, thử lại", attempt);
            }
        }
    }

    ObjectNode buildRequest(byte[] image, String mimeType) {
        ObjectNode req = mapper.createObjectNode();
        req.putObject("systemInstruction").putArray("parts").addObject().put("text", prompt);

        ArrayNode parts = req.putArray("contents").addObject().put("role", "user").putArray("parts");
        parts.addObject().putObject("inlineData")
                .put("mimeType", mimeType)
                .put("data", Base64.getEncoder().encodeToString(image));
        parts.addObject().put("text", USER_TEXT);

        ObjectNode config = req.putObject("generationConfig");
        config.put("temperature", 0.2);
        config.put("responseMimeType", "application/json");
        config.set("responseSchema", schema);
        return req;
    }

    private String call(String request) {
        byte[] body = client.post()
                .uri("/models/{model}:generateContent", model)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request.getBytes(StandardCharsets.UTF_8))
                .retrieve()
                .body(byte[].class);
        return body == null ? null : new String(body, StandardCharsets.UTF_8);
    }

    private void pause() {
        try {
            Thread.sleep(retryDelay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiException.serviceUnavailable("AI đang quá tải. Vui lòng thử lại sau.");
        }
    }

    private static JdkClientHttpRequestFactory requestFactory(Duration timeout) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(timeout == null ? Duration.ofSeconds(90) : timeout);
        return factory;
    }

    private static String resource(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được " + path, e);
        }
    }

    private static String shorten(String s) {
        return s == null || s.length() <= 500 ? s : s.substring(0, 500) + "...";
    }
}
