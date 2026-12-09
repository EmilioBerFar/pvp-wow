package com.pvpwow.lfg.adapters;

import com.pvpwow.lfg.application.port.in.AcceptJoinRequest;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations;
import com.pvpwow.lfg.application.port.in.GetCharacter;
import com.pvpwow.lfg.application.port.in.GetCurrentPlayer;
import com.pvpwow.lfg.application.port.in.ImportCharacters;
import com.pvpwow.lfg.application.port.in.ListIncomingJoinRequests;
import com.pvpwow.lfg.application.port.in.ListMyCharacters;
import com.pvpwow.lfg.application.port.in.PublishListing;
import com.pvpwow.lfg.application.port.in.RejectJoinRequest;
import com.pvpwow.lfg.application.port.in.RequestToJoin;
import com.pvpwow.lfg.application.port.in.RunRetentionSweep;
import com.pvpwow.lfg.application.port.in.SearchBoard;
import com.pvpwow.lfg.application.port.in.SignInWithBattleNet;
import com.pvpwow.lfg.application.port.in.WithdrawJoinRequest;
import com.pvpwow.lfg.application.port.in.WithdrawListing;
import com.pvpwow.lfg.application.port.out.BattleNetCharacters;
import com.pvpwow.lfg.application.port.out.BoardListings;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.in.ListMyJoinRequests;
import com.pvpwow.lfg.application.port.in.ListMyListings;
import com.pvpwow.lfg.application.port.out.PlayerListings;
import com.pvpwow.lfg.application.service.ListMyListingsService;
import com.pvpwow.lfg.application.port.out.ListingJoinRequests;
import com.pvpwow.lfg.application.port.out.PlayerJoinRequests;
import com.pvpwow.lfg.application.service.ListMyJoinRequestsService;
import com.pvpwow.lfg.application.port.out.ListingLifecycle;
import com.pvpwow.lfg.application.port.out.ListingRetention;
import com.pvpwow.lfg.application.port.out.Listings;
import com.pvpwow.lfg.application.port.out.OwnedCharacters;
import com.pvpwow.lfg.application.port.out.Players;
import com.pvpwow.lfg.application.port.out.Seasons;
import com.pvpwow.lfg.application.service.AcceptJoinRequestService;
import com.pvpwow.lfg.application.service.DeclareSpecializationsService;
import com.pvpwow.lfg.application.service.GetCharacterService;
import com.pvpwow.lfg.application.service.GetCurrentPlayerService;
import com.pvpwow.lfg.application.service.ImportCharactersService;
import com.pvpwow.lfg.application.service.ListIncomingJoinRequestsService;
import com.pvpwow.lfg.application.service.ListMyCharactersService;
import com.pvpwow.lfg.application.service.PublishListingService;
import com.pvpwow.lfg.application.service.RejectJoinRequestService;
import com.pvpwow.lfg.application.service.RequestToJoinService;
import com.pvpwow.lfg.application.service.RetentionSweepService;
import com.pvpwow.lfg.application.service.SearchBoardService;
import com.pvpwow.lfg.application.service.SignInWithBattleNetService;
import com.pvpwow.lfg.application.service.WithdrawJoinRequestService;
import com.pvpwow.lfg.application.service.WithdrawListingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/**
 * Composition root of the adapters: the ONLY place where a framework-free
 * application service becomes a Spring bean. It speaks PORTS, not adapter
 * classes — the wiring never names an implementation.
 */
