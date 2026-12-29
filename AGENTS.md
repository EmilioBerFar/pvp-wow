# AGENTS.md — pvp-wow

LFG board for WoW arena PvP. Java 25, Spring Boot 4, hexagonal architecture, PostgreSQL 18 + Flyway, Testcontainers, ArchUnit. Replies to the user in Spanish; code, commits and docs in English.

## Token budget (read this first)

These rules OVERRIDE the global instructions (persona, Engram protocol, session-close protocol) for this project.

- One task per session. When the task is committed, say "Tarea cerrada: abre una sesión nueva" and stop.
- Subagents: only the four project agents in `.claude/agents/` (backend-dev, frontend-dev, tester, supervisor), and only when the user asks for them. No other subagents (explore, verify, worker, judges, reviewers): each one rebuilds the context from zero.
- Shell output: never let a command print more than ~30 lines into the conversation. Redirect to a file in %TEMP% and print only the summary or the matching error lines.

- NEVER read `docs/domain-spec.md` whole (72 KB). Find the section you need with `grep -n "^## " docs/domain-spec.md` and read only that range. Sections are `## WU<n>`, `## Error strategy`, `## Testing standard`, `## Definition of done`, `## Next step`.
- Do not read `README.md` unless the task is about the README.
- Read only the files the task touches. Use grep to locate code before opening files; open a file once per task.
- No long summaries, recaps or tables at the end of a turn: 5 lines maximum, plus the diff stat.
- Run `mvnw verify` once at the end of a unit, not after every edit. For a single class: `mvnw test -Dtest=ClassName`. Redirect build output to a file and grep it; never paste full Maven logs.
- One small unit per session. If the diff would exceed ~300 lines, stop and propose splitting it.

## Working agreement

- The user decides every design or product fork. Propose a short plan and WAIT for approval before writing code.
- Show the diff before any commit. Never commit or push without explicit approval.
- Conventional commits.

## Architecture rules

- `domain/`: plain Java, zero Spring/JPA imports (ArchUnit enforces it). Objects are born valid: no setters, no `validate()`. VOs are records; aggregates are classes with id equality.
- Presence = Bean Validation on DTOs (422). Format = `WireParsing`. Business rules = domain value objects.
- Errors: domain throws `DomainRuleViolationException` (422); not found or not yours = identical 404 (anti-enumeration).
- Ordering of UUIDs and pagination happens only in SQL. Every listing close goes through `ListingCloser.close()`.
- Never edit an applied Flyway migration; add a new one.

## Memory (Engram)

- The global "PROACTIVE SAVE TRIGGERS" and "SESSION CLOSE PROTOCOL" do NOT apply here: no automatic saves, no session summary saved at the end.

- Save ONLY: design decisions taken by the user, and non-trivial bugs with their root cause. One short observation each.
- Do NOT save progress, session summaries, file lists or minor findings.
- Search memory only at the start of a new task, with a specific query. The spec is the source of truth; memory is for what the spec does not say.
