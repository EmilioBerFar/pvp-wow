package com.pvpwow.lfg.application.service;

import com.pvpwow.lfg.application.port.in.ListMyCharacters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.OwnedCharacters;
import com.pvpwow.lfg.domain.character.EvidenceFreshness;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** ListMyCharacters, orchestrated: resolve the caller first, then read and label. */
public final class ListMyCharactersService implements ListMyCharacters {

    private final OwnedCharacters owned;
    private final CurrentPlayerProvider currentPlayer;
    private final Clock clock;

    public ListMyCharactersService(OwnedCharacters owned, CurrentPlayerProvider currentPlayer,
                                   Clock clock) {
        this.owned = Objects.requireNonNull(owned, "owned must not be null");
        this.currentPlayer = Objects.requireNonNull(currentPlayer, "currentPlayer must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public List<MyCharacter> list() {
        Instant now = clock.instant();
        return owned.findByOwner(currentPlayer.currentPlayer()).stream()
                .map(character -> new MyCharacter(character,
                        EvidenceFreshness.isStale(character.gear().observedAt(), now)))
                .toList();
    }
}
