package com.pvpwow.lfg.application.port.in;

import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.character.Specialization;

import java.util.Objects;
import java.util.Set;

/**
 * Driving port: declare which specializations a character plays.
 *
 * <p>WHY THIS EXISTS: the character is created with the active
 * specialization Blizzard reports - the only one the player could have
 * declared without typing it. But a player who queues as Frost AND Arcane is
 * the normal arena case, and the board filters and orders by
 * specialization. With only one declared spec, half of what the player wants
 * to play is invisible on the board.
 *
 * <p>And there was no other way to declare them: the manual registration is
 * gone (a board where anybody can insert a character with any rating is a
 * board nobody can trust), and an observation never rewrites the declared
 * facts. So without this use case the specs of a character could only be
 * changed in the database.
 *
 * <p>IT REPLACES THE WHOLE SET: the answer is "these are the specializations
 * I play", and a set that only ever grew would keep claiming specializations
 * the player has given up.
 */
public interface DeclareSpecializations {

    /**
     * Declares the specializations of one of the caller's own characters.
     *
     * @return the character, with the declared specializations.
     */
    DeclaredCharacter declare(DeclareSpecializationsCommand command);

    record DeclareSpecializationsCommand(
            CharacterId characterId,
            Set<Specialization> specs) {

        public DeclareSpecializationsCommand {
            Objects.requireNonNull(characterId, "characterId must not be null");
            // A missing set is not a wiring bug: it normalizes to empty, and
            // the DOMAIN decides the semantics - an empty declaration is a
            // business rejection, because a character with no specialization
            // matches nothing on the board.
            specs = specs == null ? Set.of() : Set.copyOf(specs);
        }
    }

    /**
     * The character as it is now.
     */
    record DeclaredCharacter(
            CharacterId characterId,
            Set<Specialization> specs) {

        public DeclaredCharacter {
            Objects.requireNonNull(characterId, "characterId must not be null");
            Objects.requireNonNull(specs, "specs must not be null");
            specs = Set.copyOf(specs);
        }
    }
}
