package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.port.in.ListMyListings;
import com.pvpwow.lfg.application.port.in.ListMyListings.MyListing;
import com.pvpwow.lfg.domain.character.Specialization;
import com.pvpwow.lfg.domain.listing.ListingStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The listings the authenticated player owns. The session is the only selector. */
@RestController
@RequestMapping("/api/listings/mine")
public final class MyListingsController {

    private final ListMyListings listMyListings;

    public MyListingsController(ListMyListings listMyListings) {
        this.listMyListings = listMyListings;
    }

    @GetMapping
    List<MyListingResponse> mine() {
        return listMyListings.list().stream().map(MyListingResponse::from).toList();
    }

    record MyListingResponse(
            UUID id,
            String bracket,
            Specialization spec,
            ListingStatus status,
            Instant createdAt,
            Instant expiresAt,
            CharacterResponse character) {

        static MyListingResponse from(MyListing mine) {
            return new MyListingResponse(
                    mine.listing().id().value(),
                    WireParsing.bracketKey(mine.listing().bracket()),
                    mine.listing().spec(),
                    mine.listing().status(),
                    mine.listing().createdAt(),
                    mine.listing().expiresAt(),
                    CharacterResponse.from(mine.character()));
        }
    }
}
