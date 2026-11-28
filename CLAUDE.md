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
- **`:vault`** (pure Kotlin/JVM, like `:core`): the real vault --
  `createVault`/`unlockVaultWith*`, local on-disk storage, and the cloud
  networking client. Everything it needs (`javax.crypto` for AES-GCM/
  PBKDF2/HMAC, `java.net.http.HttpClient` for networking, plain
  `java.io.File` for storage) is standard JDK, not `android.*` --
  unlike iOS's CryptoKit/Keychain, none of this needs a real device or
  emulator to test, which is why it's fully covered by real, passing
  tests (not a blind spot).
- **`:app`** (Compose, Android Keystore-backed encrypted storage of the
  unwrapped master key) is **not yet created** — this is the one piece
  that genuinely needs `android.*` (Keystore, biometric prompt) and a
  real Android Gradle Plugin module, which this repo's CI doesn't set up
  yet (no Android SDK step — `ci.yml` only ever runs plain-JVM Gradle
  tasks). See TECHNICAL-DESIGN.md's milestone order.

### Layout

```
settings.gradle.kts    include(":core", ":vault")
core/                   pure-Kotlin/JVM mirror of packages/case + packages/billing
core/src/test/kotlin/   JUnit5 tests proving the same invariants as the
                        TS unit tests (hand-ported, not shared code)
vault/                  pure-Kotlin/JVM vault: crypto/ (Pbkdf2, Hkdf, Envelope,
                        VaultKey, DataKey, RecoveryCode), Manifest, VaultAccess,
                        VaultRecordsSummary, VaultSnapshot, storage/LocalVaultStore,
                        networking/AdvocatraCloudClient
vault/src/test/kotlin/  round-trip tests plus CrossPlatformFixtureVectorsTest.kt --
                        hardcoded vectors from advocatra's
                        scripts/generate-vault-fixtures.mjs proving byte-identical
                        output against the real web implementation
docs/architecture/TECHNICAL-DESIGN.md   mirrored copy
```

`sync/` and `app/` exist as placeholder directories with a README only;
they are not wired into `settings.gradle.kts` yet. `sync/`'s eventual
job (snapshot upload/lease) is being scoped separately; `app/` needs the
Android SDK/Keystore decision above before it can exist for real.

## Commands

| Command | Purpose |
| --- | --- |
| `./gradlew :core:test` | pure JVM tests, no Android/network |
| `./gradlew :vault:test` | pure JVM tests for the vault -- crypto, storage, networking, no Android/emulator needed |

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

- A test failed first and passes now; `./gradlew :core:test :vault:test` is green.
- No secrets, environments, rulesets, tags or Play Console uploads touched.

## Status

Foundational scaffold: `:core` mirrors the web repo's case/billing schema,
with JUnit5 tests proving the key invariants.

The real vault now exists too: `:vault` (found missing entirely by a
cross-platform audit -- an exhaustive grep across this repo turned up
zero vault/crypto code before this) has `createVault`/
`unlockWithPassphrase`/`unlockWithRecoveryCode`, independently
implemented against `javax.crypto` -- verified byte-identical to the
real web implementation where cross-platform interop matters (not just
internally consistent), via hardcoded vectors from `advocatra`'s
`scripts/generate-vault-fixtures.mjs` in
`CrossPlatformFixtureVectorsTest.kt`. The wrap step is AES-256-GCM, not
AES-KW, matching web/iOS (see `advocatra`'s `TECHNICAL-DESIGN.md` §5).
`LocalVaultStore` persists the manifest/snapshot on disk (injected
directory, so it's real Android storage once `:app` passes
`Context.filesDir`), plus a `deviceId()` generated once and reused
across syncs. `AdvocatraCloudClient` covers login,
`GET`/`PUT /vault/manifest`, `GET`/`POST /vault/snapshot`, and
`POST /vault/lease` -- the full client-side half of snapshot sync now
exists (`acquireLease`/`uploadSnapshot`, with a dedicated
`VaultSyncConflictException` on a 409, never silently retried or
merged, per `TECHNICAL-DESIGN.md` §7). Everything in `:vault` is plain
JDK (`javax.crypto`, `java.net.http`, `java.io.File`) with **no**
`android.*` import, so unlike iOS's Darwin-gated crypto, none of it is
a testing blind spot -- all 35 tests run for real in this repo's own
CI, no emulator needed.

Not yet done, and genuinely blocked on a decision rather than just
unwritten: Android-Keystore-backed biometric gating of the unwrapped
master key (iOS's `VaultKeychain` equivalent), any Compose UI, and a
real `:app` module -- these need the Android Gradle Plugin, a
`compileSdk`/`minSdk` choice, and an Android-SDK CI job that doesn't
exist yet. Until `:app` exists, `acquireLease`/`uploadSnapshot` have no
UI action wired to them (iOS's equivalent "Sync Now" button has nowhere
to live here yet) -- the client capability is real and tested, the app
to use it isn't. `:sync` stays an unused placeholder; its job moved
into `:vault` instead, matching how `AdvocatraSync` never became a
separate module on iOS either.
