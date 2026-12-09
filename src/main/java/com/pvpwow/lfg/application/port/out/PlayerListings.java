package com.pvpwow.lfg.application.port.out;

import com.pvpwow.lfg.domain.listing.LfgListing;
import com.pvpwow.lfg.domain.player.PlayerId;

import java.util.List;

/** Driven port: the listings a player owns, through their characters. Read only. */
public interface PlayerListings {

    /** Every status, newest first and then by id, in SQL. */
    List<LfgListing> findByOwner(PlayerId owner);
}
