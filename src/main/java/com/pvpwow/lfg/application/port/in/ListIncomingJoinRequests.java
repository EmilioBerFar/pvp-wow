package com.pvpwow.lfg.application.port.in;

import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.join.JoinRequest;
import com.pvpwow.lfg.domain.listing.ListingId;

import java.util.List;

/** The join requests aimed at one of the caller's own listings, oldest first. */
public interface ListIncomingJoinRequests {

    List<IncomingJoinRequest> list(ListingId listingId);

    record IncomingJoinRequest(JoinRequest request, Character requester) {
    }
}
