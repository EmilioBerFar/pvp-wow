package com.pvpwow.lfg.application.port.in;

import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.listing.LfgListing;

import java.util.List;

/** The listings the caller owns, in every status, newest first. */
public interface ListMyListings {

    List<MyListing> list();

    /** A listing with the character it is published for. */
    record MyListing(LfgListing listing, Character character) {
    }
}
