package com.example.downstreamservice;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Deterministic failure switch for tests/demos. When on, every endpoint returns 503 so a consumer's
 * circuit breaker opens predictably (vs. the probabilistic {@code app.downstream.fail-rate}).
 */
@Component
public class FailureToggle {

    private final AtomicBoolean failing = new AtomicBoolean(false);

    public void setFailing(boolean value) {
        failing.set(value);
    }

    public boolean isFailing() {
        return failing.get();
    }
}
