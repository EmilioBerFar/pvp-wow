-- Formed arena groups, created atomically when a listing owner accepts a
-- join request.
--
-- listing_id has NO foreign key on purpose: completed listings are deleted
-- after the retention window (WU16), and a group must outlive the listing
-- that created it.

create table lfg_groups (
    id                   uuid                     primary key,
    listing_id           uuid                     not null,
    bracket              varchar(255)             not null,
    leader_player_id     uuid                     not null references players (id) on delete cascade,
    leader_character_id  uuid                     not null references characters (id) on delete cascade,
    partner_player_id    uuid                     not null references players (id) on delete cascade,
    partner_character_id uuid                     not null references characters (id) on delete cascade,
    status               varchar(255)             not null,
    created_at           timestamp with time zone not null,
    closed_at            timestamp with time zone,
    constraint chk_lfg_groups_distinct_players check (leader_player_id <> partner_player_id),
    constraint chk_lfg_groups_distinct_characters check (leader_character_id <> partner_character_id),
    constraint chk_lfg_groups_status_closed_at check (
        (status = 'ACTIVE' and closed_at is null)
        or (status = 'CLOSED' and closed_at is not null and closed_at >= created_at)
    )
);

create index ix_lfg_groups_leader_player
    on lfg_groups (leader_player_id, created_at desc, id asc);

create index ix_lfg_groups_partner_player
    on lfg_groups (partner_player_id, created_at desc, id asc);
