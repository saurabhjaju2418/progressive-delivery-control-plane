package dev.saurabh.delivery.service;

import dev.saurabh.delivery.api.*;
import dev.saurabh.delivery.domain.*;
import dev.saurabh.delivery.repo.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class ReleaseService {
    private final ReleaseRepository releases;
    private final MetricEvaluationRepository evaluations;

    public ReleaseService(ReleaseRepository r, MetricEvaluationRepository e) {
        releases = r; evaluations = e;
    }

    @Transactional
    public ReleaseView create(CreateReleaseRequest req) {
        int[] steps = RolloutPolicy.parseSteps(req.rolloutSteps());
        var d = RolloutPolicy.Thresholds.defaults();
        var t = new RolloutPolicy.Thresholds(
            req.minSamples() == null ? d.minSamples() : req.minSamples(),
            req.softErrorRate() == null ? d.softErrorRate() : req.softErrorRate(),
            req.hardErrorRate() == null ? d.hardErrorRate() : req.hardErrorRate(),
            req.softP95Ms() == null ? d.softP95Ms() : req.softP95Ms(),
            req.hardP95Ms() == null ? d.hardP95Ms() : req.hardP95Ms());
        t.validate();
        String joined = String.join(",", Arrays.stream(steps).mapToObj(String::valueOf).toList());
        return ReleaseView.of(releases.save(new Release(req.service().trim(), req.environment().trim(),
            req.artifactRef().trim(), joined, t, Boolean.TRUE.equals(req.requireApproval()), Instant.now())));
    }

    /** Backward-compatible capped list: same JSON array shape as before.
        No params = first page, max 100. ?page=0&size=20 pages through;
        size clamped to 1..100, page to >= 0. (No N+1 here: ReleaseView
        is built from the row itself, no per-row query.) */
    @Transactional(readOnly = true)
    public List<ReleaseView> list(int page, int size) {
        int p = Math.max(0, page);
        int s = Math.max(1, Math.min(size, 100));
        return releases.findAllByOrderByCreatedAtDesc(PageRequest.of(p, s))
                .getContent().stream().map(ReleaseView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<ReleaseView> list() { return list(0, 100); }

    @Transactional(readOnly = true)
    public ReleaseView get(UUID id) { return ReleaseView.of(load(id)); }

    @Transactional
    public ReleaseView start(UUID id) {
        Release r = load(id);
        if (r.status != ReleaseStatus.CREATED)
            throw new IllegalStateException("Only a newly created release can start. Current status: " + r.status);
        r.advanceOneStep(); // CREATED -> first step (e.g. 5%); single-step plan completes at 100
        return ReleaseView.of(r);
    }

    @Transactional
    public EvaluationView evaluate(UUID id, EvaluateMetricsRequest req) {
        Release r = load(id);
        if (r.status != ReleaseStatus.ACTIVE)
            throw new IllegalStateException("Metrics can be evaluated only for an ACTIVE release. Current status: "
                + r.status + ". Fix: resume it first if it is paused.");
        var outcome = RolloutPolicy.decide(r.thresholds(), req.errorRate(), req.latencyP95Ms(), req.sampleCount());
        Decision decision = outcome.decision();
        String reason = outcome.reason();
        if (decision == Decision.ROLLBACK) {
            r.status = ReleaseStatus.ROLLED_BACK; r.trafficPercent = 0; r.pendingApproval = false;
        } else if (decision == Decision.PAUSE) {
            r.status = ReleaseStatus.PAUSED;
        } else if (r.requireApproval) {
            decision = Decision.PAUSE;
            r.status = ReleaseStatus.PAUSED; r.pendingApproval = true;
            reason = "Healthy metrics, but this release requires human approval before advancing. "
                   + "Paused at " + r.trafficPercent + "% awaiting operator approval.";
        } else {
            r.advanceOneStep();
        }
        r.updatedAt = Instant.now();
        var saved = evaluations.save(new MetricEvaluation(r, req.errorRate(), req.latencyP95Ms(),
            req.sampleCount(), decision, reason, r.trafficPercent));
        return EvaluationView.of(saved);
    }

    @Transactional
    public ReleaseView pause(UUID id) {
        Release r = load(id);
        if (r.status != ReleaseStatus.ACTIVE)
            throw new IllegalStateException("Only an ACTIVE release can pause. Current status: " + r.status);
        r.status = ReleaseStatus.PAUSED; r.updatedAt = Instant.now();
        return ReleaseView.of(r);
    }

    @Transactional
    public ReleaseView resume(UUID id) {
        Release r = load(id);
        if (r.status != ReleaseStatus.PAUSED)
            throw new IllegalStateException("Only a PAUSED release can resume. Current status: " + r.status);
        if (r.pendingApproval)
            throw new IllegalStateException("Approval is pending for this release. Fix: approve the advance or roll back; resume would silently drop the approval gate.");
        r.status = ReleaseStatus.ACTIVE; r.updatedAt = Instant.now();
        return ReleaseView.of(r);
    }

    @Transactional
    public ReleaseView approve(UUID id) {
        Release r = load(id);
        if (!r.pendingApproval || r.status != ReleaseStatus.PAUSED)
            throw new IllegalStateException("No approval is pending for this release. Current status: " + r.status);
        r.pendingApproval = false;
        r.advanceOneStep();
        return ReleaseView.of(r);
    }

    @Transactional
    public ReleaseView rollback(UUID id) {
        Release r = load(id);
        if (r.status == ReleaseStatus.ROLLED_BACK || r.status == ReleaseStatus.COMPLETED)
            throw new IllegalStateException("Release is already " + r.status + " and cannot roll back.");
        r.status = ReleaseStatus.ROLLED_BACK; r.trafficPercent = 0; r.pendingApproval = false;
        r.updatedAt = Instant.now();
        evaluations.save(new MetricEvaluation(r, 0, 1, 1, Decision.ROLLBACK,
            "Manual rollback by operator. Traffic returned to 0%.", 0));
        return ReleaseView.of(r);
    }

    @Transactional(readOnly = true)
    public List<EvaluationView> history(UUID id) { return history(id, 0, 100); }

    @Transactional(readOnly = true)
    public List<EvaluationView> history(UUID id, int page, int size) {
        load(id);
        int p = Math.max(0, page);
        int s = Math.max(1, Math.min(size, 100));
        return evaluations.findByReleaseIdOrderByEvaluatedAtAsc(id, PageRequest.of(p, s))
                .getContent().stream().map(EvaluationView::of).toList();
    }

    private Release load(UUID id) {
        return releases.findById(id).orElseThrow(() -> new EntityNotFoundException("Release not found: " + id));
    }
}
