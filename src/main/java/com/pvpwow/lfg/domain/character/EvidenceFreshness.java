package com.pvpwow.lfg.domain.character;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * The one freshness policy of observed evidence (gear and ratings): older
 * than the window is stale. Shared by every read that labels evidence, so the
 * threshold lives in exactly one place.
 */
public final class EvidenceFreshness {

    public static final Duration MAX_AGE = Duration.ofDays(30);

    private EvidenceFreshness() {
    }

    /** Evidence observed before this instant is stale. */
    public static Instant freshAfter(Instant now) {
        return Objects.requireNonNull(now, "now must not be null").minus(MAX_AGE);
    }

    public static boolean isStale(Instant observedAt, Instant now) {
        return Objects.requireNonNull(observedAt, "observedAt must not be null")
                .isBefore(freshAfter(now));
    }
}
