// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.networking

import guru.parso.advocatra.vault.crypto.EncryptedEnvelope
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class CloudAuthException(message: String) : Exception(message)

/**
 * A 409 from /vault/lease or /vault/snapshot: another device holds the
 * lease, or this upload was based on a stale revision. Never silently
 * retried or merged -- per TECHNICAL-DESIGN.md §7, the app must tell the
 * user to pull the newer revision first.
 */
class VaultSyncConflictException(message: String) : Exception(message)

data class SnapshotDownload(val revision: Int, val snapshot: EncryptedEnvelope?)

data class SessionInfo(val userId: String, val email: String, val tenantId: String)

/** Mirrors packages/sync/src/lease.ts's EditingLease. */
@Serializable
data class EditingLease(
    val vaultId: String,
    val deviceId: String,
    val acquiredAt: String,
    val expiresAt: String,
)

/** Just the one call VaultAccess-driven unlock needs -- lets tests pass a fake instead of a real client. */
interface ManifestSource {
    fun fetchManifest(): String?
}

/** Just the one call decrypting a snapshot needs -- lets tests pass a fake instead of a real client. */
interface SnapshotSource {
    fun fetchSnapshot(): SnapshotDownload
}

/**
 * Talks to the tenant's Vault Durable Object exactly the way a browser
 * tab would -- mirrors `advocatra-mcp`'s `cloud-client.ts` and iOS's
 * `AdvocatraCloudClient.swift`. The session cookie is handled
 * automatically by `java.net.http.HttpClient`'s own `CookieManager`.
 */
class AdvocatraCloudClient(private val tenantHost: String) : ManifestSource, SnapshotSource {
    private val json = Json { ignoreUnknownKeys = true }
    private val client: HttpClient =
        HttpClient.newBuilder()
            .cookieHandler(CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .build()

    private fun url(path: String): URI = URI.create("https://$tenantHost$path")

    @Serializable
    private data class LoginBody(val email: String, val password: String, val totpCode: String? = null)

    fun login(email: String, password: String, totpCode: String?) {
        val body = LoginBody(email, password, if (totpCode.isNullOrEmpty()) null else totpCode)
        val request =
            HttpRequest.newBuilder(url("/login"))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.encodeToString(body)))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException(errorMessage(response.body(), "login failed"))
        }
    }

    @Serializable
    private data class SessionBody(val userId: String, val email: String, val tenantId: String)

    fun fetchSession(): SessionInfo {
        val request = HttpRequest.newBuilder(url("/session")).GET().build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException("GET /session failed: ${response.statusCode()}")
        }
        val decoded = json.decodeFromString<SessionBody>(response.body())
        return SessionInfo(decoded.userId, decoded.email, decoded.tenantId)
    }

    override fun fetchManifest(): String? {
        val request = HttpRequest.newBuilder(url("/vault/manifest")).GET().build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() == 404) return null
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException("GET /vault/manifest failed: ${response.statusCode()}")
        }
        return response.body()
    }

    fun putManifest(manifestJson: String) {
        val request =
            HttpRequest.newBuilder(url("/vault/manifest"))
                .header("content-type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(manifestJson))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException("PUT /vault/manifest failed: ${response.statusCode()}")
        }
    }

    @Serializable
    private data class SnapshotBody(val revision: Int, val snapshot: EncryptedEnvelope? = null)

    override fun fetchSnapshot(): SnapshotDownload {
        val request = HttpRequest.newBuilder(url("/vault/snapshot")).GET().build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException("GET /vault/snapshot failed: ${response.statusCode()}")
        }
        val decoded = json.decodeFromString<SnapshotBody>(response.body())
        return SnapshotDownload(decoded.revision, decoded.snapshot)
    }

    @Serializable
    private data class LeaseRequestBody(val deviceId: String)

    @Serializable
    private data class LeaseResponseBody(val lease: EditingLease)

    fun acquireLease(deviceId: String): EditingLease {
        val request =
            HttpRequest.newBuilder(url("/vault/lease"))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.encodeToString(LeaseRequestBody(deviceId))))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() == 409) {
            throw VaultSyncConflictException(errorMessage(response.body(), "lease conflict"))
        }
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException("POST /vault/lease failed: ${response.statusCode()}")
        }
        return json.decodeFromString<LeaseResponseBody>(response.body()).lease
    }

    @Serializable
    private data class UploadBody(val deviceId: String, val baseRevision: Int, val snapshot: EncryptedEnvelope)

    @Serializable
    private data class UploadResponseBody(val revision: Int)

    /**
     * Returns the new revision on success. Throws VaultSyncConflictException
     * on a 409 (lease held elsewhere, or baseRevision is stale) -- never
     * retries or merges.
     */
    fun uploadSnapshot(deviceId: String, baseRevision: Int, snapshot: EncryptedEnvelope): Int {
        val body = UploadBody(deviceId, baseRevision, snapshot)
        val request =
            HttpRequest.newBuilder(url("/vault/snapshot"))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.encodeToString(body)))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() == 409) {
            throw VaultSyncConflictException(errorMessage(response.body(), "upload conflict"))
        }
        if (response.statusCode() !in 200..299) {
            throw CloudAuthException(errorMessage(response.body(), "POST /vault/snapshot failed"))
        }
        return json.decodeFromString<UploadResponseBody>(response.body()).revision
    }

    @Serializable
    private data class ErrorBody(val error: String? = null)

    private fun errorMessage(body: String, fallback: String): String =
        try {
            json.decodeFromString<ErrorBody>(body).error ?: fallback
        } catch (e: Exception) {
            fallback
        }
}
