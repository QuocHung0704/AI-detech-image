package aidetectimage.hungtruong.analysis.dto;

public record RegionDto(
        int id,
        String label,
        double[][] polygon,
        double areaPercent,
        double confidence,
        String reason) {}
