package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.error.ResourceNotFoundException;
import com.pvpwow.lfg.application.port.in.ListIncomingJoinRequests;
import com.pvpwow.lfg.application.port.in.ListIncomingJoinRequests.IncomingJoinRequest;
import com.pvpwow.lfg.domain.join.JoinRequestStatus;
import com.pvpwow.lfg.domain.listing.ListingId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings/{listingId}/join-requests")
public final class IncomingJoinRequestsController {

    private final ListIncomingJoinRequests listIncomingJoinRequests;

    public IncomingJoinRequestsController(ListIncomingJoinRequests listIncomingJoinRequests) {
        this.listIncomingJoinRequests = listIncomingJoinRequests;
    }

    @GetMapping
    List<IncomingJoinRequestResponse> incoming(@PathVariable String listingId) {
        return listIncomingJoinRequests.list(new ListingId(uuid(listingId))).stream()
                .map(IncomingJoinRequestResponse::from)
                .toList();
    }

    private static UUID uuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException malformed) {
            // Same 404 as a missing listing: no path reveals what exists.
            throw new ResourceNotFoundException("Listing not found");
        }
    }

    record IncomingJoinRequestResponse(
            UUID id,
            CharacterResponse requester,
            JoinRequestStatus status,
            Instant createdAt,
            Instant expiresAt) {

        static IncomingJoinRequestResponse from(IncomingJoinRequest incoming) {
            return new IncomingJoinRequestResponse(
                    incoming.request().id().value(),
                    CharacterResponse.from(incoming.requester()),
                    incoming.request().status(),
                    incoming.request().createdAt(),
                    incoming.request().expiresAt());
        }
    }
}
