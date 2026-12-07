package com.pvpwow.lfg.adapters.in.rest;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.pvpwow.lfg.application.port.in.ListMyCharacters.MyCharacter;

/**
 * An item of the caller's character list: the character sheet plus the gear
 * freshness label the publish form shows. The sheet itself is unchanged.
 */
record MyCharacterResponse(@JsonUnwrapped CharacterResponse character, boolean gearStale) {

    static MyCharacterResponse from(MyCharacter mine) {
        return new MyCharacterResponse(CharacterResponse.from(mine.character()), mine.gearStale());
    }
}
