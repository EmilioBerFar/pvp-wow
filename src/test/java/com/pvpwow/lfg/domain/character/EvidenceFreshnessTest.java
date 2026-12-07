package com.pvpwow.lfg.domain.character;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class EvidenceFreshnessTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Test
    void evidenceExactlyAtTheLimitIsStillFresh() {
        assertThat(EvidenceFreshness.isStale(NOW.minus(EvidenceFreshness.MAX_AGE), NOW)).isFalse();
    }

    @Test
    void evidenceOlderThanTheWindowIsStale() {
        assertThat(EvidenceFreshness.isStale(
                NOW.minus(EvidenceFreshness.MAX_AGE).minusSeconds(1), NOW)).isTrue();
    }
}
