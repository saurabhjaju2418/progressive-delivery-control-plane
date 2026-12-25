package dev.saurabh.delivery.api;
import jakarta.validation.constraints.*;
public record CreateReleaseRequest(
    @NotBlank @Size(max=100) String service,
    @NotBlank @Size(max=80) String environment,
    @NotBlank @Size(max=240) String artifactRef,
    @NotBlank @Size(max=100) String rolloutSteps,
    Integer minSamples, Double softErrorRate, Double hardErrorRate,
    Integer softP95Ms, Integer hardP95Ms, Boolean requireApproval) {}
