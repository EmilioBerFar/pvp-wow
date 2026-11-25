package com.pvpwow.lfg.application.service;

import com.pvpwow.lfg.application.error.ResourceNotFoundException;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations.DeclareSpecializationsCommand;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations.DeclaredCharacter;
import com.pvpwow.lfg.application.port.out.Characters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.Listings;
import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.character.Specialization;
import com.pvpwow.lfg.domain.player.PlayerId;
import com.pvpwow.lfg.domain.shared.DomainRuleViolationException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * DeclareSpecializations, orchestrated.
 *
 * <p>The caller is resolved FIRST, and the character is fetched by id: the
 * ownership rule is the same as everywhere else in this application. A
 * character that does not exist and a character that belongs to another
 * player are the SAME 404 with the SAME body, because a path that reveals
 * whether a character exists is an enumeration.
 *
 * <p>The domain does the rest: it refuses an empty declaration and a
 * specialization of another class, and says why.
 */
public final class DeclareSpecializationsService implements DeclareSpecializations {

    private final Characters characters;
    private final Listings listings;
    private final CurrentPlayerProvider currentPlayer;
    private final Clock clock;

    public DeclareSpecializationsService(Characters characters,
                                         Listings listings,
                                         CurrentPlayerProvider currentPlayer,
                                         Clock clock) {
        this.characters = Objects.requireNonNull(characters, "characters must not be null");
        this.listings = Objects.requireNonNull(listings, "listings must not be null");
        this.currentPlayer = Objects.requireNonNull(currentPlayer, "currentPlayer must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public DeclaredCharacter declare(DeclareSpecializationsCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        PlayerId caller = currentPlayer.currentPlayer();

        Character character = characters.findById(command.characterId())
                .orElseThrow(ResourceNotFoundException::characterNotFound);
        if (!character.ownerId().equals(caller)) {
            // Deliberately identical to the absent-id branch.
            throw ResourceNotFoundException.characterNotFound();
        }

        // THE DOMAIN DOES NOT KNOW ABOUT LISTINGS, and it should not: a
        // listing is another aggregate. But the declaration and the live
        // listings have to agree, and that is a rule about TWO aggregates, so
        // it belongs HERE.
        //
        // A listing says "I will play Frost in 3v3 tonight", and the
        // specialization is PINNED at publish time - changing the declared
        // specs must not silently change what a listing means. The opposite
        // is also true: a listing pinned to a specialization the character no
        // longer declares is a listing nobody can honour, and the board would
        // show a searcher a candidate who cannot play the role they were
        // looking for.
        //
        // So the declaration is refused while a live listing would break,
        // and the message names the listing and the specialization: the
        // player withdraws the listing first, and then declares.
        Set<Specialization> dropped = droppedSpecializations(character.specs(), command.specs());
        if (!dropped.isEmpty()) {
            refuseIfALiveListingPins(character, dropped);
        }

        // The aggregate validates the declaration: not empty, and every
        // specialization belongs to the class the character plays.
        Character declared = character.declare(command.specs());
        characters.save(declared);

        return new DeclaredCharacter(declared.id(), declared.specs());
    }

    /**
     * The specializations the declaration REMOVES.
     */
    private static Set<Specialization> droppedSpecializations(
            Set<Specialization> current, Set<Specialization> declared) {
        Set<Specialization> dropped = new java.util.LinkedHashSet<>(current);
        dropped.removeAll(declared);
        return dropped;
    }

    /**
     * Refuses the declaration when a live listing is pinned to a
     * specialization the declaration removes.
     */
    private void refuseIfALiveListingPins(Character character, Set<Specialization> dropped) {
        List<Listings.ActiveListing> live =
                listings.activeListingsOf(character.id(), clock.instant());
        for (Listings.ActiveListing listing : live) {
            if (dropped.contains(listing.spec())) {
                throw new DomainRuleViolationException(
                        "Listing %s is pinned to %s: withdraw it before declaring %s"
                                .formatted(listing.listingId().value(),
                                        listing.spec(),
                                        listing.spec()));
            }
        }
    }
}
