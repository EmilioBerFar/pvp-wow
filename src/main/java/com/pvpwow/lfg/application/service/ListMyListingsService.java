package com.pvpwow.lfg.application.service;

import com.pvpwow.lfg.application.port.in.ListMyListings;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.PlayerListings;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** ListMyListings, orchestrated. The session is the only selector. */
public final class ListMyListingsService implements ListMyListings {

    private final Characters characters;
    private final PlayerListings listings;
    private final CurrentPlayerProvider currentPlayer;

    public ListMyListingsService(Characters characters, PlayerListings listings,
                                 CurrentPlayerProvider currentPlayer) {
        this.characters = Objects.requireNonNull(characters, "characters must not be null");
        this.listings = Objects.requireNonNull(listings, "listings must not be null");
        this.currentPlayer = Objects.requireNonNull(currentPlayer, "currentPlayer must not be null");
    }

    @Override
    public List<MyListing> list() {
        return listings.findByOwner(currentPlayer.currentPlayer()).stream()
                // A character deleted between the two reads takes its listings
                // with it: skip, do not fail.
                .map(listing -> characters.findById(listing.characterId())
                        .map(character -> new MyListing(listing, character)))
                .flatMap(Optional::stream)
                .toList();
    }
}
