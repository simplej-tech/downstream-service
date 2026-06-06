package com.example.downstreamservice.model;

/**
 * Wire DTO used as the @RequestBody of POST /process. Mirrors the producer/consumer schema across
 * the ecosystem (id, destination, payload).
 */
public record RequestMessage(String id, String destination, String payload) {
}
