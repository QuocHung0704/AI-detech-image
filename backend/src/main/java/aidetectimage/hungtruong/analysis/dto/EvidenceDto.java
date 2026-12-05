package aidetectimage.hungtruong.analysis.dto;

import aidetectimage.hungtruong.ai.Effect;

public record EvidenceDto(String sign, String detail, Effect effect, Integer regionId) {}
