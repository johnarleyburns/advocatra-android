// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

/** Mirrors `CaseValidationError` in the Swift core and the thrown errors in the TS schema. */
class CaseValidationException(field: String, reason: String) : IllegalArgumentException("$field: $reason")
