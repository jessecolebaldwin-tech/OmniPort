# dadb (vendored, 1.2.7)

Vendored copy of the [dadb](https://github.com/mobile-dev-inc/dadb) library
(`dev.mobile:dadb:1.2.7`, Apache License 2.0), built here as the `:dadb`
module instead of the published artifact.

Why vendored: dadb 1.2.7 has no public API to create a `Dadb` over a custom
transport. `Dadb.create` only takes a TCP host/port, and the Source/Sink
`AdbConnection.connect` it would need is private. OmniPort talks ADB over
USB OTG, so it needs that path.

Changes vs. upstream 1.2.7 (tag `v1.2.7`):

- `dadb/AdbConnection.kt`: `connect(source, sink, ...)` changed from
  `private` to `internal`.
- `dadb/Dadb.kt`: added `Dadb.create(source: Source, sink: Sink,
  keyPair: AdbKeyPair? = null, closeable: Closeable? = null)`, which
  connects eagerly over the given Source/Sink and returns a `Dadb`
  delegating `open` / `supportsFeature` / `close` to that connection.
  Also: `readMode` now uses `android.system.Os.stat(...).st_mode`
  instead of `Files.getAttribute(..., "unix:mode")`, which is not in
  Android's `java.nio.file.Files`.

Everything else is upstream 1.2.7 unchanged.
