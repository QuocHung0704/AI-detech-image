package aidetectimage.hungtruong.ai;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import aidetectimage.hungtruong.common.ApiException;

public class FallbackAnalyzer implements VisionAnalyzer {

    static final Set<String> FALLBACK_CODES = Set.of("AI_QUOTA_EXCEEDED", "AI_UNAVAILABLE", AnswerParser.BAD_RESPONSE);

    private static final Logger log = LoggerFactory.getLogger(FallbackAnalyzer.class);

    private final String primaryName;
    private final VisionAnalyzer primary;
    private final String fallbackName;
    private final VisionAnalyzer fallback;

    public FallbackAnalyzer(String primaryName, VisionAnalyzer primary, String fallbackName, VisionAnalyzer fallback) {
        this.primaryName = primaryName;
        this.primary = primary;
        this.fallbackName = fallbackName;
        this.fallback = fallback;
    }

    @Override
    public AiAnalysis analyze(byte[] image, String mimeType) {
        try {
            return primary.analyze(image, mimeType);
        } catch (ApiException e) {
            if (!FALLBACK_CODES.contains(e.code())) {
                throw e;
            }
            log.warn("{} lỗi {}, chuyển sang AI dự phòng {}", primaryName, e.code(), fallbackName);
            try {
                return fallback.analyze(image, mimeType);
            } catch (ApiException f) {
                log.warn("AI dự phòng {} cũng lỗi {}", fallbackName, f.code());
                throw e;
            }
        }
    }
}
