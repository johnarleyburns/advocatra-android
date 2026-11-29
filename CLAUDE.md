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
- **`:app`** (`com.android.application`, Compose) now exists as a real,
  CI-built module — **minSdk 26, compileSdk/targetSdk 35, AGP 8.7.2**
  (the Gradle-8.9-compatible band), Compose via the Kotlin-matched
  `org.jetbrains.kotlin.plugin.compose` plugin. It now has a real
  vault stage machine (bootstrapping/create-vault/locked/show-recovery-
  code/connected, mirroring iOS's `VaultFlowViewModel`) and
  Android-Keystore-backed storage of the unwrapped master key via
  `androidx.security:security-crypto`, gated by `androidx.biometric`
  `BiometricPrompt` on subsequent unlocks (falling back to passphrase/
  recovery-code entry). Real per-object-type case-management UI
  (taxpayers, matters, tasks, correspondence, documents, activity) is
  still later PRs — the connected screen only shows summary counts.
- **Version catalog**: `gradle/libs.versions.toml` is now the single
  source of truth for every dependency/plugin version across all
  modules — don't go back to inline version literals in a
  `build.gradle.kts`.

### Layout

```
settings.gradle.kts    include(":core", ":vault", ":app")
gradle/libs.versions.toml  the one place every dependency/plugin version is pinned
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
app/                    the real Android Gradle Plugin + Compose module --
                        vaultflow/ (VaultViewModel, VaultStage, VaultKeyStorage +
                        its real KeystoreVaultKeyStorage impl, BiometricAuthenticator)
                        and vaultflow/ui/ (the Compose screen per stage)
docs/architecture/TECHNICAL-DESIGN.md   mirrored copy
```

`sync/` still exists as a placeholder directory with a README only, not
wired into `settings.gradle.kts` -- its eventual job (snapshot
upload/lease) already moved into `:vault` instead (see Status).

## Commands

| Command | Purpose |
| --- | --- |
| `./gradlew :core:test` | pure JVM tests, no Android/network |
| `./gradlew :vault:test` | pure JVM tests for the vault -- crypto, storage, networking, no Android/emulator needed |
| `./gradlew :app:assembleDebug` | builds the Android app -- needs a real Android SDK; this sandbox doesn't have one, so this only runs for real in CI (the `app` job in `ci.yml`), never locally in this environment |
| `./gradlew :app:testDebugUnitTest` | plain-JVM unit tests for `VaultViewModel`'s stage logic against a fake `VaultKeyStorage` -- also only verified in real CI, same reason |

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

- A test failed first and passes now; `./gradlew :core:test :vault:test` is green
  locally, and `:app:assembleDebug` is green in real CI (not verifiable locally
  in this sandbox -- there's no Android SDK here).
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

The `:app` module blocker is resolved: a real Android Gradle Plugin +
Compose module now exists and builds in CI (minSdk 26, compileSdk/
targetSdk 35, AGP 8.7.2, Compose via the Kotlin-matched
`org.jetbrains.kotlin.plugin.compose` plugin, `androidx.navigation:
navigation-compose` pulled in for the navigation work to come) --
currently a bootstrap-only "Hello Advocatra" screen, not yet wired to
any vault/case-management logic. A new `gradle/libs.versions.toml`
version catalog is now the single source of truth for every
dependency/plugin version (migrated `:core`/`:vault` onto it too, no
behavior change). A new `app` CI job (`android-actions/setup-android`
+ `./gradlew :app:assembleDebug`) is the only verification this module
has -- this sandbox has no Android SDK, so none of the AGP/Compose/
version-catalog wiring could be checked locally the way `:core`/
`:vault`'s pure-JVM code is; real CI is the actual gate here, same as
iOS's `apple` job.

`:vault` now has a typed `VaultRecords` (in `VaultRecords.kt`), the
real counterpart to `packages/vault/src/records.ts`'s
`VaultRecordsSchema` -- an aggregate of `:core`'s actual
`Taxpayer`/`Matter`/`CaseTask`/`Correspondence`/`ActivityLogEntry`/
`CaseDocument` classes plus a `billing` sub-object, not just the
array-length-counting `VaultRecordsSummary` that existed before. This
required `:core`'s classes to become `kotlinx.serialization`
`@Serializable` for the first time, each enum given an explicit
`@SerialName` per constant matching the TS schema's exact lowercase/
kebab string values (`TaxpayerType.INDIVIDUAL` -> `"individual"`, etc.)
-- getting this wrong would silently break cross-platform snapshot
compatibility without any test catching it, so every value was checked
directly against the real `packages/case`/`packages/billing` TS source
in `advocatra`, not assumed from the Kotlin enum names.
`FeeSchedule.publishedAt: Instant` needed a small hand-written
`InstantIso8601Serializer` (kotlinx.serialization has no `Instant`
support built in); `FeeSchedule`'s private constructor turned out to
work fine with the `@Serializable` plugin's generated serializer with
no special handling needed. `VaultSnapshot` gained typed
`decryptRecords`/`encryptRecords` alongside the existing opaque-`Data`/
summary-only paths (both kept, nothing removed). `:vault` now depends
on `:core` for the first time. All of this is pure-JVM and real-tested
locally in this sandbox exactly like the rest of `:vault` -- no Android
SDK needed for any of it.

**Known, deliberately out-of-scope gap found along the way**: `:core`'s
`FeeSchedule`/`FeeScheduleLineItem` predate this session's web-side fix
adding a required `FeeScheduleLineItem.id` and a
`FeeSchedule.guaranteeDaysOverrideReason` field (see `advocatra`'s
`CLAUDE.md` Status) -- Android's billing mirror was never updated to
match. This doesn't break anything today (an older-shaped
`FeeSchedule`/line-item JSON from Android still round-trips on Android
alone, and `ignoreUnknownKeys = true` means a newer-shaped one from
another platform decodes without crashing, just silently dropping
those two fields on this platform) but it is a real schema drift
worth its own follow-up PR, not fixed here since it's outside this
PR's scope.

The Android-Keystore-backed-key blocker is resolved too: `:app/vaultflow`
now has `VaultViewModel` (the direct analog of iOS's
`VaultFlowViewModel` -- same stage shape: bootstrapping/createVault/
locked/showRecoveryCode/connected), `VaultKeyStorage` (an interface, so
`VaultViewModel` has **zero** `android.*` imports and is unit-tested in
a plain JVM test against an in-memory fake -- no Robolectric, no
emulator, same testability discipline as `:core`/`:vault`), and
`KeystoreVaultKeyStorage` (the real implementation: the unwrapped
master key lives in an `EncryptedSharedPreferences` file whose own key
is Keystore-managed via `androidx.security.crypto.MasterKey` -- not
hand-rolled Keystore code). `BiometricAuthenticator` wraps
`androidx.biometric`'s callback-based `BiometricPrompt` as a suspend
function; this and the Compose screens (`CreateVaultScreen`,
`UnlockVaultScreen`, `RecoveryCodeScreen`, `ConnectedScreen`,
`LoadingScreen`) are UI-layer and device-dependent, with no local or CI
verification possible (no emulator anywhere in this project's tooling)
-- real device testing by the owner is the only way to confirm the
biometric flow itself works, same disclosed limitation as the rest of
this plan. `MainActivity` is now a `FragmentActivity` (needed for
`BiometricPrompt`'s dialog) hosting this real stage machine instead of
the bootstrap-only placeholder. The connected screen shows the same six
summary counts as iOS's `VaultConnectedView`, as plain rows -- real
per-object-type navigation/CRUD (taxpayers, matters, tasks,
correspondence, documents, activity) is still later PRs on both
platforms.

`acquireLease`/`uploadSnapshot` still have no UI action wired to them
(iOS's equivalent "Sync Now" button has nowhere to live here yet) --
the client capability is real and tested, the app doesn't use it yet.
`:sync` stays an unused placeholder; its job already moved into
`:vault` instead, matching how `AdvocatraSync` never became a separate
module on iOS either.
