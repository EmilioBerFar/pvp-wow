package com.pvpwow.lfg.adapters.out.persistence;

import com.pvpwow.lfg.domain.character.Bracket;
import com.pvpwow.lfg.domain.group.GroupStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Relational shape of the {@link com.pvpwow.lfg.domain.group.Group} aggregate. */
@Entity
@Table(name = "lfg_groups")
class GroupEntity {

    @Id
    private UUID id;

    @Column(name = "listing_id", nullable = false)
    private UUID listingId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Bracket bracket;

    @Column(name = "leader_player_id", nullable = false)
    private UUID leaderPlayerId;

    @Column(name = "leader_character_id", nullable = false)
    private UUID leaderCharacterId;

    @Column(name = "partner_player_id", nullable = false)
    private UUID partnerPlayerId;

    @Column(name = "partner_character_id", nullable = false)
    private UUID partnerCharacterId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private GroupStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected GroupEntity() {
        // JPA
    }

    UUID id() { return id; }
    UUID listingId() { return listingId; }
    Bracket bracket() { return bracket; }
    UUID leaderPlayerId() { return leaderPlayerId; }
    UUID leaderCharacterId() { return leaderCharacterId; }
    UUID partnerPlayerId() { return partnerPlayerId; }
    UUID partnerCharacterId() { return partnerCharacterId; }
    GroupStatus status() { return status; }
    Instant createdAt() { return createdAt; }
    Instant closedAt() { return closedAt; }

    void setId(UUID id) { this.id = id; }
    void setListingId(UUID listingId) { this.listingId = listingId; }
    void setBracket(Bracket bracket) { this.bracket = bracket; }
    void setLeaderPlayerId(UUID leaderPlayerId) { this.leaderPlayerId = leaderPlayerId; }
    void setLeaderCharacterId(UUID leaderCharacterId) { this.leaderCharacterId = leaderCharacterId; }
    void setPartnerPlayerId(UUID partnerPlayerId) { this.partnerPlayerId = partnerPlayerId; }
    void setPartnerCharacterId(UUID partnerCharacterId) { this.partnerCharacterId = partnerCharacterId; }
    void setStatus(GroupStatus status) { this.status = status; }
    void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
}
