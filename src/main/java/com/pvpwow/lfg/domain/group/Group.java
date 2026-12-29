package com.pvpwow.lfg.domain.group;

import com.pvpwow.lfg.domain.character.Bracket;
import com.pvpwow.lfg.domain.listing.ListingId;
import com.pvpwow.lfg.domain.player.PlayerId;
import com.pvpwow.lfg.domain.shared.DomainRuleViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A formed PvP group, born the instant a listing owner accepts a join request.
 *
 * <p>Holds the two agreeing members (the listing owner as {@code leader} and
 * the accepted requester as {@code partner}), the bracket and the origin
 * listing id. State moves only through {@link #close(Instant)}: one-shot from
 * {@link GroupStatus#ACTIVE} to {@link GroupStatus#CLOSED}.
 */
public final class Group {

    private final GroupId id;
    private final ListingId listingId;
    private final Bracket bracket;
    private final GroupMember leader;
    private final GroupMember partner;
    private final Instant createdAt;
    private GroupStatus status;
    private Instant closedAt;

    private Group(GroupId id, ListingId listingId, Bracket bracket,
                  GroupMember leader, GroupMember partner,
                  GroupStatus status, Instant createdAt, Instant closedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.listingId = Objects.requireNonNull(listingId, "listingId must not be null");
        this.bracket = Objects.requireNonNull(bracket, "bracket must not be null");
        this.leader = Objects.requireNonNull(leader, "leader must not be null");
        this.partner = Objects.requireNonNull(partner, "partner must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.closedAt = closedAt;
        if (leader.playerId().equals(partner.playerId())) {
            throw new DomainRuleViolationException("A group requires two distinct players");
        }
        if (leader.characterId().equals(partner.characterId())) {
            throw new DomainRuleViolationException("A group requires two distinct characters");
        }
        if (status == GroupStatus.ACTIVE && closedAt != null) {
            throw new DomainRuleViolationException("An active group cannot have a closedAt timestamp");
        }
        if (status == GroupStatus.CLOSED && closedAt == null) {
            throw new DomainRuleViolationException("A closed group must have a closedAt timestamp");
        }
        if (closedAt != null && closedAt.isBefore(createdAt)) {
            throw new DomainRuleViolationException(
                    "A group cannot close before it was created: %s -> %s"
                            .formatted(createdAt, closedAt));
        }
    }

    /** Forms a new ACTIVE group from an accepted handshake. */
    public static Group form(ListingId listingId, Bracket bracket,
                             GroupMember leader, GroupMember partner, Instant createdAt) {
        return new Group(new GroupId(UUID.randomUUID()), listingId, bracket,
                leader, partner, GroupStatus.ACTIVE, createdAt, null);
    }

    /** Reconstitutes a persisted group. */
    public static Group rehydrate(GroupId id, ListingId listingId, Bracket bracket,
                                  GroupMember leader, GroupMember partner,
                                  GroupStatus status, Instant createdAt, Instant closedAt) {
        return new Group(id, listingId, bracket, leader, partner, status, createdAt, closedAt);
    }

    /** Closes an ACTIVE group. One-shot: closing an already closed group is rejected. */
    public void close(Instant closedAt) {
        Objects.requireNonNull(closedAt, "closedAt must not be null");
        if (status != GroupStatus.ACTIVE) {
            throw new DomainRuleViolationException(
                    "Only an ACTIVE group can be closed, current status: %s".formatted(status));
        }
        if (closedAt.isBefore(createdAt)) {
            throw new DomainRuleViolationException(
                    "A group cannot close before it was created: %s -> %s"
                            .formatted(createdAt, closedAt));
        }
        this.status = GroupStatus.CLOSED;
        this.closedAt = closedAt;
    }

    public GroupId id() {
        return id;
    }

    public ListingId listingId() {
        return listingId;
    }

    public Bracket bracket() {
        return bracket;
    }

    public GroupMember leader() {
        return leader;
    }

    public GroupMember partner() {
        return partner;
    }

    public List<GroupMember> members() {
        return List.of(leader, partner);
    }

    public boolean includes(PlayerId playerId) {
        Objects.requireNonNull(playerId, "playerId must not be null");
        return leader.playerId().equals(playerId) || partner.playerId().equals(playerId);
    }

    public GroupStatus status() {
        return status;
    }

    public boolean isActive() {
        return status == GroupStatus.ACTIVE;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant closedAt() {
        return closedAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Group group)) {
            return false;
        }
        return id.equals(group.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Group[%s %s %s]".formatted(id, bracket, status);
    }
}
