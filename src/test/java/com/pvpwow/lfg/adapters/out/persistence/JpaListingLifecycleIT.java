package com.pvpwow.lfg.adapters.out.persistence;

import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.ListingJoinRequests;
import com.pvpwow.lfg.application.port.out.PlayerJoinRequests;
import com.pvpwow.lfg.application.port.out.ListingLifecycle;
import com.pvpwow.lfg.application.port.out.Listings;
import com.pvpwow.lfg.application.port.out.Players;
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
import com.pvpwow.lfg.domain.group.Group;
import com.pvpwow.lfg.domain.group.GroupMember;
import com.pvpwow.lfg.domain.join.JoinRequest;
import com.pvpwow.lfg.domain.join.JoinRequestStatus;
import com.pvpwow.lfg.domain.listing.AvailabilitySchedule;
import com.pvpwow.lfg.domain.listing.Language;
import com.pvpwow.lfg.domain.listing.LfgListing;
import com.pvpwow.lfg.domain.listing.ListingOutcome;
import com.pvpwow.lfg.domain.listing.ListingOutcomeKind;
import com.pvpwow.lfg.domain.listing.ListingStatus;
import com.pvpwow.lfg.domain.listing.TimeWindow;
import com.pvpwow.lfg.domain.player.PlayerId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The group handshake against the REAL database: closing both players'
 * listings, writing their facts and cancelling the pending requests — all of
 * it in one transaction.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers
