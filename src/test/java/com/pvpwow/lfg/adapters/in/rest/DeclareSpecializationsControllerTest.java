package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.port.in.DeclareSpecializations;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.Listings;
import com.pvpwow.lfg.application.service.DeclareSpecializationsService;
import com.pvpwow.lfg.domain.character.BlizzardCharacterId;
import com.pvpwow.lfg.domain.character.Bracket;
import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.character.CharacterName;
import com.pvpwow.lfg.domain.character.GearSnapshot;
import com.pvpwow.lfg.domain.character.ItemLevel;
import com.pvpwow.lfg.domain.character.Realm;
import com.pvpwow.lfg.domain.character.Region;
import com.pvpwow.lfg.domain.character.Specialization;
import com.pvpwow.lfg.domain.character.WowClass;
import com.pvpwow.lfg.domain.listing.LfgListing;
import com.pvpwow.lfg.domain.listing.ListingId;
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
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice of the declaration.
 *
 * <p>The anti-enumeration rule is asserted on the actual response bodies: an
 * unknown id, another player's character and a malformed id must be
 * byte-for-byte the same answer.
 */
@WebMvcTest(DeclareSpecializationsController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(DeclareSpecializationsControllerTest.FakeWiring.class)
class DeclareSpecializationsControllerTest {

    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");
    private static final PlayerId OWNER = new PlayerId(UUID.randomUUID());
    private static final PlayerId SOMEONE_ELSE = new PlayerId(UUID.randomUUID());
    private static final CharacterId CHARACTER_ID = new CharacterId(UUID.randomUUID());

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FakeCharacters characters;

    @Autowired
    private FakeListings listings;

    @BeforeEach
    void setUp() {
        characters.reset();
        listings.live.clear();
    }

    @Test
    void thePlayerDeclaresTheSpecializationsTheyPlay() throws Exception {
        characters.store(character(OWNER, Set.of(Specialization.MAGE_FROST)));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["MAGE_FROST", "MAGE_ARCANE"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.characterId").value(CHARACTER_ID.value().toString()))
                .andExpect(jsonPath("$.specs[0]").value("MAGE_ARCANE"))
                .andExpect(jsonPath("$.specs[1]").value("MAGE_FROST"))
                .andExpect(jsonPath("$.specs.length()").value(2));
    }

    @Test
    void theDeclarationReplacesTheWholeSet() throws Exception {
        characters.store(character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE)));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["MAGE_FROST"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specs[0]").value("MAGE_FROST"))
                .andExpect(jsonPath("$.specs.length()").value(1));
    }

    @Test
    void anEmptyDeclarationIsA422() throws Exception {
        characters.store(character(OWNER, Set.of(Specialization.MAGE_FROST)));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": []}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aMissingDeclarationIsA422() throws Exception {
        characters.store(character(OWNER, Set.of(Specialization.MAGE_FROST)));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void anUnknownSpecializationIsA422() throws Exception {
        characters.store(character(OWNER, Set.of(Specialization.MAGE_FROST)));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["NECROMANCY"]}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aSpecializationOfAnotherClassIsA422() throws Exception {
        // The DOMAIN refuses it, with the reason. The wire says 422 either
        // way, but the message is the domain's.
        characters.store(character(OWNER, Set.of(Specialization.MAGE_FROST)));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["ROGUE_ASSASSINATION"]}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void anotherPlayersCharacterIsTheSame404AsAnAbsentOne() throws Exception {
        characters.store(character(SOMEONE_ELSE, Set.of(Specialization.MAGE_FROST)));

        Map<String, Object> theirs = notFoundProblem(CHARACTER_ID.value().toString());
        Map<String, Object> absent = notFoundProblem(UUID.randomUUID().toString());

        assertThat(theirs).isEqualTo(absent);
    }

    @Test
    void aMalformedIdIsTheSame404Too() throws Exception {
        characters.store(character(OWNER, Set.of(Specialization.MAGE_FROST)));

        Map<String, Object> malformed = notFoundProblem("not-a-uuid");
        Map<String, Object> absent = notFoundProblem(UUID.randomUUID().toString());

        assertThat(malformed).isEqualTo(absent);
    }

    /**
     * The problem body minus {@code instance}: ProblemDetail echoes the
     * request URI there, and that URI is the caller's own input, not
     * character data. Everything else - type, title, status, detail and the
     * absence of extra properties - must be identical across all the
     * not-found paths.
     */
    private Map<String, Object> notFoundProblem(String id) throws Exception {
        String body = mockMvc.perform(put("/api/characters/{id}/specializations", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["MAGE_ARCANE"]}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Character not found"))
                .andReturn().getResponse().getContentAsString();
        Map<String, Object> problem = com.jayway.jsonpath.JsonPath.read(body, "$");
        problem.remove("instance");
        return problem;
    }

    @Test
    void aDeclarationThatWouldBreakALiveListingIsA422() throws Exception {
        // The listing is pinned to MAGE_FROST, and the declaration drops it.
        // The player has to withdraw the listing first.
        characters.store(character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE)));
        listings.live.add(new Listings.ActiveListing(
                new ListingId(UUID.randomUUID()), Specialization.MAGE_FROST));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["MAGE_ARCANE"]}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aDeclarationThatKeepsTheSpecOfALiveListingIsAccepted() throws Exception {
        characters.store(character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE)));
        listings.live.add(new Listings.ActiveListing(
                new ListingId(UUID.randomUUID()), Specialization.MAGE_FROST));

        mockMvc.perform(put("/api/characters/" + CHARACTER_ID.value() + "/specializations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"specs": ["MAGE_FROST", "MAGE_ARCANE"]}
                                """))
                .andExpect(status().isOk());
    }

    private Character character(PlayerId owner, Set<Specialization> specs) {
        return Character.rehydrate(CHARACTER_ID, owner, new BlizzardCharacterId(161996209L),
                new CharacterName("Frostbolt"), new Realm("tarren-mill"), Region.EU,
                WowClass.MAGE, new GearSnapshot(new ItemLevel(675), NOW), specs, Map.of());
    }

    @TestConfiguration
    static class FakeWiring {

        @Bean
        Characters characters() {
            return new FakeCharacters();
        }

        @Bean
        CurrentPlayerProvider currentPlayer() {
            return () -> OWNER;
        }

        @Bean
        Listings listings() {
            return new FakeListings();
        }

        @Bean
        DeclareSpecializations declareSpecializations(Characters characters,
                                                      Listings listings,
                                                      CurrentPlayerProvider currentPlayer) {
            return new DeclareSpecializationsService(characters, listings, currentPlayer,
                    Clock.fixed(NOW, ZoneOffset.UTC));
        }
    }

    /**
     * The listings of the character, and which ones are live.
     */
    static final class FakeListings implements Listings {

        private final java.util.List<Listings.ActiveListing> live = new java.util.ArrayList<>();

        @Override
        public void publish(LfgListing listing) {
            throw new AssertionError("the declaration does not publish");
        }

        @Override
        public boolean hasActiveFor(CharacterId characterId, Bracket bracket, Instant now) {
            return false;
        }

        @Override
        public List<Listings.ActiveListing> activeListingsOf(CharacterId characterId, Instant now) {
            return List.copyOf(live);
        }
    }

    /**
     * A database that remembers what it was told.
     */
    static final class FakeCharacters implements Characters {

        private Character stored;

        void store(Character character) {
            stored = character;
        }

        void reset() {
            stored = null;
        }

        @Override
        public void save(Character character) {
            stored = character;
        }

        @Override
        public Optional<Character> findById(CharacterId id) {
            return Optional.ofNullable(stored).filter(character -> character.id().equals(id));
        }

        @Override
        public Optional<Character> findByBlizzardId(Region region,
                                                     BlizzardCharacterId blizzardId) {
            return Optional.empty();
        }
    }
}
