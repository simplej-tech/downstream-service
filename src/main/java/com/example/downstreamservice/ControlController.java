package com.example.downstreamservice;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test/demo control surface to flip the downstream into failing mode and back, so circuit-breaker
 * scenarios can be driven deterministically.
 */
@RestController
@RequestMapping("/control")
public class ControlController {

    private final FailureToggle toggle;

    public ControlController(FailureToggle toggle) {
        this.toggle = toggle;
    }

    @PostMapping("/fail")
    public void fail() {
        toggle.setFailing(true);
    }

    @PostMapping("/ok")
    public void ok() {
        toggle.setFailing(false);
    }
}
