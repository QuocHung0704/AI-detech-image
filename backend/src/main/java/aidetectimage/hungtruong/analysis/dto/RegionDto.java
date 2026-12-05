package aidetectimage.hungtruong.analysis.dto;

import aidetectimage.hungtruong.ai.RegionKind;

public record RegionDto(
        int id,
        String label,
        RegionKind kind,
        double[][] polygon,
        double areaPercent,
        double confidence,
        String reason) {}
