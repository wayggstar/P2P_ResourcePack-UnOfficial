# 변경 이력

## 0.6.0

- Publish one JAR for Fabric and NeoForge.
- Select the active loader's adapter at startup and keep both loaders' metadata in the same artifact.

## 0.5.2

- Support Instant P2P 1.8.x on Fabric and official Instant P2P 1.8.x on NeoForge for Minecraft 26.3.
- Add pack settings to the Instant P2P 1.8 room creation wizard and keep them available when editing an open room.
- Use the new host and guest-admission hooks while preserving optional-only pack delivery in public rooms.
- Restore the NeoForge build with shared integration code and native loader entrypoints.

## 0.5.1

- Use one Fabric JAR on Minecraft 26.1, 26.1.1, 26.1.2, 26.2, and 26.3.
- Accept Instant P2P 1.7.x. Check the room hooks for the active Minecraft version before enabling sharing.
- Show thumbnails from `pack.png` in the active pack list and after selecting a local ZIP.

## 0.5.0

- Support compatible Instant P2P versions on Minecraft 26.3 without pinning the Instant P2P version number.
- Verify the room screen, room visibility, admission, and host hooks before installing the Instant P2P integration. Sharing stays disabled when the hooks are unavailable.
- Build the Fabric add-on without compiling against an Instant P2P JAR.

## 0.4.2

- Compute SHA-1 while copying selected ZIPs or compressing folder packs, then upload the validated snapshot directly.
- Reuse upload connections and reduce redundant file scans and integrated-server tick work.
- Separate the Fabric entry point and Instant P2P integration from the shared pack code for future loader support.

## 0.4.1

- Removed the Architectury API dependency and returned to a standalone Fabric build.
- Paused NeoForge releases pending compatibility testing with the official Instant P2P NeoForge release.
- Retained Minecraft 26.3 and Instant P2P 1.7.4 support, the existing pack settings, and upload receipts.

## 0.4.0

- Added separate Fabric and NeoForge builds for Minecraft 26.3 using Architectury API.
- Supported Instant P2P 1.7.4 on Fabric and the Instant P2P NeoForge 0.2.2 port.
- Shared the resource-pack settings, upload, consent, and delivery code between both loaders.
- Added NeoForge loader and resource-pack policy information to the room status response.

## 0.3.2

- Updated compatibility to Instant P2P 1.7.4 on Fabric for Minecraft 26.3.
- Verified the Gradle build, nine automated tests, and the resource-pack settings smoke test with Instant P2P 1.7.4.

## 0.3.1

- Added resource-pack policy, Fabric loader, and additional-mod detection to the room's status response for P2P Addon. Public-room packs are reported as optional.

## 0.3.0

### Compatibility

- Added support for Instant P2P 1.7.3.
- Updated Fabric Loader to 0.20.1.
- Updated Fabric API to 0.166.2+26.3.
- Retained Minecraft 26.3 and Java 25 support.

### Resource pack sharing

- Added four sharing modes: off, direct ZIP URL, ZIP file upload, and the host's active resource packs.
- Added a refreshable list of active local packs from Minecraft's pack repository, with per-pack checkboxes, sizes, and priority.
- Uploads keep the bytes of original ZIP files and compress folder packs into temporary ZIPs. The addon verifies the hosted download against the original SHA-1 and reuses verified download URLs for identical files.
- Active sharing prepares up to three packs concurrently and shows the number ready. The host publishes changes with Apply. A failed update preserves the previous verified list.
- When a guest accepts, the host's integrated server sends each pack's download URL and SHA-1 through vanilla resource-pack packets in the host's application order. The guest's client downloads each ZIP from its web host. Guests can join with Instant P2P alone.
- Existing enabled settings are loaded in direct URL mode.

### Guest resource pack choice

- Added a Minecraft confirmation dialog on join and when the host changes the shared pack list. It shows pack names with the highest priority first. The choices apply to the entire list, and previous choices expire when the list changes.
- Guest dialog and status messages use the guest's Minecraft language. Korean and English are supported, with English as the fallback.
- Public rooms use optional packs. Guests can choose Apply or Skip and can stay connected without responding. Private rooms can require packs and present Apply or Leave.
- Dialog buttons submit choices through Minecraft's dialog protocol without running chat commands.

### Instant P2P integration

- Migrated QUIC bridge integration to the g8 package.
- Updated CustomRoomScreen mixin targets.
- Updated GUI smoke tests for Instant P2P 1.7.3.
- Updated version metadata and documentation.

### Validation

- The Gradle build and nine automated tests passed. Coverage includes settings migration, file names, folder ZIP changes, overlapping uploads, SHA-1 cache reuse over local HTTP, pack order, and one-time choices.
- The Minecraft 26.3 smoke test passed for room settings, all four sharing modes, public and private required settings, localized dialogs and pack names, upload gating, and vanilla pack stack order.
- Live uploads to mcpacks.dev and two-account P2P delivery and consent remain unverified.
