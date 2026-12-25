package dev.saurabh.delivery.domain;

/** Pure decision logic: same inputs always give the same decision + plain-English reason. */
public final class RolloutPolicy {
    private RolloutPolicy() {}

    public record Thresholds(int minSamples, double softErrorRate, double hardErrorRate,
                             int softP95Ms, int hardP95Ms) {
        public static Thresholds defaults() { return new Thresholds(100, 0.02, 0.05, 1000, 1500); }
        public void validate() {
            if (minSamples < 1) throw new IllegalArgumentException("minSamples must be at least 1. Fix: enter 100 or more.");
            if (softErrorRate < 0 || hardErrorRate > 1 || softErrorRate >= hardErrorRate)
                throw new IllegalArgumentException("Error thresholds must satisfy 0 <= soft < hard <= 1. Fix: e.g. soft 0.02, hard 0.05.");
            if (softP95Ms < 1 || softP95Ms >= hardP95Ms)
                throw new IllegalArgumentException("p95 thresholds must satisfy 1 <= soft < hard. Fix: e.g. soft 1000, hard 1500.");
        }
    }

    public record Outcome(Decision decision, String reason) {}

    public static int[] parseSteps(String raw) {
        if (raw == null || raw.isBlank())
            throw new IllegalArgumentException("Rollout steps are required. Fix: enter e.g. 5,25,50,100.");
        int[] steps;
        try {
            steps = java.util.Arrays.stream(raw.split(",")).map(String::trim)
                    .mapToInt(Integer::parseInt).toArray();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Rollout steps must be comma-separated whole percentages. Fix: enter e.g. 5,25,50,100.");
        }
        if (steps.length == 0 || steps[steps.length - 1] != 100)
            throw new IllegalArgumentException("Rollout steps must end at 100. Fix: make the last step 100.");
        int prev = 0;
        for (int s : steps) {
            if (s <= prev || s > 100)
                throw new IllegalArgumentException("Rollout steps must strictly increase between 1 and 100. Fix: e.g. 5,25,50,100.");
            prev = s;
        }
        return steps;
    }

    public static Outcome decide(Thresholds t, double errorRate, int p95Ms, int sampleCount) {
        if (sampleCount < t.minSamples())
            return new Outcome(Decision.PAUSE,
                "Only " + sampleCount + " samples observed, below the minimum " + t.minSamples()
                + ". Paused: not enough evidence to advance safely.");
        if (errorRate >= t.hardErrorRate() || p95Ms >= t.hardP95Ms())
            return new Outcome(Decision.ROLLBACK,
                "Hard threshold breached (error rate " + pct(errorRate) + ", p95 " + p95Ms
                + " ms; limits " + pct(t.hardErrorRate()) + " / " + t.hardP95Ms() + " ms). Rolled back to 0%.");
        if (errorRate >= t.softErrorRate() || p95Ms >= t.softP95Ms())
            return new Outcome(Decision.PAUSE,
                "Soft threshold exceeded (error rate " + pct(errorRate) + ", p95 " + p95Ms
                + " ms; soft limits " + pct(t.softErrorRate()) + " / " + t.softP95Ms() + " ms). Paused for review.");
        return new Outcome(Decision.ADVANCE,
            "Healthy: error rate " + pct(errorRate) + " and p95 " + p95Ms + " ms over " + sampleCount
            + " samples are within policy. Advanced one step.");
    }

    private static String pct(double v) { return String.format(java.util.Locale.ROOT, "%.2f%%", v * 100); }
}
