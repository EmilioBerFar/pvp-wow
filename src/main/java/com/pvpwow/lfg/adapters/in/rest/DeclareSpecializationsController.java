package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.port.in.DeclareSpecializations;
import com.pvpwow.lfg.application.port.in.DeclareSpecializations.DeclaredCharacter;
import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.character.Specialization;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The player declares what they are willing to play.
 *
 * <p>The character arrives from Blizzard with ONE specialization - the active
 * one - and a player who queues as Frost AND Arcane is the normal arena case.
 * The board filters and orders by specialization, so a character with only one
 * declared spec hides half of what the player wants to play. This is the door
 * that says the rest.
 *
 * <p>It REPLACES the whole set, because the answer is "these are the
 * specializations I play" and a set that only ever grew would keep claiming
 * specializations the player has given up.
 */
@RestController
@RequestMapping("/api/characters")
public final class DeclareSpecializationsController {

    private final DeclareSpecializations declareSpecializations;

    public DeclareSpecializationsController(DeclareSpecializations declareSpecializations) {
        this.declareSpecializations = declareSpecializations;
    }

    @PutMapping("/{characterId}/specializations")
    DeclaredSpecializationsResponse declare(
            @PathVariable String characterId,
            @Valid @RequestBody DeclareSpecializationsRequest request) {

        DeclaredCharacter declared = declareSpecializations.declare(
                request.toCommand(new CharacterId(uuid(characterId))));
        return DeclaredSpecializationsResponse.from(declared);
    }

    private static UUID uuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException malformed) {
            // A segment that is not a UUID cannot name a character either, so
            // it gets the same 404 and the same body. The anti-enumeration
            // rule stays total: no path reveals whether a character exists.
            throw com.pvpwow.lfg.application.error.ResourceNotFoundException.characterNotFound();
        }
    }

    /**
     * Wire representation of a declaration.
     *
     * <p>The specializations are REQUIRED and not empty. An empty declaration
     * is a business rejection, and the domain says so - but it says it with
     * the reason, which is better than a missing field.
     */
    record DeclareSpecializationsRequest(
            @NotEmpty Set<@NotNull String> specs) {

        DeclareSpecializations.DeclareSpecializationsCommand toCommand(CharacterId characterId) {
            Set<Specialization> declared = specs.stream()
                    .map(spec -> WireParsing.parseEnum(Specialization.class, spec))
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
            return new DeclareSpecializations.DeclareSpecializationsCommand(characterId, declared);
        }
    }

    /**
     * The character as it is now.
     */
    record DeclaredSpecializationsResponse(UUID characterId, List<Specialization> specs) {

        static DeclaredSpecializationsResponse from(DeclaredCharacter declared) {
            return new DeclaredSpecializationsResponse(
                    declared.characterId().value(),
                    declared.specs().stream().sorted().toList());
        }
    }
}
