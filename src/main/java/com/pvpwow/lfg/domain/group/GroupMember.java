package com.pvpwow.lfg.domain.group;

import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.player.PlayerId;

import java.util.Objects;

/** One participant in a group: the player and the character they joined with. */
public record GroupMember(PlayerId playerId, CharacterId characterId) {

    public GroupMember {
        Objects.requireNonNull(playerId, "playerId must not be null");
        Objects.requireNonNull(characterId, "characterId must not be null");
    }
}
