package aidetectimage.hungtruong.analysis;

import java.io.IOException;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.VisionAnalyzer;
import aidetectimage.hungtruong.analysis.dto.AnalysisResult;
import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.risk.RiskClassifier;
import aidetectimage.hungtruong.risk.RiskClassifier.Assessment;

@Service
public class AnalysisService {

    private final ImageValidator validator;
    private final VisionAnalyzer analyzer;
    private final RiskClassifier classifier;

    public AnalysisService(ImageValidator validator, VisionAnalyzer analyzer, RiskClassifier classifier) {
        this.validator = validator;
        this.analyzer = analyzer;
        this.classifier = classifier;
    }

    public AnalysisResult analyze(MultipartFile file) {
        long started = System.nanoTime();
        byte[] bytes = readBytes(file);
        String mime = validator.validateAndDetectMime(bytes);

        AiAnalysis ai = analyzer.analyze(bytes, mime);
        Assessment a = classifier.assess(ai);

        String imageUrl = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
        long processingMs = (System.nanoTime() - started) / 1_000_000;

        return new AnalysisResult(
                UUID.randomUUID().toString(),
                imageUrl,
                fileName(file),
                a.level(),
                a.confidence(),
                a.affectedAreaPercent(),
                a.regions(),
                a.conclusion(),
                a.recommendations(),
                processingMs,
                Instant.now(),
                a.verdict(),
                a.probability(),
                ai.explanation(),
                a.evidence(),
                ai.imageNotes());
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("INVALID_UPLOAD", "Không đọc được dữ liệu ảnh tải lên.");
        }
    }

    private static String fileName(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank()) {
            return "anh-tai-len";
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1);
        return base.length() > 255 ? base.substring(0, 255) : base;
    }
}
