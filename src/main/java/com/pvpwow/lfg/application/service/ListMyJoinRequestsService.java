package com.pvpwow.lfg.application.service;

import com.pvpwow.lfg.application.port.in.ListMyJoinRequests;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.ListingLifecycle;
import com.pvpwow.lfg.application.port.out.PlayerJoinRequests;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * ListMyJoinRequests, orchestrated. The session is the only selector: the
 * caller never names a player.
 */
public final class ListMyJoinRequestsService implements ListMyJoinRequests {

    private final Characters characters;
    private final ListingLifecycle lifecycle;
    private final PlayerJoinRequests joinRequests;
    private final CurrentPlayerProvider currentPlayer;

    public ListMyJoinRequestsService(Characters characters, ListingLifecycle lifecycle,
                                     PlayerJoinRequests joinRequests,
                                     CurrentPlayerProvider currentPlayer) {
        this.characters = Objects.requireNonNull(characters, "characters must not be null");
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle must not be null");
        this.joinRequests = Objects.requireNonNull(joinRequests, "joinRequests must not be null");
        this.currentPlayer = Objects.requireNonNull(currentPlayer, "currentPlayer must not be null");
    }

    @Override
    public List<MyJoinRequest> list() {
        return joinRequests.findBySender(currentPlayer.currentPlayer()).stream()
                .map(request -> {
                    var requester = characters.findById(request.requesterId()).orElseThrow();
                    // A listing the retention sweep deleted between the two
                    // reads takes its requests with it: skip, do not fail.
                    return lifecycle.findListing(request.listingId())
                            .flatMap(listing -> characters.findById(listing.characterId())
                                    .map(owner -> new MyJoinRequest(
                                            request, requester, listing, owner)));
                })
                .flatMap(Optional::stream)
                .toList();
    }
}
