# ROOT//MIND A17 — build status

## Current milestone: AI Control Center shell added

Target device: Samsung Galaxy A17 5G (user-reported One UI 9.0 / Android 17; exact model SKU still unverified).

The ROOT//MIND work is being developed on a separate branch so the existing OmniPort main branch is not overwritten.

### Implemented in this milestone
- Added a dedicated AI Control Center screen reachable from the OmniPort landing screen.
- Added locally persisted routing-mode, cloud endpoint, and model-name preferences.
- Added visible readiness/status panels for local inference, cloud credentials, plugins, autonomy, cloud consent, and emergency stop.
- Clearly labels provider, plugin, and emergency-stop integrations that are not yet wired, rather than presenting placeholders as working features.
- Typed capability actions and operation risk levels.
- Minimum-risk classification for each operation.
- Deny-by-default permission broker.
- Exact plugin/action/resource scope matching.
- User-approved grants with expiration and revocation.
- Fresh confirmation gate for high- and critical-risk actions.
- Autonomous execution eligibility limited to low-risk typed operations.
- Skill XP engine with bounded rewards and task deduplication.
- Explicit separation between skill progression and permission authority.
- Privacy-conscious audit event model.
- Architecture and implementation roadmap.

### Current limitations
- Permission grants are currently in-memory only; they do not survive process death.
- AuditRecord is a data model, not yet a persistent append-only audit store.
- SkillEngine is a local policy core, not yet connected to a dashboard or durable storage.
- No Android runtime permission adapters, SAF file picker, PackageInstaller flow, wireless ADB pairing UI, AI provider, plugin installer, or emergency-stop UI has been completed yet.
- No APK build result is claimed for this milestone.

### Next engineering steps
1. Add a ROOT//MIND dashboard and make it the app's landing experience.
2. Add device inventory using supported Android APIs and avoid collecting restricted identifiers.
3. Persist skill progress and grants using encrypted app-private storage; provide grant review and revoke-all UI.
4. Add audit storage and emergency stop.
5. Add SAF and PackageInstaller adapters.
6. Add local/cloud AI provider interface with explicit cloud-data controls.
7. Add ADB pairing/OTG modules with device identity confirmation and safe command allowlists.
8. Build, inspect, and test APK on the actual Galaxy A17 before calling it install-ready.
