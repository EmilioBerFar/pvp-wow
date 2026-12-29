package com.pvpwow.lfg.domain.group;

import com.pvpwow.lfg.domain.character.Bracket;
import com.pvpwow.lfg.domain.character.CharacterId;
import com.pvpwow.lfg.domain.listing.ListingId;
import com.pvpwow.lfg.domain.player.PlayerId;
import com.pvpwow.lfg.domain.shared.DomainRuleViolationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GroupTest {

    private static final Instant CREATED_AT = Instant.parse("2026-11-03T10:00:00Z");
    private static final ListingId LISTING = new ListingId(UUID.randomUUID());
    private static final PlayerId LEADER_PLAYER = new PlayerId(UUID.randomUUID());
    private static final PlayerId PARTNER_PLAYER = new PlayerId(UUID.randomUUID());
    private static final CharacterId LEADER_CHAR = new CharacterId(UUID.randomUUID());
    private static final CharacterId PARTNER_CHAR = new CharacterId(UUID.randomUUID());
    private static final GroupMember LEADER = new GroupMember(LEADER_PLAYER, LEADER_CHAR);
    private static final GroupMember PARTNER = new GroupMember(PARTNER_PLAYER, PARTNER_CHAR);

    @Test
    void formingAGroupStartsActiveWithBothMembers() {
        Group group = Group.form(LISTING, Bracket.THREE_VS_THREE, LEADER, PARTNER, CREATED_AT);

        assertThat(group.id()).isNotNull();
        assertThat(group.listingId()).isEqualTo(LISTING);
        assertThat(group.bracket()).isEqualTo(Bracket.THREE_VS_THREE);
        assertThat(group.status()).isEqualTo(GroupStatus.ACTIVE);
        assertThat(group.isActive()).isTrue();
        assertThat(group.createdAt()).isEqualTo(CREATED_AT);
        assertThat(group.closedAt()).isNull();
        assertThat(group.members()).containsExactly(LEADER, PARTNER);
        assertThat(group.includes(LEADER_PLAYER)).isTrue();
        assertThat(group.includes(PARTNER_PLAYER)).isTrue();
        assertThat(group.includes(new PlayerId(UUID.randomUUID()))).isFalse();
    }

    @Test
    void aPlayerCannotFormAGroupWithThemselves() {
        GroupMember samePlayerOtherChar = new GroupMember(LEADER_PLAYER, PARTNER_CHAR);

        assertThatThrownBy(() -> Group.form(
                LISTING, Bracket.TWO_VS_TWO, LEADER, samePlayerOtherChar, CREATED_AT))
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessageContaining("distinct players");
    }

    @Test
    void closingAnActiveGroupRecordsClosedAtAndIsOneShot() {
        Group group = Group.form(LISTING, Bracket.TWO_VS_TWO, LEADER, PARTNER, CREATED_AT);
        Instant closedAt = CREATED_AT.plusSeconds(300);

        group.close(closedAt);

        assertThat(group.status()).isEqualTo(GroupStatus.CLOSED);
        assertThat(group.isActive()).isFalse();
        assertThat(group.closedAt()).isEqualTo(closedAt);
        assertThatThrownBy(() -> group.close(closedAt.plusSeconds(1)))
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessageContaining("Only an ACTIVE group can be closed");
    }

    @Test
    void closingBeforeCreationIsRejected() {
        Group group = Group.form(LISTING, Bracket.TWO_VS_TWO, LEADER, PARTNER, CREATED_AT);

        assertThatThrownBy(() -> group.close(CREATED_AT.minusSeconds(1)))
                .isInstanceOf(DomainRuleViolationException.class)
                .hasMessageContaining("before it was created");
    }

    @Test
    void rehydratingInconsistentStatusAndClosedAtIsRejected() {
        GroupId id = new GroupId(UUID.randomUUID());

        assertThatThrownBy(() -> Group.rehydrate(id, LISTING, Bracket.TWO_VS_TWO,
                LEADER, PARTNER, GroupStatus.ACTIVE, CREATED_AT, CREATED_AT))
                .isInstanceOf(DomainRuleViolationException.class);
        assertThatThrownBy(() -> Group.rehydrate(id, LISTING, Bracket.TWO_VS_TWO,
                LEADER, PARTNER, GroupStatus.CLOSED, CREATED_AT, null))
                .isInstanceOf(DomainRuleViolationException.class);
    }

    @Test
    void equalityIsById() {
        GroupId id = new GroupId(UUID.randomUUID());
        Group a = Group.rehydrate(id, LISTING, Bracket.TWO_VS_TWO,
                LEADER, PARTNER, GroupStatus.ACTIVE, CREATED_AT, null);
        Group b = Group.rehydrate(id, LISTING, Bracket.THREE_VS_THREE,
                LEADER, PARTNER, GroupStatus.CLOSED, CREATED_AT, CREATED_AT);

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
    }
}
