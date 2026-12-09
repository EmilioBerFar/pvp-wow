package com.pvpwow.lfg.application.port.in;

import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.join.JoinRequest;
import com.pvpwow.lfg.domain.listing.LfgListing;

import java.util.List;

/** The join requests the caller has sent, across listings, newest first. */
public interface ListMyJoinRequests {

    List<MyJoinRequest> list();

    /**
     * A request with the character that sent it, the listing it asked for
     * and that listing's character (who to contact if it was accepted).
     */
    record MyJoinRequest(JoinRequest request, Character requester,
                         LfgListing listing, Character listingCharacter) {
    }
}
