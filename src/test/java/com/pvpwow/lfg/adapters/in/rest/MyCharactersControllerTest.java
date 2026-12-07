package com.pvpwow.lfg.adapters.in.rest;

import com.pvpwow.lfg.application.port.in.GetCharacter;
import com.pvpwow.lfg.application.port.in.ListMyCharacters;
import com.pvpwow.lfg.application.port.out.CurrentPlayerProvider;
import com.pvpwow.lfg.application.port.out.OwnedCharacters;
import com.pvpwow.lfg.application.service.ListMyCharactersService;
import com.pvpwow.lfg.domain.character.BlizzardCharacterId;
import com.pvpwow.lfg.domain.character.Character;
import com.pvpwow.lfg.domain.character.CharacterName;
import com.pvpwow.lfg.domain.character.GearSnapshot;
import com.pvpwow.lfg.domain.character.ItemLevel;
import com.pvpwow.lfg.domain.character.Realm;
import com.pvpwow.lfg.domain.character.Region;
import com.pvpwow.lfg.domain.character.Specialization;
import com.pvpwow.lfg.domain.character.WowClass;
import com.pvpwow.lfg.domain.player.PlayerId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web slice of {@code GET /api/characters}: the session is the only selector. */
@WebMvcTest(GetCharacterController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(MyCharactersControllerTest.Wiring.class)
class MyCharactersControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");
    private static final PlayerId ME = new PlayerId(UUID.randomUUID());
    private static final PlayerId SOMEONE_ELSE = new PlayerId(UUID.randomUUID());

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsOnlyTheCallersCharactersInTheOrderTheStoreGaveThem() throws Exception {
        mockMvc.perform(get("/api/characters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Alpha"))
                .andExpect(jsonPath("$[1].name").value("Bravo"))
                .andExpect(jsonPath("$[0].gearStale").value(false))
                .andExpect(jsonPath("$[1].gearStale").value(true))
                .andExpect(jsonPath("$[0].ownerId").doesNotExist());
    }

    private static Character character(PlayerId owner, String name, String observedAt) {
        return Character.register(owner, new BlizzardCharacterId(name.hashCode()),
                new CharacterName(name), new Realm("sanguino"), Region.EU, WowClass.MAGE,
                new GearSnapshot(new ItemLevel(675), Instant.parse(observedAt)),
                Set.of(Specialization.MAGE_FROST), Map.of());
    }

    @TestConfiguration
    static class Wiring {

        @Bean
        GetCharacter getCharacter() {
            return mock(GetCharacter.class);
        }

        @Bean
        ListMyCharacters listMyCharacters() {
            List<Character> all = List.of(character(ME, "Alpha", "2026-12-01T00:00:00Z"), character(ME, "Bravo", "2026-10-01T00:00:00Z"),
                    character(SOMEONE_ELSE, "Zed", "2026-12-01T00:00:00Z"));
            OwnedCharacters store = owner -> all.stream()
                    .filter(c -> c.ownerId().equals(owner)).toList();
            CurrentPlayerProvider me = () -> ME;
            return new ListMyCharactersService(store, me, Clock.fixed(NOW, ZoneOffset.UTC));
        }
    }
}
