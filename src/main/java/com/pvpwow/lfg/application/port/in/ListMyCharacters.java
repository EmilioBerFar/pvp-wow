package com.pvpwow.lfg.application.port.in;

import com.pvpwow.lfg.domain.character.Character;

import java.util.List;

/**
 * Driving port: the caller's own characters. The session is the only
 * selector; there is no way to ask for another player's list.
 */
public interface ListMyCharacters {

    List<MyCharacter> list();

    /** A character with its freshness label; the observed facts stay untouched. */
    record MyCharacter(Character character, boolean gearStale) {
    }
}
