package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.port.in.ListMyJoinRequests;
import com.pvpwow.lfg.application.port.in.ListMyJoinRequests.MyJoinRequest;
import com.pvpwow.lfg.domain.join.JoinRequestStatus;
import com.pvpwow.lfg.domain.listing.ListingStatus;
import com.pvpwow.lfg.domain.character.Specialization;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The requests the authenticated player has sent. The session is the only selector. */
@RestController
@RequestMapping("/api/join-requests/mine")
public final class MyJoinRequestsController {

    private final ListMyJoinRequests listMyJoinRequests;

    public MyJoinRequestsController(ListMyJoinRequests listMyJoinRequests) {
        this.listMyJoinRequests = listMyJoinRequests;
    }

    @GetMapping
    List<MyJoinRequestResponse> mine() {
        return listMyJoinRequests.list().stream().map(MyJoinRequestResponse::from).toList();
    }

    record MyJoinRequestResponse(
            UUID id,
            JoinRequestStatus status,
            Instant createdAt,
            Instant expiresAt,
            CharacterResponse requester,
            ListingSummary listing) {

        static MyJoinRequestResponse from(MyJoinRequest mine) {
            return new MyJoinRequestResponse(
                    mine.request().id().value(),
                    mine.request().status(),
                    mine.request().createdAt(),
                    mine.request().expiresAt(),
                    CharacterResponse.from(mine.requester()),
                    new ListingSummary(
                            mine.listing().id().value(),
                            WireParsing.bracketKey(mine.listing().bracket()),
                            mine.listing().spec(),
                            mine.listing().status(),
                            CharacterResponse.from(mine.listingCharacter())));
        }
    }

    record ListingSummary(UUID id, String bracket, Specialization spec,
                          ListingStatus status, CharacterResponse character) {
    }
}
