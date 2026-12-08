package com.pvpwow.lfg.application.port.out;

import com.pvpwow.lfg.domain.join.JoinRequest;
import com.pvpwow.lfg.domain.listing.ListingId;

import java.util.List;

/**
 * Driven port: the requests aimed at a listing. Apart from
 * {@link ListingLifecycle} because it only reads.
 */
public interface ListingJoinRequests {

    /** Every status, ordered by creation time and then by id, in SQL. */
    List<JoinRequest> findByListing(ListingId listingId);
}
