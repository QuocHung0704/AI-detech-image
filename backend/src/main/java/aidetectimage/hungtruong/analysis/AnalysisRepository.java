package aidetectimage.hungtruong.analysis;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import aidetectimage.hungtruong.analysis.entity.Analysis;

public interface AnalysisRepository extends JpaRepository<Analysis, UUID> {
}
