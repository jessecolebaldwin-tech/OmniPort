# ROOT//MIND: Autonomy & Trust Engine

This branch begins the ROOT//MIND foundation for the Samsung Galaxy A17 5G. OmniPort's existing USB-ADB host is retained as a separate transport prototype; it is not treated as a privileged control path into the phone running ROOT//MIND.

## Decisions
- Permission model: tiered.
- Learning model: sandbox-first, then supervised real-device practice.
- Intelligence: hybrid local/cloud. Cloud calls are optional and must never receive secrets or sensitive device identifiers by default.
- Skill progression and authority are independent. XP never grants Android permissions, root, ADB pairing, or access to new data.
- Default posture: deny when a permission, target, scope, expiry, or risk classification is missing.

## Autonomy modes
1. Observer: read only data exposed by Android APIs and explicitly granted document/tree access.
2. Advisor: prepare plans and explain commands; no execution.
3. Assisted Operator: one operation per explicit user approval.
4. Task Automation: repeat only a saved, narrowly scoped workflow with an unexpired grant.
5. Adaptive Technician: choose among pre-approved, reversible actions; stop when unexpected state is detected.
6. Bounded Autonomy: run allowlisted low-risk workflows within a user-defined time and resource budget.

Modes 4-6 do not authorize privilege escalation, permission changes, arbitrary shell, security weakening, bootloader changes, system partition writes, factory reset, or destructive data operations. Those remain explicit user-controlled actions and may be unsupported on stock Android.

## Permission broker
Every plugin and operation must request a typed capability. Grants are scoped to a resource and action, expire, have a maximum risk, and can be revoked. Android's own permission and consent mechanisms remain authoritative. The app's broker is an additional policy layer, not a bypass.

Risk policy:
- LOW: read-only, non-sensitive, bounded operations. May run automatically only with a matching unexpired grant.
- MODERATE: reversible changes to user-selected resources. Require an existing narrowly scoped grant and visible activity record.
- HIGH: app removal, installs, bulk file changes, or changes with meaningful user impact. Require fresh user confirmation.
- CRITICAL: bootloader, root policy, security protections, system partitions, factory reset, credential/security state, or irreversible deletion. Never autonomous; require a dedicated, explicit user flow, platform-supported APIs, and preflight checks. If unsupported, explain rather than attempt a bypass.

## Learning and XP
XP measures demonstrated competence, not authority. Reward verified task completion, accurate capability discovery, useful diagnostics, safe failure handling, and catching unsafe operations. Do not reward permission acquisition, volume of commands, privilege escalation, or destructive changes. XP is bounded per event and deduplicated by task ID. Skill records are advisory UI/progression data only.

## Plugin model
Plugins declare an identity, version, capabilities, data categories, network requirements, and risk ceiling. Plugins receive only brokered interfaces. No plugin can grant itself access, read another plugin's secrets, disable audit, or change the emergency stop. Prefer Android intents, Storage Access Framework, PackageInstaller, USB Host APIs, and authenticated network APIs.

## Audit and emergency controls
Record operation ID, plugin ID, capability, risk, decision, timestamp, and outcome. Do not log passwords, tokens, full IMEI/ICCID, file contents, or raw command secrets. Audit history is append-only at the application layer; do not claim cryptographic immutability until implemented and tested. Emergency stop cancels app-managed jobs, closes app-managed sessions, and revokes temporary grants. It cannot revoke Android OS permissions by itself.

## Implementation sequence
1. Typed policy and skill engine (this branch).
2. Android dashboard, device inventory, and audit view.
3. Permission broker persistence and revocation UI.
4. Storage Access Framework and PackageInstaller integrations.
5. USB OTG / wireless ADB transport behind explicit pairing and target confirmation.
6. Hybrid AI provider interface with local-first redaction and user-controlled cloud consent.
7. Sandboxed skill rehearsal, workflow allowlists, and supervised rollout.

## Device compatibility
The app must inspect Android version, manufacturer, model, API level, and available features at runtime. The user's reported One UI 9 / Android 17 environment is a target assumption, not a substitute for runtime detection. Do not assume a specific A17 regional SKU or carrier firmware until confirmed on-device.
