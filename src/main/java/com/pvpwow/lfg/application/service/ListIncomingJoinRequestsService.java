package com.pvpwow.lfg.application.service;

import com.pvpwow.lfg.application.error.ResourceNotFoundException;
import com.pvpwow.lfg.application.port.in.ListIncomingJoinRequests;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.ListingJoinRequests;
import com.pvpwow.lfg.application.port.out.ListingLifecycle;
import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.listing.LfgListing;
import com.pvpwow.lfg.domain.listing.ListingId;
import com.pvpwow.lfg.domain.player.PlayerId;

import java.util.List;
import java.util.Objects;

/**
 * ListIncomingJoinRequests, orchestrated. Owner only: a missing listing and
 * somebody else's listing are the same answer.
 */
public final class ListIncomingJoinRequestsService implements ListIncomingJoinRequests {

    private final Characters characters;
    private final ListingLifecycle lifecycle;
    private final ListingJoinRequests joinRequests;
    private final CurrentPlayerProvider currentPlayer;

    public ListIncomingJoinRequestsService(Characters characters, ListingLifecycle lifecycle,
                                           ListingJoinRequests joinRequests,
                                           CurrentPlayerProvider currentPlayer) {
        this.characters = Objects.requireNonNull(characters, "characters must not be null");
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle must not be null");
        this.joinRequests = Objects.requireNonNull(joinRequests, "joinRequests must not be null");
        this.currentPlayer = Objects.requireNonNull(currentPlayer, "currentPlayer must not be null");
    }

    @Override
    public List<IncomingJoinRequest> list(ListingId listingId) {
        PlayerId caller = currentPlayer.currentPlayer();
        LfgListing listing = lifecycle.findListing(listingId)
                .filter(found -> isOwnedBy(found, caller))
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));

        return joinRequests.findByListing(listing.id()).stream()
                .map(request -> new IncomingJoinRequest(request,
                        characters.findById(request.requesterId()).orElseThrow()))
                .toList();
    }

    private boolean isOwnedBy(LfgListing listing, PlayerId caller) {
        return characters.findById(listing.characterId())
                .map(Character::ownerId)
                .filter(caller::equals)
                .isPresent();
    }
}