@Configuration
public class WiringConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    ImportCharacters importCharacters(BattleNetCharacters battleNet,
                                      Characters characters,
                                      CurrentPlayerProvider currentPlayer,
                                      Clock clock) {
        return new ImportCharactersService(battleNet, characters, currentPlayer, clock);
    }

    @Bean
    DeclareSpecializations declareSpecializations(Characters characters,
                                                  Listings listings,
                                                  CurrentPlayerProvider currentPlayer,
                                                  Clock clock) {
        return new DeclareSpecializationsService(characters, listings, currentPlayer, clock);
    }

    @Bean
    SignInWithBattleNet signInWithBattleNet(Players players) {
        return new SignInWithBattleNetService(players);
    }

    @Bean
    GetCurrentPlayer getCurrentPlayer(Players players, CurrentPlayerProvider currentPlayer) {
        return new GetCurrentPlayerService(players, currentPlayer);
    }

    @Bean
    GetCharacter getCharacter(Characters characters, CurrentPlayerProvider currentPlayer) {
        return new GetCharacterService(characters, currentPlayer);
    }

    @Bean
    ListMyCharacters listMyCharacters(OwnedCharacters owned, CurrentPlayerProvider currentPlayer,
                                      Clock clock) {
        return new ListMyCharactersService(owned, currentPlayer, clock);
    }

    @Bean
    PublishListing publishListing(Characters characters,
                                  Listings listings,
                                  CurrentPlayerProvider currentPlayer,
                                  Clock clock,
                                  @Value("${pvp.listing-ttl}") Duration listingTtl) {
        // Fail fast: a zero or negative TTL would publish listings that are
        // already due. A misconfiguration must kill the boot, not the first
        // request.
        if (listingTtl.isZero() || listingTtl.isNegative()) {
            throw new IllegalStateException(
                    "pvp.listing-ttl must be positive, got: " + listingTtl);
        }
        return new PublishListingService(characters, listings, currentPlayer, clock, listingTtl);
    }

    @Bean
    SearchBoard searchBoard(BoardListings boardListings, Seasons seasons, Clock clock) {
        return new SearchBoardService(boardListings, seasons, clock);
    }

    @Bean
    RequestToJoin requestToJoin(Characters characters, ListingLifecycle lifecycle,
                                CurrentPlayerProvider currentPlayer, Clock clock) {
        return new RequestToJoinService(characters, lifecycle, currentPlayer, clock);
    }

    @Bean
    AcceptJoinRequest acceptJoinRequest(Characters characters, ListingLifecycle lifecycle,
                                        CurrentPlayerProvider currentPlayer, Clock clock) {
        return new AcceptJoinRequestService(characters, lifecycle, currentPlayer, clock);
    }

    @Bean
    ListMyJoinRequests listMyJoinRequests(Characters characters,
                                          ListingLifecycle lifecycle,
                                          PlayerJoinRequests joinRequests,
                                          CurrentPlayerProvider currentPlayer) {
        return new ListMyJoinRequestsService(characters, lifecycle, joinRequests, currentPlayer);
    }

    @Bean
    ListMyListings listMyListings(Characters characters, PlayerListings listings,
                                  CurrentPlayerProvider currentPlayer) {
        return new ListMyListingsService(characters, listings, currentPlayer);
    }

    @Bean
    ListIncomingJoinRequests listIncomingJoinRequests(Characters characters,
                                                      ListingLifecycle lifecycle,
                                                      ListingJoinRequests joinRequests,
                                                      CurrentPlayerProvider currentPlayer) {
        return new ListIncomingJoinRequestsService(characters, lifecycle, joinRequests,
                currentPlayer);
    }

    @Bean
    RejectJoinRequest rejectJoinRequest(Characters characters, ListingLifecycle lifecycle,
                                        CurrentPlayerProvider currentPlayer) {
        return new RejectJoinRequestService(characters, lifecycle, currentPlayer);
    }

    @Bean
    WithdrawJoinRequest withdrawJoinRequest(Characters characters, ListingLifecycle lifecycle,
                                            CurrentPlayerProvider currentPlayer) {
        return new WithdrawJoinRequestService(characters, lifecycle, currentPlayer);
    }

    @Bean
    WithdrawListing withdrawListing(Characters characters, ListingLifecycle lifecycle,
                                    CurrentPlayerProvider currentPlayer, Clock clock) {
        return new WithdrawListingService(characters, lifecycle, currentPlayer, clock);
    }

    @Bean
    RunRetentionSweep runRetentionSweep(ListingRetention retention,
                                        Clock clock,
                                        @Value("${pvp.retention-after-expiry}")
                                        Duration retentionWindow) {
        // Fail fast, like the TTL: a zero or negative window would delete
        // listings that are still relevant, and a negative one would delete
        // the whole history on the first run. A misconfiguration must kill
        // the boot, not the data.
        if (retentionWindow.isZero() || retentionWindow.isNegative()) {
            throw new IllegalStateException(
                    "pvp.retention-after-expiry must be positive, got: " + retentionWindow);
        }
        return new RetentionSweepService(retention, clock, retentionWindow,
                RetentionSweepService.DEFAULT_PAGE_SIZE);
    }
}
