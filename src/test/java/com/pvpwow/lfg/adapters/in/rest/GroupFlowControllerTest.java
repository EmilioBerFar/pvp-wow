package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.port.in.AcceptJoinRequest;
import com.pvpwow.lfg.application.port.in.ListIncomingJoinRequests;
import com.pvpwow.lfg.application.port.in.ListMyJoinRequests;
import com.pvpwow.lfg.application.port.in.ListMyListings;
import com.pvpwow.lfg.application.port.out.PlayerListings;
import com.pvpwow.lfg.application.service.ListMyListingsService;
import com.pvpwow.lfg.application.port.out.PlayerJoinRequests;
import com.pvpwow.lfg.application.service.ListMyJoinRequestsService;
import com.pvpwow.lfg.application.port.in.RejectJoinRequest;
import com.pvpwow.lfg.application.port.in.RequestToJoin;
import com.pvpwow.lfg.application.port.in.WithdrawJoinRequest;
import com.pvpwow.lfg.application.port.in.WithdrawListing;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.ListingJoinRequests;
import com.pvpwow.lfg.application.port.out.ListingLifecycle;
import com.pvpwow.lfg.application.service.AcceptJoinRequestService;
import com.pvpwow.lfg.application.service.ListIncomingJoinRequestsService;
import com.pvpwow.lfg.application.service.RejectJoinRequestService;
import com.pvpwow.lfg.application.service.RequestToJoinService;
import com.pvpwow.lfg.application.service.WithdrawJoinRequestService;
import com.pvpwow.lfg.application.service.WithdrawListingService;
import com.pvpwow.lfg.domain.character.BlizzardCharacterId;
import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.character.CharacterName;
import com.pvpwow.lfg.domain.character.GearSnapshot;
import com.pvpwow.lfg.domain.character.ItemLevel;
import com.pvpwow.lfg.domain.character.Realm;
import com.pvpwow.lfg.domain.character.Region;
import com.pvpwow.lfg.domain.character.Specialization;
import com.pvpwow.lfg.domain.character.WowClass;
import com.pvpwow.lfg.domain.join.JoinRequest;
import com.pvpwow.lfg.domain.join.JoinRequestId;
import com.pvpwow.lfg.domain.listing.AvailabilitySchedule;
import com.pvpwow.lfg.domain.listing.LfgListing;
import com.pvpwow.lfg.domain.listing.ListingId;
import com.pvpwow.lfg.domain.listing.ListingOutcome;
import com.pvpwow.lfg.domain.listing.TimeWindow;
import com.pvpwow.lfg.domain.player.PlayerId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice of the group handshake: the REAL services on hand-rolled fakes.
 * It proves the wire contract of the five endpoints and the 404s.
 */
@WebMvcTest({RequestToJoinController.class, AcceptJoinRequestController.class,
        RejectJoinRequestController.class, WithdrawJoinRequestController.class,
        WithdrawListingController.class, IncomingJoinRequestsController.class,
        MyJoinRequestsController.class, MyListingsController.class})
@AutoConfigureMockMvc(addFilters = false)
@Import(GroupFlowControllerTest.FakeWiring.class)
class GroupFlowControllerTest {

    private static final Instant NOW = Instant.parse("2026-11-03T10:00:00Z");
    private static final Duration TTL = Duration.ofHours(24);
    private static final PlayerId CALLER = new PlayerId(UUID.randomUUID());
    private static final PlayerId OTHER = new PlayerId(UUID.randomUUID());
    private static final CharacterId CHARACTER = new CharacterId(UUID.randomUUID());
    private static final CharacterId OTHER_CHARACTER = new CharacterId(UUID.randomUUID());
    private static final AvailabilitySchedule SCHEDULE = new AvailabilitySchedule(
            Set.of(new TimeWindow(DayOfWeek.MONDAY, LocalTime.of(18, 0), LocalTime.of(22, 0))),
            ZoneId.of("Europe/Madrid"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private Characters characters;

    @Autowired
    private ListingLifecycle lifecycle;

    @BeforeEach
    void resetTheFakes() {
        ((FakeCharacters) characters).reset();
        ((FakeLifecycle) lifecycle).reset();
        ((FakeCharacters) characters).store(character(CHARACTER, CALLER));
        ((FakeCharacters) characters).store(character(OTHER_CHARACTER, OTHER));
    }

    @Test
    void askingToJoinAnswers201WithTheRequestId() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(OTHER_CHARACTER, OTHER));

        mockMvc.perform(post("/api/listings/{id}/join-requests", listing.id().value())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"characterId\": \"%s\"}".formatted(CHARACTER.value())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    void askingForYourOwnListingIsA422() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));

