package dev.saurabh.delivery.api;
import dev.saurabh.delivery.domain.*;
import java.time.Instant; import java.util.*;
public record ReleaseView(UUID id, String service, String environment, String artifactRef,
    List<Integer> rolloutSteps, int stepIndex, int trafficPercent, ReleaseStatus status,
    int minSamples, double softErrorRate, double hardErrorRate, int softP95Ms, int hardP95Ms,
    boolean requireApproval, boolean pendingApproval, long version, Instant createdAt, Instant updatedAt) {
  public static ReleaseView of(Release r) {
    return new ReleaseView(r.id, r.service, r.environment, r.artifactRef,
      Arrays.stream(r.steps()).boxed().toList(), r.stepIndex, r.trafficPercent, r.status,
      r.minSamples, r.softErrorRate, r.hardErrorRate, r.softP95Ms, r.hardP95Ms,
      r.requireApproval, r.pendingApproval, r.version, r.createdAt, r.updatedAt);
  }
}
