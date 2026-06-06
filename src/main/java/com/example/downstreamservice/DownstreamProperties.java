package com.example.downstreamservice;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.downstream")
public record DownstreamProperties(
        @DefaultValue("0.0") double failRate,
        @DefaultValue("0") long latencyMs) {}
