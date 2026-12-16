# ROOT//MIND Hybrid AI and Plugin Architecture

## Provider model
- Local and cloud providers implement the same AiProvider interface.
- HybridAiRouter supports LOCAL_ONLY, CLOUD_ONLY, LOCAL_FIRST, and ASK_BEFORE_CLOUD.
- Cloud requests require per-request consent, HTTPS, and a key supplied by SecretProvider.
- No API key, endpoint secret, device identifier, SIM identifier, file content, or command output is automatically included in prompts.
- LocalModelRuntime is an adapter seam only. No on-device model runtime or model weights are bundled yet.
- The cloud adapter implements the OpenAI-compatible Chat Completions wire format. Provider-specific adapters can be added without changing the router.

## Plugin model
- Plugins declare a stable ID, version, capabilities, network requirement, and maximum risk.
- Registration requires explicit user enablement.
- Plugins execute through a narrow PluginHost. Do not expose Android Context, Activity, raw shell, unrestricted file handles, or secrets.
- Every requested capability must be checked by the Permission Broker and logged by the host.
- The current registry is in-process and is not a sandbox for untrusted third-party code. Do not load arbitrary downloaded plugin code. Future third-party plugins require signature verification and isolated process boundaries.

## Data minimization
Before sending a request to cloud AI, the UI/host must show the user what content will be sent and obtain consent. Redact tokens, passwords, device serials, IMEI/MEID, ICCID, phone numbers, and personally identifying file paths. Prefer summaries over raw logs.

## Production requirements
1. Implement SecretProvider using Android Keystore-backed encryption; never store keys in source, logs, plaintext preferences, or plugin manifests.
2. INTERNET permission is present; HTTPS is enforced in the provider.
3. Add bounded response size, cancellation, and provider-specific error handling before production.
4. Add per-request cloud consent and a persistent cloud kill switch in the UI.
5. Add local model runtime integration after selecting a model that fits the A17's actual RAM, storage, and thermal limits.
6. Add broker-backed PluginHost and persistent audit records before enabling plugins that can access device resources.
7. Treat model output as untrusted suggestions. It cannot call Android APIs or execute commands directly; every action must become a typed request and pass through the broker.
8. Test local-only fallback, no-consent cloud denial, HTTPS enforcement, plugin opt-in, duplicate IDs, and capability denial.

## Current implementation boundary
Provider interfaces, a local adapter seam, cloud HTTP adapter, routing modes, plugin contracts, and opt-in registry are code foundations. They are not yet wired to the app UI, credential storage, a real local model, a production plugin host, or device-control tools.
