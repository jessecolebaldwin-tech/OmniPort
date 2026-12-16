package com.bloodrakestudios.omniport.rootmind

/**
 * In-memory policy core. Production integration must persist grants securely and still
 * defer to Android runtime permissions, SAF consent, PackageInstaller, and ADB pairing.
 */
data class CapabilityGrant(
    val grantId: String,
    val pluginId: String,
    val resourceScope: String,
    val allowedActions: Set<CapabilityAction>,
    val maximumRisk: OperationRisk,
    val expiresAtEpochMs: Long,
    val userApproved: Boolean
)

enum class PermissionDecision { ALLOW, REQUIRE_CONFIRMATION, DENY }

data class PermissionEvaluation(
    val decision: PermissionDecision,
    val reason: String
)

class PermissionBroker {
    private val grants = mutableMapOf<String, CapabilityGrant>()

    @Synchronized
    fun addGrant(grant: CapabilityGrant) {
        require(grant.grantId.isNotBlank())
        require(grant.pluginId.isNotBlank())
        require(grant.resourceScope.isNotBlank())
        require(grant.allowedActions.isNotEmpty())
        require(grant.userApproved) { "Only user-approved grants may be installed." }
        grants[grant.grantId] = grant
    }

    @Synchronized
    fun revoke(grantId: String): Boolean = grants.remove(grantId) != null

    @Synchronized
    fun revokeAll() = grants.clear()

    @Synchronized
    fun evaluate(
        request: OperationRequest,
        nowEpochMs: Long,
        hasFreshUserConfirmation: Boolean,
        autonomyEnabled: Boolean
    ): PermissionEvaluation {
        if (request.operationId.isBlank() || request.pluginId.isBlank() ||
            request.resourceScope.isBlank()
        ) return deny("Malformed operation request.")

        val requiredRisk = OperationRiskPolicy.minimumRisk(request.action)
        if (request.risk.ordinal < requiredRisk.ordinal) {
            return deny("Requested risk is lower than the action's minimum risk.")
        }

        if (request.risk == OperationRisk.CRITICAL && !hasFreshUserConfirmation) {
            return confirm("Critical operation requires a dedicated fresh user approval.")
        }
        if (request.risk == OperationRisk.HIGH && !hasFreshUserConfirmation) {
            return confirm("High-impact operation requires fresh user approval.")
        }

        val grant = grants.values.firstOrNull { candidate ->
            candidate.pluginId == request.pluginId &&
                candidate.allowedActions.contains(request.action) &&
                candidate.resourceScope == request.resourceScope &&
                candidate.expiresAtEpochMs > nowEpochMs &&
                candidate.userApproved &&
                candidate.maximumRisk.ordinal >= request.risk.ordinal
        } ?: return deny("No matching, unexpired, user-approved capability grant.")

        if (autonomyEnabled &&
            !OperationRiskPolicy.isAutonomyEligible(request.action, request.risk)
        ) return confirm("This operation is not eligible for autonomous execution.")

        if (grant.expiresAtEpochMs <= nowEpochMs) {
            return deny("Capability grant expired.")
        }

        return PermissionEvaluation(PermissionDecision.ALLOW, "Authorized within exact grant scope.")
    }

    private fun deny(reason: String) = PermissionEvaluation(PermissionDecision.DENY, reason)
    private fun confirm(reason: String) =
        PermissionEvaluation(PermissionDecision.REQUIRE_CONFIRMATION, reason)
}
