package com.pvpwow.lfg.application.service;

import com.pvpwow.lfg.application.error.ResourceNotFoundException;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations.DeclareSpecializationsCommand;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations.DeclaredCharacter;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.Listings;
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
import com.pvpwow.lfg.domain.shared.DomainRuleViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The declaration, as the player experiences it.
 */
class DeclareSpecializationsServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");
    private static final PlayerId OWNER = new PlayerId(UUID.randomUUID());
    private static final PlayerId SOMEONE_ELSE = new PlayerId(UUID.randomUUID());

    private FakeCharacters characters;
    private FakeListings listings;
    private DeclareSpecializationsService service;

    @BeforeEach
    void setUp() {
        characters = new FakeCharacters();
        listings = new FakeListings();
        service = new DeclareSpecializationsService(characters, listings,
                () -> OWNER, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void thePlayerDeclaresTheSpecializationsTheyPlay() {
        Character frostMage = character(OWNER, Set.of(Specialization.MAGE_FROST));
        characters.stored = frostMage;

        DeclaredCharacter declared = service.declare(new DeclareSpecializationsCommand(
                frostMage.id(), Set.of(Specialization.MAGE_FROST, Specialization.MAGE_ARCANE)));

        assertThat(declared.specs()).containsExactlyInAnyOrder(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE);
        assertThat(characters.saved).singleElement()
                .satisfies(saved -> assertThat(saved.specs()).containsExactlyInAnyOrder(
                        Specialization.MAGE_FROST, Specialization.MAGE_ARCANE));
    }

    @Test
    void theDeclarationReplacesTheWholeSet() {
        Character dualSpec = character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE));
        characters.stored = dualSpec;

        DeclaredCharacter declared = service.declare(new DeclareSpecializationsCommand(
                dualSpec.id(), Set.of(Specialization.MAGE_FROST)));

        assertThat(declared.specs()).containsExactly(Specialization.MAGE_FROST);
    }

    @Test
    void anEmptyDeclarationIsRefusedByTheDomain() {
        Character frostMage = character(OWNER, Set.of(Specialization.MAGE_FROST));
        characters.stored = frostMage;

        assertThatThrownBy(() -> service.declare(
                new DeclareSpecializationsCommand(frostMage.id(), Set.of())))
                .isInstanceOf(DomainRuleViolationException.class);
        assertThat(characters.saved).isEmpty();
    }

    @Test
    void aSpecializationOfAnotherClassIsRefusedByTheDomain() {
        Character frostMage = character(OWNER, Set.of(Specialization.MAGE_FROST));
        characters.stored = frostMage;

        assertThatThrownBy(() -> service.declare(new DeclareSpecializationsCommand(
                frostMage.id(), Set.of(Specialization.ROGUE_ASSASSINATION))))
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessageContaining("ROGUE_ASSASSINATION");
        assertThat(characters.saved).isEmpty();
    }

    @Test
    void aCharacterOfAnotherPlayerIsA404AndNotA422() {
        // The anti-enumeration rule: a character that belongs to somebody else
        // is the SAME 404 as a character that does not exist, so the path
        // reveals nothing. A 422 would say "it exists, it is not yours".
        Character theirs = character(SOMEONE_ELSE, Set.of(Specialization.MAGE_FROST));
        characters.stored = theirs;

        assertThatThrownBy(() -> service.declare(new DeclareSpecializationsCommand(
                theirs.id(), Set.of(Specialization.MAGE_ARCANE))))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(characters.saved).isEmpty();
    }

    @Test
    void aCharacterThatDoesNotExistIsA404() {
        assertThatThrownBy(() -> service.declare(new DeclareSpecializationsCommand(
                new CharacterId(UUID.randomUUID()), Set.of(Specialization.MAGE_FROST))))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void theObservedFactsSurviveTheDeclaration() {
        Character frostMage = character(OWNER, Set.of(Specialization.MAGE_FROST));
        characters.stored = frostMage;

        service.declare(new DeclareSpecializationsCommand(
                frostMage.id(), Set.of(Specialization.MAGE_ARCANE)));

        // The declaration touches the DECLARATION and nothing else: the gear
        // and the standings are observed facts and they stay.
        assertThat(characters.saved).singleElement().satisfies(saved -> {
            assertThat(saved.gear()).isEqualTo(frostMage.gear());
            assertThat(saved.standings()).isEqualTo(frostMage.standings());
            assertThat(saved.itemLevel().value()).isEqualTo(675);
        });
    }

    // ---- a declaration may not break a live listing ----

    @Test
    void aDeclarationThatWouldBreakALiveListingIsRefused() {
        // The listing says "I will play Frost in 3v3 tonight", and the spec is
        // PINNED at publish time. Dropping Frost would leave a listing nobody
        // can honour - and the board would show a searcher a candidate who
        // cannot play the role they were looking for.
        Character dualSpec = character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE));
        characters.stored = dualSpec;
        listings.live.add(new Listings.ActiveListing(
                new ListingId(UUID.randomUUID()), Specialization.MAGE_FROST));

        assertThatThrownBy(() -> service.declare(new DeclareSpecializationsCommand(
                dualSpec.id(), Set.of(Specialization.MAGE_ARCANE))))
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessageContaining("MAGE_FROST");
        assertThat(characters.saved).isEmpty();
    }

    @Test
    void theRefusalNamesTheListingSoThePlayerKnowsWhichOneToWithdraw() {
        Character dualSpec = character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE));
        characters.stored = dualSpec;
        ListingId listingId = new ListingId(UUID.randomUUID());
        listings.live.add(new Listings.ActiveListing(listingId, Specialization.MAGE_FROST));

        assertThatThrownBy(() -> service.declare(new DeclareSpecializationsCommand(
                dualSpec.id(), Set.of(Specialization.MAGE_ARCANE))))
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessageContaining(listingId.value().toString());
    }

    @Test
    void aDeclarationThatKeepsTheSpecOfALiveListingIsAccepted() {
        // The case that must NOT be blocked: the declaration keeps Frost, so
        // the listing pinned to Frost is still honest. Only the specializations
        // that are actually REMOVED matter.
        Character dualSpec = character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE));
        characters.stored = dualSpec;
        listings.live.add(new Listings.ActiveListing(
                new ListingId(UUID.randomUUID()), Specialization.MAGE_FROST));

        DeclaredCharacter declared = service.declare(new DeclareSpecializationsCommand(
                dualSpec.id(), Set.of(Specialization.MAGE_FROST, Specialization.MAGE_ARCANE)));

        assertThat(declared.specs()).containsExactlyInAnyOrder(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE);
        assertThat(characters.saved).hasSize(1);
    }

    @Test
    void aDeclarationThatOnlyAddsIsNeverBlocked() {
        Character frostMage = character(OWNER, Set.of(Specialization.MAGE_FROST));
        characters.stored = frostMage;
        listings.live.add(new Listings.ActiveListing(
                new ListingId(UUID.randomUUID()), Specialization.MAGE_FROST));

        service.declare(new DeclareSpecializationsCommand(frostMage.id(),
                Set.of(Specialization.MAGE_FROST, Specialization.MAGE_ARCANE)));

        assertThat(characters.saved).hasSize(1);
    }

    @Test
    void aWithdrawnOrExpiredListingDoesNotBlockTheDeclaration() {
        // Only the LIVE listings block: the port answers with the ACTIVE ones
        // that are not yet due, and an overdue row is logically expired even
        // before the retention sweep marks it.
        Character dualSpec = character(OWNER, Set.of(
                Specialization.MAGE_FROST, Specialization.MAGE_ARCANE));
        characters.stored = dualSpec;

        service.declare(new DeclareSpecializationsCommand(
                dualSpec.id(), Set.of(Specialization.MAGE_ARCANE)));

        assertThat(characters.saved).hasSize(1);
    }

    private Character character(PlayerId owner, Set<Specialization> specs) {
        return Character.register(owner, new BlizzardCharacterId(161996209L),
                new CharacterName("Frostbolt"), new Realm("tarren-mill"),
                Region.EU, WowClass.MAGE,
                new GearSnapshot(new ItemLevel(675), NOW),
                specs, Map.of());
    }

    /**
     * The listings of the character, and which ones are live.
     */
    private static final class FakeListings implements Listings {

        private final List<Listings.ActiveListing> live = new ArrayList<>();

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
    private static final class FakeCharacters implements Characters {

        private final List<Character> saved = new ArrayList<>();
        private Character stored;

        @Override
        public void save(Character character) {
            saved.add(character);
        }

        @Override
        public Optional<Character> findById(CharacterId id) {
            return Optional.ofNullable(stored);
        }

        @Override
        public Optional<Character> findByBlizzardId(Region region,
                                                     BlizzardCharacterId blizzardId) {
            return Optional.empty();
        }
    }
}
