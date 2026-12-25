package dev.saurabh.delivery.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "releases", indexes = @Index(name = "idx_release_env_created", columnList = "environment,created_at"))
public class Release {
    @Id public UUID id;
    @Column(nullable = false, length = 100) public String service;
    @Column(nullable = false, length = 80) public String environment;
    @Column(name = "artifact_ref", nullable = false, length = 240) public String artifactRef;
    @Column(name = "rollout_steps", nullable = false, length = 100) public String rolloutSteps;
    @Column(name = "step_index", nullable = false) public int stepIndex;
    @Column(name = "traffic_percent", nullable = false) public int trafficPercent;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) public ReleaseStatus status;
    @Column(name = "min_samples", nullable = false) public int minSamples;
    @Column(name = "soft_error_rate", nullable = false) public double softErrorRate;
    @Column(name = "hard_error_rate", nullable = false) public double hardErrorRate;
    @Column(name = "soft_p95_ms", nullable = false) public int softP95Ms;
    @Column(name = "hard_p95_ms", nullable = false) public int hardP95Ms;
    @Column(name = "require_approval", nullable = false) public boolean requireApproval;
    @Column(name = "pending_approval", nullable = false) public boolean pendingApproval;
    @Version public long version;
    @Column(name = "created_at", nullable = false) public Instant createdAt;
    @Column(name = "updated_at", nullable = false) public Instant updatedAt;

    protected Release() {}

    public Release(String service, String env, String artifact, String steps,
                   RolloutPolicy.Thresholds t, boolean requireApproval, Instant now) {
        id = UUID.randomUUID(); this.service = service; environment = env; artifactRef = artifact;
        rolloutSteps = steps; stepIndex = -1; trafficPercent = 0; status = ReleaseStatus.CREATED;
        minSamples = t.minSamples(); softErrorRate = t.softErrorRate(); hardErrorRate = t.hardErrorRate();
        softP95Ms = t.softP95Ms(); hardP95Ms = t.hardP95Ms(); this.requireApproval = requireApproval;
        pendingApproval = false; createdAt = now; updatedAt = now;
    }

    public int[] steps() { return RolloutPolicy.parseSteps(rolloutSteps); }
    public RolloutPolicy.Thresholds thresholds() {
        return new RolloutPolicy.Thresholds(minSamples, softErrorRate, hardErrorRate, softP95Ms, hardP95Ms);
    }
    /** Move to next step; returns new traffic %. Caller sets status. */
    public int advanceOneStep() {
        int[] s = steps();
        stepIndex = Math.min(stepIndex + 1, s.length - 1);
        trafficPercent = s[stepIndex];
        if (trafficPercent == 100) status = ReleaseStatus.COMPLETED; else status = ReleaseStatus.ACTIVE;
        updatedAt = Instant.now();
        return trafficPercent;
    }
}
