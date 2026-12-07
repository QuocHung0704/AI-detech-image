package aidetectimage.hungtruong.analysis.dto;

import java.time.Instant;
import java.util.List;

import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.risk.RiskLevel;

public record AnalysisResult(
        String id,
        String imageUrl,
        String fileName,
        RiskLevel riskLevel,
        double confidence,
        double affectedAreaPercent,
        List<RegionDto> regions,
        String conclusion,
        List<String> recommendations,
        long processingMs,
        Instant processedAt,
        Verdict verdict,
        double probability,
        double riskProbability,
        String explanation,
        List<EvidenceDto> evidence,
        String imageNotes,
        boolean backupAi) {}
