package aidetectimage.hungtruong.analysis.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import aidetectimage.hungtruong.ai.Verdict;
import aidetectimage.hungtruong.analysis.dto.EvidenceDto;
import aidetectimage.hungtruong.risk.RiskLevel;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "analyses")
@Data
@NoArgsConstructor
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String mimeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel riskLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Verdict verdict;

    private double probability;

    private Double riskProbability;

    @Enumerated(EnumType.STRING)
    private RiskLevel aiRiskLevel;

    private double confidence;

    private double affectedAreaPercent;

    @Column(nullable = false)
    private String conclusion;

    private String explanation;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> recommendations = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<EvidenceDto> evidence = new ArrayList<>();

    private String imageNotes;

    @Column(nullable = false)
    private String provider;

    private String modelName;

    @JdbcTypeCode(SqlTypes.JSON)
    private String rawResponse;

    private int processingMs;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idx")
    private List<AnalysisRegion> regions = new ArrayList<>();

    public void addRegion(AnalysisRegion region) {
        region.setAnalysis(this);
        regions.add(region);
    }
}
