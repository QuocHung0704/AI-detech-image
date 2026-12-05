package aidetectimage.hungtruong.ai.groq;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.AiCalls;
import aidetectimage.hungtruong.ai.AnswerParser;
import aidetectimage.hungtruong.ai.ImageShrinker;
import aidetectimage.hungtruong.ai.Prompts;
import aidetectimage.hungtruong.ai.VisionAnalyzer;
import aidetectimage.hungtruong.config.AppProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "groq")
public class GroqAnalyzer implements VisionAnalyzer {

    static final String PROVIDER = "groq";
    static final int MAX_IMAGE_BYTES = 3 * 1024 * 1024;
    static final int MAX_IMAGE_SIDE = 1000;

    private static final String BASE_URL = "https://api.groq.com/openai/v1";

    private final RestClient client;
    private final ObjectMapper mapper;
    private final AnswerParser answers;
    private final String model;
    private final Duration retryDelay;
    private final Prompts prompts;
    private final String prompt;

    @Autowired
    public GroqAnalyzer(AppProperties props, ObjectMapper mapper) {
        this(RestClient.builder().baseUrl(BASE_URL).requestFactory(AiCalls.requestFactory(props.ai().groq().timeout())),
                props.ai().groq(), new Prompts(props.ai().promptVersion()), mapper, Duration.ofSeconds(2));
    }

    GroqAnalyzer(RestClient.Builder builder, AppProperties.Groq groq, Prompts prompts, ObjectMapper mapper,
            Duration retryDelay) {
        if (groq == null || groq.apiKey() == null || groq.apiKey().isBlank()) {
            throw new IllegalStateException("AI_PROVIDER=groq nhưng chưa có GROQ_API_KEY trong backend/.env");
        }
        if (groq.model() == null || groq.model().isBlank()) {
            throw new IllegalStateException("AI_PROVIDER=groq nhưng chưa có GROQ_MODEL");
        }
        this.client = builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + groq.apiKey().trim()).build();
        this.mapper = mapper;
        this.answers = new AnswerParser(mapper);
        this.model = groq.model().trim();
        this.retryDelay = retryDelay;
        this.prompts = prompts;
        this.prompt = prompts.system() + prompts.groqFormat();
    }

    @Override
    public AiAnalysis analyze(byte[] image, String mimeType) {
        ImageShrinker.Image fitted = ImageShrinker.fit(image, mimeType, MAX_IMAGE_BYTES, MAX_IMAGE_SIDE);
        boolean pixels = fitted.width() > 0 && fitted.height() > 0;
        String userText = pixels ? Prompts.pixelUserText(fitted.width(), fitted.height()) : Prompts.normalizedUserText();
        double width = pixels ? fitted.width() : Prompts.NORMALIZED_SCALE;
        double height = pixels ? fitted.height() : Prompts.NORMALIZED_SCALE;
        String request = mapper.writeValueAsString(buildRequest(fitted.bytes(), fitted.mimeType(), userText));
        return AiCalls.withRetry("Groq", retryDelay, () -> parse(call(request), width, height));
    }

    ObjectNode buildRequest(byte[] image, String mimeType, String userText) {
        ObjectNode req = mapper.createObjectNode();
        req.put("model", model);
        req.put("temperature", 0.2);
        req.putObject("response_format").put("type", "json_object");

        ArrayNode messages = req.putArray("messages");
        messages.addObject().put("role", "system").put("content", prompt);
        ArrayNode content = messages.addObject().put("role", "user").putArray("content");
        content.addObject().put("type", "text").put("text", userText);
        content.addObject().put("type", "image_url").putObject("image_url")
                .put("url", "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(image));
        return req;
    }

    AiAnalysis parse(String body, double width, double height) {
        JsonNode choice = answers.read(body).path("choices").path(0);
        if (choice.isMissingNode()) {
            throw AnswerParser.badResponse();
        }
        String finishReason = AnswerParser.text(choice.path("finish_reason"));
        if ("content_filter".equals(finishReason) || AnswerParser.text(choice.path("message").path("refusal")) != null) {
            throw AnswerParser.blocked();
        }
        return answers.parse(AnswerParser.text(choice.path("message").path("content")), PROVIDER,
                model + "/" + prompts.version(), body, width, height);
    }

    private String call(String request) {
        try {
            byte[] body = client.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request.getBytes(StandardCharsets.UTF_8))
                    .retrieve()
                    .body(byte[].class);
            return body == null ? null : new String(body, StandardCharsets.UTF_8);
        } catch (HttpClientErrorException.BadRequest e) {
            if (e.getResponseBodyAsString().contains("json_validate_failed")) {
                throw AnswerParser.badResponse();
            }
            throw e;
        }
    }
}
