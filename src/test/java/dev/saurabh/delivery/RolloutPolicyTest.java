package dev.saurabh.delivery;

import dev.saurabh.delivery.domain.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RolloutPolicyTest {
    private final RolloutPolicy.Thresholds t = RolloutPolicy.Thresholds.defaults();

    @Test void validSteps() {
        assertArrayEquals(new int[]{5,25,50,100}, RolloutPolicy.parseSteps("5, 25,50,100"));
        assertArrayEquals(new int[]{100}, RolloutPolicy.parseSteps("100"));
    }
    @Test void stepsMustEndAt100() {
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps("5,25,50"));
    }
    @Test void stepsMustStrictlyIncrease() {
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps("25,25,100"));
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps("50,25,100"));
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps("0,100"));
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps("5,101,100"));
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps("five,100"));
        assertThrows(IllegalArgumentException.class, () -> RolloutPolicy.parseSteps(""));
    }
    @Test void healthyAdvances() {
        var o = RolloutPolicy.decide(t, 0.004, 420, 1500);
        assertEquals(Decision.ADVANCE, o.decision());
        assertTrue(o.reason().contains("Healthy"));
    }
    @Test void lowSamplePausesEvenWhenHealthy() {
        var o = RolloutPolicy.decide(t, 0.001, 300, 40);
        assertEquals(Decision.PAUSE, o.decision());
        assertTrue(o.reason().contains("40"));
    }
    @Test void lowSampleBoundary99vs100() {
        assertEquals(Decision.PAUSE, RolloutPolicy.decide(t, 0.001, 300, 99).decision());
        assertEquals(Decision.ADVANCE, RolloutPolicy.decide(t, 0.001, 300, 100).decision());
    }
    @Test void softWarningPauses() {
        assertEquals(Decision.PAUSE, RolloutPolicy.decide(t, 0.025, 800, 1500).decision());
        assertEquals(Decision.PAUSE, RolloutPolicy.decide(t, 0.01, 1000, 1500).decision());
        assertEquals(Decision.PAUSE, RolloutPolicy.decide(t, 0.02, 500, 1500).decision());
    }
    @Test void hardFailureRollsBack() {
        assertEquals(Decision.ROLLBACK, RolloutPolicy.decide(t, 0.06, 900, 1500).decision());
        assertEquals(Decision.ROLLBACK, RolloutPolicy.decide(t, 0.01, 1500, 1500).decision());
        assertEquals(Decision.ROLLBACK, RolloutPolicy.decide(t, 0.05, 500, 1500).decision());
    }
    @Test void justBelowSoftAdvances() {
        assertEquals(Decision.ADVANCE, RolloutPolicy.decide(t, 0.0199, 999, 1500).decision());
    }
    @Test void customThresholdsRespected() {
        var custom = new RolloutPolicy.Thresholds(10, 0.10, 0.20, 2000, 3000);
        assertEquals(Decision.ADVANCE, RolloutPolicy.decide(custom, 0.06, 1500, 50).decision());
    }
    @Test void invalidThresholdsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> new RolloutPolicy.Thresholds(100, 0.05, 0.05, 1000, 1500).validate());
        assertThrows(IllegalArgumentException.class,
            () -> new RolloutPolicy.Thresholds(0, 0.02, 0.05, 1000, 1500).validate());
        assertThrows(IllegalArgumentException.class,
            () -> new RolloutPolicy.Thresholds(100, 0.02, 0.05, 1500, 1000).validate());
    }
}
