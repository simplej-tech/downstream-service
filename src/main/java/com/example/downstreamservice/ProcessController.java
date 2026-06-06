package com.example.downstreamservice;

import com.example.downstreamservice.model.RequestMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Stand-in backend for all three downstream clients. {@code /process} is the bio target,
 * {@code /match} and {@code /social} back the OpenAPI clients. Failures can be forced
 * deterministically via {@link FailureToggle} (503) or probabilistically via {@code app.downstream.fail-rate}.
 */
@RestController
@EnableConfigurationProperties(DownstreamProperties.class)
public class ProcessController {

    private static final Logger log = LoggerFactory.getLogger(ProcessController.class);

    private final DownstreamProperties props;
    private final FailureToggle toggle;

    public ProcessController(DownstreamProperties props, FailureToggle toggle) {
        this.props = props;
        this.toggle = toggle;
    }

    @PostMapping("/process")
    public ProcessResponse process(@RequestBody RequestMessage message) {
        guard(message.id());
        log.info("processed id={} destination={}", message.id(), message.destination());
        return new ProcessResponse(message.id(), "ok");
    }

    @PostMapping("/match")
    public MatchResult match(@RequestBody MatchRequest request) {
        guard(request.id());
        log.info("matched id={} query={}", request.id(), request.query());
        return new MatchResult(request.id(), "ok", 0.92);
    }

    @PostMapping("/social")
    public SocialResult social(@RequestBody SocialRequest request) {
        guard(request.id());
        log.info("social id={} handle={}", request.id(), request.handle());
        return new SocialResult(request.id(), "ok", 1234L);
    }

    private void guard(String id) {
        if (toggle.isFailing()) {
            log.warn("forced failure for id={}", id);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "forced downstream failure");
        }
        if (props.latencyMs() > 0) {
            try {
                Thread.sleep(props.latencyMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "interrupted");
            }
        }
        if (props.failRate() > 0 && ThreadLocalRandom.current().nextDouble() < props.failRate()) {
            log.warn("simulated failure for id={}", id);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "simulated downstream failure");
        }
    }

    public record ProcessResponse(String id, String status) {}

    public record MatchRequest(String id, String query) {}

    public record MatchResult(String id, String status, Double score) {}

    public record SocialRequest(String id, String handle) {}

    public record SocialResult(String id, String status, Long reach) {}
}
