package com.pvpwow.lfg.application.error;

/**
 * Battle.net refused or could not answer a request that has no honest
 * "empty" reading: the account listing. The REST edge answers 502.
 *
 * <p>WHY IT EXISTS: an expired token (401), a missing scope (403) and an
 * outage (5xx) used to look exactly like "this account has no characters",
 * and the player was told so. A 404 is an answer; these are failures, and
 * the player has to be able to tell them apart.
 */
public final class UpstreamUnavailableException extends RuntimeException {

    public UpstreamUnavailableException(String message) {
        super(message);
    }
}
