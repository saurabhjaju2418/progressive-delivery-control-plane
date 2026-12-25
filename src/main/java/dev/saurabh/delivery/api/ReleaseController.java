package dev.saurabh.delivery.api;

import dev.saurabh.delivery.service.ReleaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

/** Versioned API: /api/v1/... (Phase A+B). Writes require X-Role: operator.
 *  If the API_KEY environment variable is set, writes also need a matching
 *  X-Api-Key header (ApiKeyRateLimitFilter); unset = demo behaviour unchanged. */
@RestController
@RequestMapping("/api/v1/releases")
public class ReleaseController {
    private final ReleaseService service;
    public ReleaseController(ReleaseService s) { service = s; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ReleaseView create(@RequestHeader(value = "X-Role", required = false) String role,
                              @Valid @RequestBody CreateReleaseRequest r) {
        RoleGuard.requireOperator(role); return service.create(r);
    }
    @GetMapping public List<ReleaseView> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) { return service.list(page, size); }
    @GetMapping("/{id}") public ReleaseView get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping("/{id}/start")
    public ReleaseView start(@RequestHeader(value = "X-Role", required = false) String role, @PathVariable UUID id) {
        RoleGuard.requireOperator(role); return service.start(id);
    }
    @PostMapping("/{id}/metrics")
    public EvaluationView metrics(@RequestHeader(value = "X-Role", required = false) String role,
                                  @PathVariable UUID id, @Valid @RequestBody EvaluateMetricsRequest r) {
        RoleGuard.requireOperator(role); return service.evaluate(id, r);
    }
    @PostMapping("/{id}/pause")
    public ReleaseView pause(@RequestHeader(value = "X-Role", required = false) String role, @PathVariable UUID id) {
        RoleGuard.requireOperator(role); return service.pause(id);
    }
    @PostMapping("/{id}/resume")
    public ReleaseView resume(@RequestHeader(value = "X-Role", required = false) String role, @PathVariable UUID id) {
        RoleGuard.requireOperator(role); return service.resume(id);
    }
    @PostMapping("/{id}/approve")
    public ReleaseView approve(@RequestHeader(value = "X-Role", required = false) String role, @PathVariable UUID id) {
        RoleGuard.requireOperator(role); return service.approve(id);
    }
    @PostMapping("/{id}/rollback")
    public ReleaseView rollback(@RequestHeader(value = "X-Role", required = false) String role, @PathVariable UUID id) {
        RoleGuard.requireOperator(role); return service.rollback(id);
    }
    @GetMapping("/{id}/evaluations")
    public List<EvaluationView> history(@PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) { return service.history(id, page, size); }
}
