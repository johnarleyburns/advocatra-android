<!-- SPDX-License-Identifier: AGPL-3.0-only -->
# CLAUDE.md — Advocatra for Android (`johnarleyburns/advocatra-android`)

This repo is the Android track of Advocatra, an open-source IRS
representation case management tool. The web/cloud track is
`johnarleyburns/advocatra`; the iOS track is `johnarleyburns/advocatra-ios`.
All three mirror `docs/architecture/TECHNICAL-DESIGN.md`.

## Source of truth

1. `docs/architecture/TECHNICAL-DESIGN.md` — the architecture baseline.
   Schema changes land in the web repo first and get hand-mirrored here in
   the same logical change; never invent a field or invariant here.
2. This file.
3. The GitHub issue being worked.

## Stack

- **Kotlin 2.0.21**, Java 17 toolchain, Gradle 8.9.
- **Pure core module** `:core` (Kotlin/JVM): the hand-ported mirror of
  `packages/case` and `packages/billing`. No `android.*`, Compose, Billing
  or networking imports — it must also run in plain JVM tests, which is
  how it's verified in this sandbox (no Android emulator needed).
- **`:sync`** and **`:app`** (Compose, Android Keystore-backed encrypted
  storage) are not yet created — see TECHNICAL-DESIGN.md's milestone order.

### Layout

```
settings.gradle.kts    include(":core") only, for now
core/                   pure-Kotlin/JVM mirror of packages/case + packages/billing
core/src/test/kotlin/   JUnit5 tests proving the same invariants as the
                        TS unit tests (hand-ported, not shared code)
docs/architecture/TECHNICAL-DESIGN.md   mirrored copy
```

`sync/` and `app/` exist as placeholder directories with a README only;
they are not wired into `settings.gradle.kts` yet.

## Commands

| Command | Purpose |
| --- | --- |
| `./gradlew :core:test` | pure JVM tests, no Android/network |

## Test-first, always

- Write the failing test first, watch it fail for the right reason, then
  the smallest change that passes.
- Every invariant (Tax Court requiring `TaxCourtDetails`, the fee-schedule
  guarantee window, required-field rules by pricing type) needs a `@Test`
  that proves it, matching the TS package's test for the same rule.
- No sleeping or wall-clock reads in tests; pass `now`/`Instant` explicitly.

## Money and data invariants

- Money amounts are `Int` cents, never `Float`/`Double` for currency math
  that isn't explicitly a quantity like hours.
- SSN/EIN and other PII fields must never appear in a log in the clear.
- `MINIMUM_GUARANTEE_DAYS` is 30; `FeeSchedule.create` refuses less without
  an explicit `overrideReason`.

## License and dependencies

- **AGPL-3.0-only**, sole copyright retained by `johnarleyburns` through
  `CLA.md`; outside PRs require the CLA check.
- SPDX header on every authored file.
- Dependencies must be MIT, BSD, Apache-2.0, ISC, 0BSD or CC0.
- Advocatra is an independent implementation; its architecture is
  consciously modeled on Saldima's public design (same author) — see
  `NOTICE`.

## Git and GitHub workflow

- One task, one small branch, one PR, squash merge. Never push to `main`.

## Hard limits for agents

1. **Never deploy, tag, or upload to the Play Console, and never touch
   secrets, environments or rulesets**, without an explicit, one-time owner
   request for that specific action.
2. Never add a GPL/AGPL dependency or copy GPL code.
3. Never commit keys, tokens, or any real taxpayer/client data.
4. Never guess a missing decision; stop and ask, or record it in
   `TECHNICAL-DESIGN.md` §9.
5. Never invent web/iOS behaviour: schema changes come from the web repo.

## Definition of done (every PR)

- A test failed first and passes now; `./gradlew :core:test` is green.
- No secrets, environments, rulesets, tags or Play Console uploads touched.

## Status

Foundational scaffold: `:core` mirrors the web repo's case/billing schema,
with JUnit5 tests proving the key invariants. No storage, sync, or UI yet.
