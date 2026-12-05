package aidetectimage.hungtruong.ai.gemini;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiCalls;
import aidetectimage.hungtruong.ai.Prompts;
import aidetectimage.hungtruong.ai.VisionAnalyzer;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "gemini")
public class GeminiAnalyzer implements VisionAnalyzer {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    private final RestClient client;
    private final ObjectMapper mapper;
    private final GeminiResponseParser parser;
    private final String model;
    private final Duration retryDelay;
    private final Prompts prompts;
    private final String prompt;
    private final JsonNode schema;

    @Autowired
    public GeminiAnalyzer(AppProperties props, ObjectMapper mapper) {
        this(RestClient.builder().baseUrl(BASE_URL).requestFactory(AiCalls.requestFactory(props.ai().gemini().timeout())),
                props.ai().gemini(), new Prompts(props.ai().promptVersion()), mapper, Duration.ofSeconds(2));
    }

    GeminiAnalyzer(RestClient.Builder builder, AppProperties.Gemini gemini, Prompts prompts, ObjectMapper mapper,
            Duration retryDelay) {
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
        this.prompts = prompts;
        this.prompt = prompts.system();
        this.schema = mapper.readTree(prompts.geminiSchema());
    }

    @Override
    public AiAnalysis analyze(byte[] image, String mimeType) {
        String request = mapper.writeValueAsString(buildRequest(image, mimeType));
        return AiCalls.withRetry("Gemini", retryDelay,
                () -> parser.parse(call(request), model + "/" + prompts.version()));
    }

    ObjectNode buildRequest(byte[] image, String mimeType) {
        ObjectNode req = mapper.createObjectNode();
        req.putObject("systemInstruction").putArray("parts").addObject().put("text", prompt);

        ArrayNode parts = req.putArray("contents").addObject().put("role", "user").putArray("parts");
        parts.addObject().putObject("inlineData")
                .put("mimeType", mimeType)
                .put("data", Base64.getEncoder().encodeToString(image));
        parts.addObject().put("text", Prompts.normalizedUserText());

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
}
