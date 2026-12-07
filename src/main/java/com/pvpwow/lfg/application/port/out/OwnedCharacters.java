package com.pvpwow.lfg.application.port.out;

import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.player.PlayerId;

import java.util.List;

/**
 * Driven port: the characters a player owns. Kept apart from
 * {@link Characters} because it answers a different question (a list, not an
 * identity lookup).
 */
public interface OwnedCharacters {

    /** The owner's characters, ordered by region and then by name, in SQL. */
    List<Character> findByOwner(PlayerId owner);
}
