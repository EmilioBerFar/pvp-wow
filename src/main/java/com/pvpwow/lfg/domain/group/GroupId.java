package com.pvpwow.lfg.domain.group;

import java.util.Objects;
import java.util.UUID;

/** Identity of a formed group. */
public record GroupId(UUID value) {

    public GroupId {
        Objects.requireNonNull(value, "value must not be null");
    }
}
