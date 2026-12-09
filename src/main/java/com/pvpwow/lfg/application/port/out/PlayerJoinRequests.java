package com.pvpwow.lfg.application.port.out;

import com.pvpwow.lfg.domain.join.JoinRequest;
import com.pvpwow.lfg.domain.player.PlayerId;

import java.util.List;

/**
 * Driven port: the requests a player has sent. Apart from
 * {@link ListingLifecycle} because it only reads.
 */
public interface PlayerJoinRequests {

    /** Every status, newest first and then by id, in SQL. */
    List<JoinRequest> findBySender(PlayerId sender);
}
