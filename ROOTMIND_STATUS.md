# ROOT//MIND A17 — build status

## Current milestone: Hybrid AI provider wiring added

Target device: Samsung Galaxy A17 5G (user-reported One UI 9.0 / Android 17; exact model SKU still unverified).

The ROOT//MIND work is being developed on a separate branch so the existing OmniPort main branch is not overwritten.

### Implemented in this milestone
- Added a dedicated AI Control Center screen reachable from the OmniPort landing screen.
- Added locally persisted routing-mode, cloud endpoint, and model-name preferences.
- Added visible readiness/status panels for local inference, cloud credentials, plugins, autonomy, cloud consent, and emergency stop.
- Added LiteRT-LM Android dependency and a CPU-backed local runtime adapter for `.litertlm` models.\n- Added local model import into app-private storage and automatic reload when the Control Center opens.\n- Connected chat requests through the existing HybridAiRouter.\n- Added an OpenAI-compatible HTTPS cloud provider path.\n- Added AES-GCM API-key encryption with a key held in Android Keystore.\n- Added a per-request cloud-consent confirmation dialog.\n- Added chat history for cloud requests and persistent local conversation context.\n- Added optional LiteRT GPU native-library declarations; CPU remains the selected backend for compatibility.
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
- No plugin execution bridge or emergency-stop UI has been completed yet.\n- LiteRT-LM runtime compiles in CI build #47; actual local inference remains untested on the Galaxy A17.\n- Cloud provider integration has not yet been live-tested with a user's provider endpoint and API key.\n- The local model file must be imported by the user; it is not bundled in the APK.
- GitHub Actions run #47 completed successfully and uploaded the `OmniPort-Debug-APK` artifact (about 28 MB); physical-device installation is still pending.

### Next engineering steps
1. Add a ROOT//MIND dashboard and make it the app's landing experience.
2. Add device inventory using supported Android APIs and avoid collecting restricted identifiers.
3. Persist skill progress and grants using encrypted app-private storage; provide grant review and revoke-all UI.
4. Add audit storage and emergency stop.
5. Add SAF and PackageInstaller adapters.
6. Verify LiteRT-LM dependency compatibility and build the APK; then import a supported local model and test inference on the Galaxy A17.\n7. Live-test cloud chat with a provider endpoint and key entered locally in the app.
7. Add ADB pairing/OTG modules with device identity confirmation and safe command allowlists.
8. Build, inspect, and test APK on the actual Galaxy A17 before calling it install-ready.


Latest CI recheck: GitHub Actions run #47 succeeded on `rootmind-a17-foundation`; Gradle setup, `assembleDebug`, and APK artifact upload all passed.
