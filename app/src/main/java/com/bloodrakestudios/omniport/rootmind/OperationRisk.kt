package com.bloodrakestudios.omniport.rootmind

/** Risk is assigned to typed operations, never inferred solely from a model-generated shell string. */
enum class OperationRisk { LOW, MODERATE, HIGH, CRITICAL }

enum class CapabilityAction {
    READ_DEVICE_PROFILE,
    READ_NETWORK_STATE,
    READ_SIM_STATUS,
    READ_SELECTED_FILES,
    WRITE_SELECTED_FILES,
    INSTALL_USER_APP,
    UNINSTALL_USER_APP,
    PAIR_ADB_DEVICE,
    RUN_ALLOWLISTED_DIAGNOSTIC,
    RUN_ARBITRARY_SHELL,
    CHANGE_SECURITY_POLICY,
    CHANGE_ROOT_POLICY,
    MODIFY_BOOT_CONFIGURATION,
    WIPE_USER_DATA
}

data class OperationRequest(
    val operationId: String,
    val pluginId: String,
    val resourceScope: String,
    val action: CapabilityAction,
    val risk: OperationRisk,
    val requestedAtEpochMs: Long
)

object OperationRiskPolicy {
    fun minimumRisk(action: CapabilityAction): OperationRisk = when (action) {
        CapabilityAction.READ_DEVICE_PROFILE,
        CapabilityAction.READ_NETWORK_STATE,
        CapabilityAction.READ_SIM_STATUS,
        CapabilityAction.READ_SELECTED_FILES,
        CapabilityAction.RUN_ALLOWLISTED_DIAGNOSTIC -> OperationRisk.LOW

        CapabilityAction.WRITE_SELECTED_FILES,
        CapabilityAction.PAIR_ADB_DEVICE -> OperationRisk.MODERATE

        CapabilityAction.INSTALL_USER_APP,
        CapabilityAction.UNINSTALL_USER_APP -> OperationRisk.HIGH

        CapabilityAction.RUN_ARBITRARY_SHELL,
        CapabilityAction.CHANGE_SECURITY_POLICY,
        CapabilityAction.CHANGE_ROOT_POLICY,
        CapabilityAction.MODIFY_BOOT_CONFIGURATION,
        CapabilityAction.WIPE_USER_DATA -> OperationRisk.CRITICAL
    }

    fun requiresFreshConfirmation(risk: OperationRisk): Boolean =
        risk == OperationRisk.HIGH || risk == OperationRisk.CRITICAL

    fun isAutonomyEligible(action: CapabilityAction, risk: OperationRisk): Boolean =
        risk == OperationRisk.LOW &&
            action !in setOf(
                CapabilityAction.RUN_ARBITRARY_SHELL,
                CapabilityAction.CHANGE_SECURITY_POLICY,
                CapabilityAction.CHANGE_ROOT_POLICY,
                CapabilityAction.MODIFY_BOOT_CONFIGURATION,
                CapabilityAction.WIPE_USER_DATA
            )
}
