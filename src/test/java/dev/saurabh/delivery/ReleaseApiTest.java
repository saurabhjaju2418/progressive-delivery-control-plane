package dev.saurabh.delivery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReleaseApiTest {
    @Autowired MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    private String create(String extra) throws Exception {
        String body = "{\"service\":\"checkout\",\"environment\":\"staging\","
            + "\"artifactRef\":\"sha256:demo\",\"rolloutSteps\":\"5,25,50,100\"" + extra + "}";
        var res = mvc.perform(post("/api/v1/releases").header("X-Role","operator")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("CREATED"))
            .andExpect(jsonPath("$.trafficPercent").value(0))
            .andReturn();
        return json.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }
    private void act(String id, String action) throws Exception {
        mvc.perform(post("/api/v1/releases/" + id + "/" + action).header("X-Role","operator"))
           .andExpect(status().isOk());
    }
    private void metrics(String id, String body, String decision) throws Exception {
        mvc.perform(post("/api/v1/releases/" + id + "/metrics").header("X-Role","operator")
                .contentType(MediaType.APPLICATION_JSON).content(body))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.decision").value(decision))
           .andExpect(jsonPath("$.reason").isNotEmpty());
    }

    @Test void fullLifecycleAdvancePauseResumeRollbackHistory() throws Exception {
        String id = create("");
        act(id, "start");
        mvc.perform(get("/api/v1/releases/" + id)).andExpect(jsonPath("$.trafficPercent").value(5));
        metrics(id, "{\"errorRate\":0.004,\"latencyP95Ms\":420,\"sampleCount\":1500}", "ADVANCE"); // 5->25
        mvc.perform(get("/api/v1/releases/" + id)).andExpect(jsonPath("$.trafficPercent").value(25));
        metrics(id, "{\"errorRate\":0.025,\"latencyP95Ms\":800,\"sampleCount\":1500}", "PAUSE");
        mvc.perform(get("/api/v1/releases/" + id)).andExpect(jsonPath("$.status").value("PAUSED"));
        // metrics while paused -> 409 with fix hint
        mvc.perform(post("/api/v1/releases/" + id + "/metrics").header("X-Role","operator")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"errorRate\":0.001,\"latencyP95Ms\":300,\"sampleCount\":1500}"))
           .andExpect(status().isConflict());
        act(id, "resume");
        metrics(id, "{\"errorRate\":0.06,\"latencyP95Ms\":900,\"sampleCount\":1500}", "ROLLBACK");
        mvc.perform(get("/api/v1/releases/" + id))
           .andExpect(jsonPath("$.status").value("ROLLED_BACK"))
           .andExpect(jsonPath("$.trafficPercent").value(0));
        // history immutable + ordered, 3 decisions with reasons
        mvc.perform(get("/api/v1/releases/" + id + "/evaluations"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.length()").value(3))
           .andExpect(jsonPath("$[0].decision").value("ADVANCE"))
           .andExpect(jsonPath("$[2].decision").value("ROLLBACK"));
    }

    @Test void lowSamplePausesAndCompletionAt100() throws Exception {
        String id = create("");
        act(id, "start");
        metrics(id, "{\"errorRate\":0.001,\"latencyP95Ms\":300,\"sampleCount\":40}", "PAUSE");
        act(id, "resume");
        for (int i = 0; i < 3; i++)
            metrics(id, "{\"errorRate\":0.004,\"latencyP95Ms\":420,\"sampleCount\":1500}", "ADVANCE");
        mvc.perform(get("/api/v1/releases/" + id))
           .andExpect(jsonPath("$.status").value("COMPLETED"))
           .andExpect(jsonPath("$.trafficPercent").value(100));
    }

    @Test void viewerCannotWriteButCanRead() throws Exception {
        String id = create("");
        mvc.perform(post("/api/v1/releases/" + id + "/start").header("X-Role","viewer"))
           .andExpect(status().isForbidden())
           .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("read-only")));
        mvc.perform(post("/api/v1/releases/" + id + "/start")) // no role = viewer
           .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/releases/" + id).header("X-Role","viewer"))
           .andExpect(status().isOk());
        mvc.perform(get("/api/v1/releases")).andExpect(status().isOk());
    }

    @Test void invalidStepsAndPolicyRejected() throws Exception {
        mvc.perform(post("/api/v1/releases").header("X-Role","operator")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"service\":\"s\",\"environment\":\"staging\",\"artifactRef\":\"a\",\"rolloutSteps\":\"5,25\"}"))
           .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/releases").header("X-Role","operator")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"service\":\"s\",\"environment\":\"staging\",\"artifactRef\":\"a\",\"rolloutSteps\":\"5,100\",\"softErrorRate\":0.09,\"hardErrorRate\":0.05}"))
           .andExpect(status().isBadRequest());
    }

    @Test void approvalGateHoldsThenApproveAdvances() throws Exception {
        String id = create(",\"requireApproval\":true");
        act(id, "start");
        metrics(id, "{\"errorRate\":0.004,\"latencyP95Ms\":420,\"sampleCount\":1500}", "PAUSE");
        mvc.perform(get("/api/v1/releases/" + id))
           .andExpect(jsonPath("$.pendingApproval").value(true))
           .andExpect(jsonPath("$.trafficPercent").value(5));
        act(id, "approve");
        mvc.perform(get("/api/v1/releases/" + id))
           .andExpect(jsonPath("$.trafficPercent").value(25))
           .andExpect(jsonPath("$.pendingApproval").value(false));
    }

    @Test void resumeCannotDropPendingApproval() throws Exception {
        String id = create(",\"requireApproval\":true");
        act(id, "start");
        metrics(id, "{\"errorRate\":0.004,\"latencyP95Ms\":420,\"sampleCount\":1500}", "PAUSE");
        mvc.perform(post("/api/v1/releases/" + id + "/resume").header("X-Role","operator"))
           .andExpect(status().isConflict());
        mvc.perform(get("/api/v1/releases/" + id))
           .andExpect(jsonPath("$.pendingApproval").value(true));
        act(id, "approve");
        mvc.perform(get("/api/v1/releases/" + id))
           .andExpect(jsonPath("$.trafficPercent").value(25));
    }

    @Test void manualPauseRollbackAndResumeRules() throws Exception {
        String id = create("");
        mvc.perform(post("/api/v1/releases/" + id + "/resume").header("X-Role","operator"))
           .andExpect(status().isConflict());
        act(id, "start"); act(id, "pause"); act(id, "resume"); act(id, "rollback");
        mvc.perform(get("/api/v1/releases/" + id + "/evaluations"))
           .andExpect(jsonPath("$[0].reason").value(org.hamcrest.Matchers.containsString("Manual rollback")));
        mvc.perform(post("/api/v1/releases/" + id + "/rollback").header("X-Role","operator"))
           .andExpect(status().isConflict());
    }

    @Test void unknownRelease404() throws Exception {
        mvc.perform(get("/api/v1/releases/00000000-0000-0000-0000-000000000000"))
           .andExpect(status().isNotFound());
    }

    @Test void listIsPaginatedAndCapped() throws Exception {
        create("");
        mvc.perform(get("/api/v1/releases?page=0&size=1"))
           .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/releases?size=100000")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/releases")).andExpect(status().isOk());
    }
}
