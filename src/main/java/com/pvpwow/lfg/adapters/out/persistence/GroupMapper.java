package com.pvpwow.lfg.adapters.out.persistence;

import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.group.Group;
import com.pvpwow.lfg.domain.group.GroupId;
import com.pvpwow.lfg.domain.group.GroupMember;
import com.pvpwow.lfg.domain.listing.ListingId;
import com.pvpwow.lfg.domain.player.PlayerId;

/** Total translation between the Group aggregate and its row. */
final class GroupMapper {

    private GroupMapper() {
    }

    static GroupEntity toEntity(Group group) {
        GroupEntity entity = new GroupEntity();
        entity.setId(group.id().value());
        entity.setListingId(group.listingId().value());
        entity.setBracket(group.bracket());
        entity.setLeaderPlayerId(group.leader().playerId().value());
        entity.setLeaderCharacterId(group.leader().characterId().value());
        entity.setPartnerPlayerId(group.partner().playerId().value());
        entity.setPartnerCharacterId(group.partner().characterId().value());
        entity.setStatus(group.status());
        entity.setCreatedAt(group.createdAt());
        entity.setClosedAt(group.closedAt());
        return entity;
    }

    static Group toDomain(GroupEntity entity) {
        return Group.rehydrate(
                new GroupId(entity.id()),
                new ListingId(entity.listingId()),
                entity.bracket(),
                new GroupMember(new PlayerId(entity.leaderPlayerId()),
                        new CharacterId(entity.leaderCharacterId())),
                new GroupMember(new PlayerId(entity.partnerPlayerId()),
                        new CharacterId(entity.partnerCharacterId())),
                entity.status(),
                entity.createdAt(),
                entity.closedAt());
    }
}
