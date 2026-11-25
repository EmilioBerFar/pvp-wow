package com.pvpwow.lfg.application.port.out;

import com.pvpwow.lfg.domain.character.Bracket;
import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.character.Specialization;
import com.pvpwow.lfg.domain.listing.LfgListing;
import com.pvpwow.lfg.domain.listing.ListingId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Driven port: listing persistence and listing-specific queries. */
public interface Listings {

    /**
     * Persists a newly published listing. The adapter owns the publication
     * law: in one transaction it expires due ACTIVE rows for the same
     * character and bracket, then inserts this one. The database's partial
     * unique index arbitrates concurrent publishers.
     */
    void publish(LfgListing listing);

    /**
     * Whether the character already has a listing that is ACTIVE and not due
     * at {@code now}. An ACTIVE row past its expiration is logically expired,
     * even before a cleanup job updates its status.
     *
     * <p>This is the advisory duplicate check. {@link #publish} backs it with
     * a database constraint because concurrent publishers can race past any
     * application-level query.
     */
    boolean hasActiveFor(CharacterId characterId, Bracket bracket, Instant now);

    /**
     * The character's listings that are ACTIVE and not yet due, with the
     * specialization each one is pinned to.
     *
     * <p>WHY THIS QUERY EXISTS: a listing says "I will play Frost in 3v3
     * tonight", and the specialization is PINNED at publish time - changing
     * the character's declared specializations must not silently change what
     * a listing means. But the opposite is also true: a listing pinned to a
     * specialization the character no longer declares is a listing nobody can
     * honour, and the board would show a searcher a candidate who cannot
     * play the role they were looking for.
     *
     * <p>So the declaration is checked against the live listings before it
     * is saved, and a declaration that would break one is refused with the
     * listing and the specialization named.
     *
     * <p>"Active" here means ACTIVE and not yet due: an overdue row is
     * logically expired even before the retention sweep marks it, and a
     * listing that is already dead does not block the player.
     */
    List<ActiveListing> activeListingsOf(CharacterId characterId, Instant now);

    /**
     * One live listing: what it says and which specialization it is pinned to.
     */
    record ActiveListing(ListingId listingId, Specialization spec) {

        public ActiveListing {
            Objects.requireNonNull(listingId, "listingId must not be null");
            Objects.requireNonNull(spec, "spec must not be null");
        }
    }
}