        mockMvc.perform(post("/api/listings/{id}/join-requests", listing.id().value())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"characterId\": \"%s\"}".formatted(CHARACTER.value())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(
                        "You cannot request to join your own listing"));
    }

    @Test
    void aMissingCharacterIdIsA422() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));

        mockMvc.perform(post("/api/listings/{id}/join-requests", listing.id().value())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aMalformedIdentifierIsA400() throws Exception {
        mockMvc.perform(post("/api/listings/not-a-uuid/join-requests")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"characterId\": \"%s\"}".formatted(CHARACTER.value())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Malformed identifier"));
    }

    @Test
    void acceptingARequestAnswers204() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));
        JoinRequest request = ((FakeLifecycle) lifecycle).storeRequest(
                OTHER_CHARACTER, listing.id());

        mockMvc.perform(post("/api/join-requests/{id}/accept", request.id().value())
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectingARequestAnswers204() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));
        JoinRequest request = ((FakeLifecycle) lifecycle).storeRequest(
                OTHER_CHARACTER, listing.id());

        mockMvc.perform(post("/api/join-requests/{id}/reject", request.id().value())
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void withdrawingARequestAnswers204() throws Exception {
        JoinRequest request = ((FakeLifecycle) lifecycle).storeRequest(
                CHARACTER, new ListingId(UUID.randomUUID()));

        mockMvc.perform(post("/api/join-requests/{id}/withdraw", request.id().value())
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void withdrawingAListingAnswers204() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));

        mockMvc.perform(delete("/api/listings/{id}", listing.id().value())
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void anAbsentJoinRequestIs404() throws Exception {
        mockMvc.perform(post("/api/join-requests/{id}/accept", UUID.randomUUID())
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Join request not found"));
    }

    @Test
    void theOwnerSeesTheRequestsOnTheirListing() throws Exception {
        LfgListing listing = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));
        JoinRequest request = ((FakeLifecycle) lifecycle).storeRequest(
                OTHER_CHARACTER, listing.id());

        mockMvc.perform(get("/api/listings/{id}/join-requests", listing.id().value()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(request.id().value().toString()))
                .andExpect(jsonPath("$[0].requester.id")
                        .value(OTHER_CHARACTER.value().toString()))
                .andExpect(jsonPath("$[0].requester.name").value("Frostbolt"))
                .andExpect(jsonPath("$[0].requester.ownerId").doesNotExist())
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].createdAt").value(NOW.toString()))
                .andExpect(jsonPath("$[0].expiresAt").value(NOW.plus(TTL).toString()));
    }

    @Test
    void myRequestsAreOnlyTheSessionsNewestFirstWithTheirListing() throws Exception {
        LfgListing foreign = ((FakeLifecycle) lifecycle).storeListing(
                character(OTHER_CHARACTER, OTHER));
        LfgListing mine = ((FakeLifecycle) lifecycle).storeListing(character(CHARACTER, CALLER));
        JoinRequest older = ((FakeLifecycle) lifecycle).storeRequest(CHARACTER, foreign.id());
        JoinRequest newer = ((FakeLifecycle) lifecycle).storeRequest(
                CHARACTER, foreign.id(), NOW.plusSeconds(60));
        ((FakeLifecycle) lifecycle).storeRequest(OTHER_CHARACTER, mine.id());

        mockMvc.perform(get("/api/join-requests/mine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(newer.id().value().toString()))
                .andExpect(jsonPath("$[1].id").value(older.id().value().toString()))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].requester.id").value(CHARACTER.value().toString()))
                .andExpect(jsonPath("$[0].listing.id").value(foreign.id().value().toString()))
                .andExpect(jsonPath("$[0].listing.status").value("ACTIVE"))
                .andExpect(jsonPath("$[0].listing.character.id")
                        .value(OTHER_CHARACTER.value().toString()))
                .andExpect(jsonPath("$[0].listing.character.ownerId").doesNotExist());
    }

    @Test
    void myListingsAreOnlyTheSessionsNewestFirstInEveryStatus() throws Exception {
        ((FakeLifecycle) lifecycle).storeListing(character(OTHER_CHARACTER, OTHER));
        LfgListing older = ((FakeLifecycle) lifecycle).storeListing(
                character(CHARACTER, CALLER));
        LfgListing newer = ((FakeLifecycle) lifecycle).storeListing(
                character(CHARACTER, CALLER), NOW.plusSeconds(60));
        newer.cancel();

        mockMvc.perform(get("/api/listings/mine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(newer.id().value().toString()))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[1].id").value(older.id().value().toString()))
                .andExpect(jsonPath("$[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1].bracket").value("3v3"))
                .andExpect(jsonPath("$[1].createdAt").value(NOW.toString()))
                .andExpect(jsonPath("$[1].character.id").value(CHARACTER.value().toString()))
                .andExpect(jsonPath("$[1].character.ownerId").doesNotExist());
    }

    @Test
    void somebodyElsesListingAnswersLikeAMissingOne() throws Exception {
        LfgListing foreign = ((FakeLifecycle) lifecycle).storeListing(
                character(OTHER_CHARACTER, OTHER));

        for (String id : List.of(foreign.id().value().toString(),
                UUID.randomUUID().toString(), "not-a-uuid")) {
            mockMvc.perform(get("/api/listings/{id}/join-requests", id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Listing not found"));
        }
    }

    private static Character character(CharacterId id, PlayerId owner) {
        return Character.rehydrate(id, owner, new BlizzardCharacterId(161996209L), new CharacterName("Frostbolt"),
                new Realm("sanguino"), Region.EU, WowClass.MAGE,
                new GearSnapshot(new ItemLevel(675), NOW),
                Set.of(Specialization.MAGE_FROST), Map.of());
    }

    @TestConfiguration
    static class FakeWiring {

        @Bean
        Characters characters() {
            return new FakeCharacters();
        }

        @Bean
        FakeLifecycle lifecycle() {
            return new FakeLifecycle();
        }

        @Bean
        CurrentPlayerProvider currentPlayer() {
            return () -> CALLER;
        }

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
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
        ListMyJoinRequests listMyJoinRequests(Characters characters,
                                              ListingLifecycle lifecycle,
                                              PlayerJoinRequests joinRequests,
                                              CurrentPlayerProvider currentPlayer) {
            return new ListMyJoinRequestsService(characters, lifecycle, joinRequests,
                    currentPlayer);
        }

        @Bean
        ListMyListings listMyListings(Characters characters, PlayerListings listings,
                                      CurrentPlayerProvider currentPlayer) {
            return new ListMyListingsService(characters, listings, currentPlayer);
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
    }

    private static final class FakeCharacters implements Characters {

        private final Map<CharacterId, Character> stored = new HashMap<>();

        void store(Character character) {
            stored.put(character.id(), character);
        }

        void reset() {
            stored.clear();
        }

        @Override
        public void save(Character character) {
            stored.put(character.id(), character);
        }

        @Override
        public Optional<Character> findById(CharacterId id) {
            return Optional.ofNullable(stored.get(id));
        }
        @Override
        public Optional<Character> findByBlizzardId(Region region,
                                                         BlizzardCharacterId blizzardId) {
            return Optional.empty();
        }
    }

    private static final class FakeLifecycle implements ListingLifecycle, ListingJoinRequests,
            PlayerJoinRequests, PlayerListings {

        private final Map<ListingId, LfgListing> listings = new HashMap<>();
        private final List<JoinRequest> requests = new ArrayList<>();

        LfgListing storeListing(Character character) {
            return storeListing(character, NOW);
        }

        @Override
        public List<LfgListing> findByOwner(PlayerId owner) {
            // The fake knows the owner through the character the listing is for.
            return listings.values().stream()
                    .filter(listing -> (listing.characterId().equals(CHARACTER)
                            ? CALLER : OTHER).equals(owner))
                    .sorted(java.util.Comparator.comparing(LfgListing::createdAt).reversed())
                    .toList();
        }

        LfgListing storeListing(Character character, Instant at) {
            LfgListing listing = LfgListing.publish(character.id(),
                    com.pvpwow.lfg.domain.character.Bracket.THREE_VS_THREE,
                    Specialization.MAGE_FROST, Set.of(
                            com.pvpwow.lfg.domain.listing.Language.ES), SCHEDULE, at, TTL);
            listings.put(listing.id(), listing);
            return listing;
        }

        JoinRequest storeRequest(CharacterId requesterId, ListingId listingId) {
            return storeRequest(requesterId, listingId, NOW);
        }

        JoinRequest storeRequest(CharacterId requesterId, ListingId listingId, Instant at) {
            JoinRequest request = JoinRequest.request(requesterId, listingId, at,
                    at.plus(TTL));
            requests.add(request);
            return request;
        }

        @Override
        public List<JoinRequest> findBySender(PlayerId sender) {
            // The fake knows the sender through the character that asked.
            return requests.stream()
                    .filter(request -> (request.requesterId().equals(CHARACTER)
                            ? CALLER : OTHER).equals(sender))
                    .sorted(java.util.Comparator.comparing(JoinRequest::createdAt).reversed())
                    .toList();
        }

        void reset() {
            listings.clear();
            requests.clear();
        }

        @Override
        public List<ListingOutcome> completeGroup(JoinRequest acceptedRequest,
                                                  CharacterId ownerId, CharacterId requesterId,
                                                  PlayerId ownerPlayerId,
                                                  PlayerId requesterOwnerId, Instant now) {
            acceptedRequest.accept();
            return List.of();
        }

        @Override
        public ListingOutcome withdraw(ListingId listingId, CharacterId characterId, Instant now) {
            return null;
        }

        @Override
        public ListingOutcome expire(ListingId listingId, CharacterId characterId, Instant now) {
            return null;
        }

        @Override
        public Optional<LfgListing> findListing(ListingId listingId) {
            return Optional.ofNullable(listings.get(listingId));
        }

        @Override
        public Optional<JoinRequest> findJoinRequest(JoinRequestId joinRequestId) {
            return requests.stream()
                    .filter(request -> request.id().equals(joinRequestId))
                    .findFirst();
        }

        @Override
        public List<JoinRequest> findByListing(ListingId listingId) {
            return requests.stream()
                    .filter(request -> request.listingId().equals(listingId))
                    .toList();
        }

        @Override
        public void save(JoinRequest request) {
            requests.add(request);
        }

        @Override
        public boolean hasPendingRequest(PlayerId ownerId, CharacterId requesterId,
                                         UUID listingId) {
            return false;
        }

        @Override
        public int pendingRequestCount(PlayerId ownerId, Instant now) {
            return 0;
        }
    }
}