class JpaListingLifecycleIT {
    /**
     * The Blizzard ids handed out in this test class. Each character needs its
     * own: the unique index is on (region, blizzard_character_id).
     */
    private static final java.util.concurrent.atomic.AtomicLong BLIZZARD_IDS =
            new java.util.concurrent.atomic.AtomicLong(161996209L);

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));

    @DynamicPropertySource
    static void pointTheApplicationAtTheContainer(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    private static final Instant NOW = Instant.parse("2026-11-03T10:00:00Z");
    private static final Duration TTL = Duration.ofHours(24);
    private static final PlayerId OWNER = new PlayerId(UUID.randomUUID());
    private static final PlayerId REQUESTER_OWNER = new PlayerId(UUID.randomUUID());
    private static final AvailabilitySchedule SCHEDULE = new AvailabilitySchedule(
            Set.of(new TimeWindow(DayOfWeek.MONDAY, LocalTime.of(18, 0), LocalTime.of(22, 0))),
            ZoneId.of("Europe/Madrid"));

    @Autowired
    private Characters characters;

    @Autowired
    private Players players;

    @Autowired
    private Listings listings;

    @Autowired
    private ListingLifecycle lifecycle;

    @Autowired
    private ListingJoinRequests joinRequests;

    @Autowired
    private PlayerJoinRequests playerRequests;

    @Autowired
    private com.pvpwow.lfg.application.port.out.PlayerListings playerListings;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void emptyTheBoard() {
        jdbc.execute("delete from lfg_groups");
        jdbc.execute("delete from join_requests");
        jdbc.execute("delete from listing_outcomes");
        jdbc.execute("delete from lfg_listings");
        jdbc.execute("delete from characters");
        jdbc.execute("delete from players");
    }

    @Test
    void acceptingClosesBothPlayersListingsAndWritesTheirFacts() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing ownerListing = publish(owner, Bracket.THREE_VS_THREE);
        LfgListing requesterListing = publish(requester, Bracket.TWO_VS_TWO);
        JoinRequest request = pendingRequest(requester.id(), ownerListing, OWNER);
        Group group = formedGroup(ownerListing, owner, requester);

        List<ListingOutcome> facts = lifecycle.completeGroup(request, group, NOW);

        assertThat(facts).hasSize(2);
        assertThat(statusOf(ownerListing.id())).isEqualTo("COMPLETED");
        assertThat(statusOf(requesterListing.id())).isEqualTo("COMPLETED");
        assertThat(countIn("listing_outcomes")).isEqualTo(2);
        assertThat(kindOf(ownerListing.id())).isEqualTo("COMPLETED");
        assertThat(characterOf(ownerListing.id())).isEqualTo(owner.id().value());
        assertThat(characterOf(requesterListing.id())).isEqualTo(requester.id().value());
        assertThat(countIn("lfg_groups")).isEqualTo(1);
        Map<String, Object> storedGroup = jdbc.queryForMap(
                "select * from lfg_groups where id = ?", group.id().value());
        assertThat(storedGroup.get("listing_id")).isEqualTo(ownerListing.id().value());
        assertThat(storedGroup.get("bracket")).isEqualTo("THREE_VS_THREE");
        assertThat(storedGroup.get("leader_player_id")).isEqualTo(OWNER.value());
        assertThat(storedGroup.get("leader_character_id")).isEqualTo(owner.id().value());
        assertThat(storedGroup.get("partner_player_id")).isEqualTo(REQUESTER_OWNER.value());
        assertThat(storedGroup.get("partner_character_id")).isEqualTo(requester.id().value());
        assertThat(storedGroup.get("status")).isEqualTo("ACTIVE");
        assertThat(storedGroup.get("closed_at")).isNull();
    }

    @Test
    void failingToPersistTheGroupRollsBackClosingListingsAndAcceptingRequest() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing ownerListing = publish(owner, Bracket.THREE_VS_THREE);
        JoinRequest request = pendingRequest(requester.id(), ownerListing, OWNER);
        Group invalidGroup = Group.form(ownerListing.id(), ownerListing.bracket(),
                new GroupMember(OWNER, owner.id()),
                new GroupMember(new PlayerId(UUID.randomUUID()), requester.id()), NOW);

        assertThatThrownBy(() -> lifecycle.completeGroup(request, invalidGroup, NOW))
                .isInstanceOf(RuntimeException.class);

        assertThat(statusOf(ownerListing.id())).isEqualTo("ACTIVE");
        assertThat(statusOfRequest(request.id())).isEqualTo("PENDING");
        assertThat(countIn("listing_outcomes")).isZero();
        assertThat(countIn("lfg_groups")).isZero();
    }

    @Test
    void acceptingClosesEveryListingOfBothPlayersInEveryBracket() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing threeVThree = publish(owner, Bracket.THREE_VS_THREE);
        LfgListing twoVTwo = publish(owner, Bracket.TWO_VS_TWO);
        publish(requester, Bracket.THREE_VS_THREE);
        JoinRequest request = pendingRequest(requester.id(), threeVThree, OWNER);

        lifecycle.completeGroup(request, formedGroup(threeVThree, owner, requester), NOW);

        assertThat(statusOf(threeVThree.id())).isEqualTo("COMPLETED");
        assertThat(statusOf(twoVTwo.id())).isEqualTo("COMPLETED");
        assertThat(countIn("listing_outcomes")).isEqualTo(3);
    }

    @Test
    void acceptingCancelsEveryPendingRequestOfTheRequestersPlayer() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing first = publish(owner, Bracket.THREE_VS_THREE);
        LfgListing second = publish(owner, Bracket.TWO_VS_TWO);
        JoinRequest accepted = pendingRequest(requester.id(), first, OWNER);
        JoinRequest other = pendingRequest(requester.id(), second, OWNER);

        lifecycle.completeGroup(accepted, formedGroup(first, owner, requester), NOW);

        assertThat(statusOfRequest(accepted.id())).isEqualTo("ACCEPTED");
        assertThat(statusOfRequest(other.id()))
                .as("starting to play closes every pending request of the player")
                .isEqualTo("CANCELLED");
    }

    @Test
    void acceptingCancelsEveryPendingRequestOfTheOwnersPlayerToo() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing ownerListing = publish(owner, Bracket.THREE_VS_THREE);
        LfgListing otherListing = publish(owner, Bracket.TWO_VS_TWO);
        JoinRequest accepted = pendingRequest(requester.id(), ownerListing, OWNER);
        // The owner was asking to join somebody else's listing: it is
        // irrelevant now, because the owner is playing too.
        JoinRequest ownersOwn = pendingRequest(owner.id(), otherListing, OWNER);

        lifecycle.completeGroup(accepted, formedGroup(ownerListing, owner, requester), NOW);

        assertThat(statusOfRequest(ownersOwn.id()))
                .as("the owner starts playing as well")
                .isEqualTo("CANCELLED");
    }

    @Test
    void thePendingRequestsAimedAtAClosedListingAreCancelled() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        Character stranger = savedCharacter("Shadow", new PlayerId(UUID.randomUUID()));
        LfgListing ownerListing = publish(owner, Bracket.THREE_VS_THREE);
        // Another player asked to join the same listing.
        JoinRequest strangers = pendingRequest(stranger.id(), ownerListing, OWNER);

        lifecycle.completeGroup(pendingRequest(requester.id(), ownerListing, OWNER),
                formedGroup(ownerListing, owner, requester), NOW);

        assertThat(statusOfRequest(strangers.id()))
                .as("the listing is gone, so the request waiting for an answer to it is too")
                .isEqualTo("CANCELLED");
    }

    @Test
    void withdrawingAListingCancelsTheRequestsAimedAtIt() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character stranger = savedCharacter("Shadow", new PlayerId(UUID.randomUUID()));
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);
        JoinRequest request = pendingRequest(stranger.id(), listing, OWNER);

        lifecycle.withdraw(listing.id(), owner.id(), NOW);

        assertThat(statusOfRequest(request.id()))
                .as("the player who asked must get their slot back")
                .isEqualTo("CANCELLED");
    }

    @Test
    void expiringAListingCancelsTheRequestsAimedAtIt() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character stranger = savedCharacter("Shadow", new PlayerId(UUID.randomUUID()));
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);
        JoinRequest request = pendingRequest(stranger.id(), listing, OWNER);

        lifecycle.expire(listing.id(), owner.id(), NOW);

        assertThat(statusOfRequest(request.id()))
                .as("a listing that died takes its pending requests with it")
                .isEqualTo("CANCELLED");
    }

    @Test
    void thePendingRequestsThatOutlivedTheirListingDoNotCount() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);
        pendingRequest(requester.id(), listing, OWNER);

        assertThat(lifecycle.pendingRequestCount(REQUESTER_OWNER, NOW))
                .as("the request is still alive")
                .isEqualTo(1);
        assertThat(lifecycle.pendingRequestCount(REQUESTER_OWNER, NOW.plus(Duration.ofHours(25))))
                .as("the listing died, so the request is expired by definition")
                .isEqualTo(0);
    }

    @Test
    void theListingsOfSomebodyElseAreNotTouched() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        Character stranger = savedCharacter("Shadow", new PlayerId(UUID.randomUUID()));
        LfgListing ownerListing = publish(owner, Bracket.THREE_VS_THREE);
        LfgListing strangerListing = publish(stranger, Bracket.THREE_VS_THREE);
        JoinRequest request = pendingRequest(requester.id(), ownerListing, OWNER);

        lifecycle.completeGroup(request, formedGroup(ownerListing, owner, requester), NOW);

        assertThat(statusOf(strangerListing.id())).isEqualTo("ACTIVE");
        assertThat(countIn("listing_outcomes")).isEqualTo(1);
    }

    @Test
    void aFactSurvivesTheDeletionOfItsCharacter() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        LfgListing ownerListing = publish(owner, Bracket.THREE_VS_THREE);
        JoinRequest request = pendingRequest(requester.id(), ownerListing, OWNER);

        lifecycle.completeGroup(request, formedGroup(ownerListing, owner, requester), NOW);

        jdbc.update("delete from characters where id = ?", owner.id().value());

        assertThat(countIn("listing_outcomes"))
                .as("the history of what they published outlives the player")
                .isEqualTo(1);
        assertThat(characterOf(ownerListing.id()))
                .as("the fact keeps the row but loses the player")
                .isNull();
    }

    @Test
    void withdrawingClosesTheListingAndRecordsACancelled() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);

        ListingOutcome outcome = lifecycle.withdraw(listing.id(), owner.id(), NOW);

        assertThat(outcome.kind()).isEqualTo(ListingOutcomeKind.CANCELLED);
        assertThat(statusOf(listing.id())).isEqualTo("CANCELLED");
        assertThat(kindOf(listing.id())).isEqualTo("CANCELLED");
    }

    @Test
    void theDatabaseRefusesTwoPendingRequestsForTheSameListingByTheSamePlayer() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        Character requester = savedCharacter("Ember", REQUESTER_OWNER);
        Character otherCharacter = savedCharacter("Cinder", REQUESTER_OWNER);
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);
        pendingRequest(requester.id(), listing, OWNER);

        assertThatThrownBy(() -> pendingRequest(otherCharacter.id(), listing, OWNER))
                .as("a player cannot ask twice for the same listing, not even with another character")
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void aSendersRequestsComeNewestFirstAndOnlyTheirs() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);
        CharacterId requester = savedCharacter("Ember", REQUESTER_OWNER).id();
        JoinRequest older = JoinRequest.request(requester, listing.id(), NOW,
                listing.expiresAt());
        JoinRequest newer = JoinRequest.request(requester, listing.id(),
                NOW.plusSeconds(60), listing.expiresAt());
        lifecycle.save(older);
        // Only one PENDING request per player and listing: close the first.
        older.cancel();
        lifecycle.save(older);
        lifecycle.save(newer);
        lifecycle.save(JoinRequest.request(
                savedCharacter("Cinder", new PlayerId(UUID.randomUUID())).id(), listing.id(),
                NOW, listing.expiresAt()));

        assertThat(playerRequests.findBySender(REQUESTER_OWNER)).containsExactly(newer, older);
        assertThat(playerRequests.findBySender(new PlayerId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void aPlayersListingsComeNewestFirstInEveryStatusAndOnlyTheirOwn() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        LfgListing older = publish(owner, Bracket.TWO_VS_TWO);
        LfgListing newer = LfgListing.publish(owner.id(), Bracket.THREE_VS_THREE,
                Specialization.MAGE_FROST, Set.of(Language.ES), SCHEDULE,
                NOW.plusSeconds(60), TTL);
        listings.publish(newer);
        publish(savedCharacter("Ember", REQUESTER_OWNER), Bracket.THREE_VS_THREE);

        lifecycle.withdraw(newer.id(), owner.id(), NOW);

        assertThat(playerListings.findByOwner(OWNER))
                .extracting(LfgListing::id).containsExactly(newer.id(), older.id());
        assertThat(playerListings.findByOwner(new PlayerId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void aListingsRequestsComeOldestFirstAndOnlyItsOwn() {
        Character owner = savedCharacter("Frostbolt", OWNER);
        LfgListing listing = publish(owner, Bracket.THREE_VS_THREE);
        LfgListing other = publish(owner, Bracket.TWO_VS_TWO);
        JoinRequest newer = JoinRequest.request(
                savedCharacter("Ember", REQUESTER_OWNER).id(), listing.id(),
                NOW.plusSeconds(60), listing.expiresAt());
        JoinRequest older = JoinRequest.request(
                savedCharacter("Cinder", new PlayerId(UUID.randomUUID())).id(), listing.id(),
                NOW, listing.expiresAt());
        lifecycle.save(newer);
        lifecycle.save(older);
        pendingRequest(savedCharacter("Ash", new PlayerId(UUID.randomUUID())).id(), other, OWNER);

        assertThat(joinRequests.findByListing(listing.id())).containsExactly(older, newer);

        lifecycle.withdraw(listing.id(), owner.id(), NOW);

        assertThat(lifecycle.findListing(listing.id())).isPresent();
        assertThat(joinRequests.findByListing(listing.id())).containsExactly(older, newer);
    }

    private static Group formedGroup(LfgListing listing, Character owner, Character requester) {
        return Group.form(listing.id(), listing.bracket(),
                new GroupMember(owner.ownerId(), owner.id()),
                new GroupMember(requester.ownerId(), requester.id()),
                NOW);
    }

    private Character savedCharacter(String name, PlayerId owner) {
        PlayersFixture.ensure(players, owner);
        Character character = Character.register(owner, new BlizzardCharacterId(nextBlizzardId()), new CharacterName(name),
                new Realm("Sanguino"), Region.EU, WowClass.MAGE,
                new GearSnapshot(new ItemLevel(675), NOW),
                Set.of(Specialization.MAGE_FROST), Map.of());
        characters.save(character);
        return character;
    }

    private LfgListing publish(Character character, Bracket bracket) {
        LfgListing listing = LfgListing.publish(character.id(), bracket,
                Specialization.MAGE_FROST, Set.of(Language.ES), SCHEDULE, NOW, TTL);
        listings.publish(listing);
        return listing;
    }

    private JoinRequest pendingRequest(CharacterId requesterId, LfgListing listing,
                                       PlayerId ownerId) {
        JoinRequest request = JoinRequest.request(requesterId, listing.id(), NOW,
                listing.expiresAt());
        lifecycle.save(request);
        return request;
    }

    private int countIn(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    private String statusOf(com.pvpwow.lfg.domain.listing.ListingId listingId) {
        return jdbc.queryForObject(
                "select status from lfg_listings where id = ?", String.class, listingId.value());
    }

    private String kindOf(com.pvpwow.lfg.domain.listing.ListingId listingId) {
        return jdbc.queryForObject(
                "select kind from listing_outcomes where listing_id = ?", String.class,
                listingId.value());
    }

    private UUID characterOf(com.pvpwow.lfg.domain.listing.ListingId listingId) {
        return jdbc.queryForObject(
                "select character_id from listing_outcomes where listing_id = ?",
                UUID.class, listingId.value());
    }

    private String statusOfRequest(com.pvpwow.lfg.domain.join.JoinRequestId joinRequestId) {
        return jdbc.queryForObject(
                "select status from join_requests where id = ?", String.class,
                joinRequestId.value());
    }

    /**
     * A Blizzard id nobody has used yet.
     *
     * <p>Every character needs its own: the unique index is on
     * (region, blizzard_character_id), and that index is the law of the
     * import - one Blizzard character, one row.
     */
    private static long nextBlizzardId() {
        return BLIZZARD_IDS.incrementAndGet();
    }
}
