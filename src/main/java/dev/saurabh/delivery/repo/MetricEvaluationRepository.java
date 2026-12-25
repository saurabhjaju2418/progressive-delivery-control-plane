package dev.saurabh.delivery.repo;
import dev.saurabh.delivery.domain.MetricEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.util.UUID;
public interface MetricEvaluationRepository extends JpaRepository<MetricEvaluation, UUID> {
    Page<MetricEvaluation> findByReleaseIdOrderByEvaluatedAtAsc(UUID releaseId, Pageable pageable);
}
