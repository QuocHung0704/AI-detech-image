package aidetectimage.hungtruong.analysis;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import aidetectimage.hungtruong.ai.AiAnalysis;
import aidetectimage.hungtruong.ai.VisionAnalyzer;
import aidetectimage.hungtruong.analysis.dto.AnalysisResult;
import aidetectimage.hungtruong.analysis.dto.RegionDto;
import aidetectimage.hungtruong.analysis.entity.Analysis;
import aidetectimage.hungtruong.analysis.entity.AnalysisRegion;
import aidetectimage.hungtruong.common.ApiException;
import aidetectimage.hungtruong.config.AppProperties;
import aidetectimage.hungtruong.risk.RiskClassifier;
import aidetectimage.hungtruong.risk.RiskClassifier.Assessment;

@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private final ImageValidator validator;
    private final VisionAnalyzer analyzer;
    private final RiskClassifier classifier;
    private final AnalysisRepository repository;
    private final String primaryProvider;

    public AnalysisService(ImageValidator validator, VisionAnalyzer analyzer, RiskClassifier classifier,
            AnalysisRepository repository, AppProperties props) {
        this.validator = validator;
        this.analyzer = analyzer;
        this.classifier = classifier;
        this.repository = repository;
        this.primaryProvider = props.ai() == null ? null : props.ai().provider();
    }

    public AnalysisResult analyze(MultipartFile file) {
        long started = System.nanoTime();
        byte[] bytes = readBytes(file);
        String mime = validator.validateAndDetectMime(bytes);
        String fileName = fileName(file);

        AiAnalysis ai = analyzer.analyze(bytes, mime);
        Assessment a = classifier.assess(ai);
        Instant processedAt = Instant.now();
        int processingMs = (int) ((System.nanoTime() - started) / 1_000_000);

        UUID id = saveTrace(fileName, mime, ai, a, processingMs, processedAt);

        return new AnalysisResult(
                id.toString(),
                "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes),
                fileName,
                a.level(),
                a.confidence(),
                a.affectedAreaPercent(),
                a.regions(),
                a.conclusion(),
                a.recommendations(),
                processingMs,
                processedAt,
                a.verdict(),
                a.probability(),
                a.riskProbability(),
                ai.explanation(),
                a.evidence(),
                ai.imageNotes(),
                answeredByBackup(primaryProvider, ai.provider()));
    }

    static boolean answeredByBackup(String primary, String answered) {
        if (primary == null || answered == null || primary.isBlank() || answered.isBlank()) {
            return false;
        }
        return !primary.trim().toLowerCase(Locale.ROOT).equals(answered.trim().toLowerCase(Locale.ROOT));
    }

    private UUID saveTrace(String fileName, String mime, AiAnalysis ai, Assessment a, int processingMs,
            Instant processedAt) {
        try {
            Analysis e = new Analysis();
            e.setFileName(fileName);
            e.setMimeType(mime);
            e.setRiskLevel(a.level());
            e.setVerdict(a.verdict());
            e.setProbability(a.probability());
            e.setRiskProbability(a.riskProbability());
            e.setAiRiskLevel(ai.riskLevel());
            e.setConfidence(a.confidence());
            e.setAffectedAreaPercent(a.affectedAreaPercent());
            e.setConclusion(a.conclusion());
            e.setExplanation(ai.explanation());
            e.setRecommendations(new ArrayList<>(a.recommendations()));
            e.setEvidence(new ArrayList<>(a.evidence()));
            e.setImageNotes(ai.imageNotes());
            e.setProvider(ai.provider());
            e.setModelName(ai.modelName());
            e.setRawResponse(ai.rawResponse());
            e.setProcessingMs(processingMs);
            e.setCreatedAt(processedAt);
            for (RegionDto r : a.regions()) {
                AnalysisRegion region = new AnalysisRegion();
                region.setIdx(r.id());
                region.setLabel(r.label());
                region.setKind(r.kind());
                region.setPolygon(Arrays.stream(r.polygon()).map(p -> List.of(p[0], p[1])).toList());
                region.setAreaPercent(r.areaPercent());
                region.setConfidence(r.confidence());
                region.setReason(r.reason());
                e.addRegion(region);
            }
            return repository.save(e).getId();
        } catch (RuntimeException ex) {
            log.warn("Không lưu được kết quả phân tích vào DB, vẫn trả kết quả cho người dùng", ex);
            return UUID.randomUUID();
        }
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
