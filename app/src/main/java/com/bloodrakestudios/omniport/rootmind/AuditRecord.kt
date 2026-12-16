package com.bloodrakestudios.omniport.rootmind

enum class AuditOutcome { ALLOWED, DENIED, CONFIRMATION_REQUIRED, SUCCEEDED, FAILED, CANCELLED }

/** Store identifiers and summaries only; never put credentials, tokens, IMEI, ICCID, or file contents here. */
data class AuditRecord(
    val operationId: String,
    val timestampEpochMs: Long,
    val pluginId: String,
    val action: CapabilityAction,
    val risk: OperationRisk,
    val outcome: AuditOutcome,
    val safeSummary: String
)
