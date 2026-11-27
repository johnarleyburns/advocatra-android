// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

/** Mirrors `packages/case/src/taxpayer.ts`. Hand-ported, not shared code. */
enum class TaxpayerType {
    INDIVIDUAL,
    BUSINESS,
}

data class RepresentationAuthorization(
    val onFile: Boolean,
    val form: String? = null,
    val signedDate: String? = null,
)

data class Taxpayer(
    val id: String,
    val type: TaxpayerType,
    val name: String,
    /** SSN or EIN. Part of the encrypted record; never surfaced in an index, log or manifest. */
    val taxpayerIdNumber: String? = null,
    val address: String? = null,
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val representationAuthorization: RepresentationAuthorization? = null,
    val notes: String? = null,
) {
    init {
        if (name.isEmpty()) throw CaseValidationException("name", "must not be empty")
    }
}
