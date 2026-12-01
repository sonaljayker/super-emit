# Super-Emit Phase-0 Engineering Review Report

**Reviewed Files:**
- [README.md](file:///c:/Users/sonal/R&D/super-emit/README.md)
- [docs/phase-0-plan.md](file:///c:/Users/sonal/R&D/super-emit/docs/phase-0-plan.md)

**Overall Verdict:** **Strong architectural foundation — Approved with minor/major revisions before Phase-1 scaffolding.**  
The Phase-0 blueprint cleanly separates the control plane from the media data plane, avoids proxying video bytes through the JVM, defines clear Maven module boundaries, and scopes a realistic Phase-1 vertical slice. Addressing the schema, security, outbox, and Java 25 findings below before writing code will prevent rework in Phase 1 and Phase 2.

---

## 1. Architectural Strengths

1. **Control Plane vs. Media Plane Decoupling (`phase-0-plan.md` L7–L46, L481–L522)**
   - Direct-to-S3/MinIO presigned `PUT` uploads keep large binary payloads off the Spring Boot server.
   - Isolating FFmpeg transcoding in containerized workers and live ingest in MediaMTX prevents CPU-bound media work from starving API threads.
2. **Modular Monolith Boundaries (`phase-0-plan.md` L127–L148)**
   - Splitting `control-plane/` into domain-aligned Maven modules (`module-identity`, `module-channel`, `module-catalog`, `module-upload`, `module-orchestration`, `module-live`, `module-chat`, `module-engagement`, `module-search`, `module-studio`, `module-moderation`) enforces compile-time dependency boundaries.
3. **API & Operational Discipline (`phase-0-plan.md` L402–L429, L578–L592)**
   - Standardizing on RFC-7807 `ProblemDetails` with `correlationId` and cursor-based pagination avoids breaking API changes later.
   - Buffering view counts in Redis (`HINCRBY` + `PFADD` HyperLogLog) with periodic PostgreSQL flushes protects the primary database from hot-row lock contention.
   - FFmpeg sandbox hardening (`nobody:nogroup`, read-only rootfs, `-protocol_whitelist file,crypto,data`) and `ffprobe` validation directly address common media-worker SSRF/DoS vectors.

---

## 2. Findings & Recommendations

### Major Findings

#### M1. Stream-Key Hashing Contradicts MediaMTX Webhook Lookup
- **Where:** `phase-0-plan.md` L376, L561–L562, L608–L610
- **Issue:** `live_streams.stream_key_hash` is specified as `VARCHAR(128) NOT NULL UNIQUE (Argon2 or HMAC-SHA256 hash)` (L376) and also described as `salted SHA-256 or Argon2 hash` (L610). However, MediaMTX's `POST /api/v1/internal/live/auth` webhook only sends `{ "streamKey": "...", "clientIp": "..." }` (L561). You cannot query `WHERE stream_key_hash = :hash` using a per-record salted hash (Argon2 or salted SHA-256) without knowing the salt first.
- **Recommendation:** Pick one of two patterns and document it explicitly:
  - **Option A (Lookup by deterministic HMAC):** Store `HMAC-SHA256(pepper, streamKey)` in `stream_key_hash` with a server-side secret pepper so direct `UNIQUE` index lookup works.
  - **Option B (ID-prefixed key + Argon2):** Format keys as `live_sk_<streamId>_<randomSecret>`, look up `live_streams` by `id`, and verify `<randomSecret>` against the Argon2 hash.

#### M2. ERD and Security Sections Reference Tables Missing from Section 3.2 DDL
- **Where:** `phase-0-plan.md` L194–L213, L293–L303, L321–L395, L601, L622
- **Issue:**
  - `COMMENTS` is in the ERD (L293–L303) but has no DDL in Section 3.2 (L321–L395).
  - `SUBSCRIPTIONS`, `VIDEO_LIKES`, `WATCH_HISTORY`, `PLAYLISTS`, `PLAYLIST_ITEMS`, `AUDIT_LOGS` (L622), and `refresh_tokens` (implied by token-family rotation/revocation in L601) are referenced in the ERD/security sections without DDL or index definitions.
  - User-to-channel cardinality is slightly ambiguous: `channels.owner_user_id` is 1:N, while `GET /api/v1/users/me` mentions "channel memberships" (L439) and JWT claims include a single `channelId` (L600).
- **Recommendation:** Add DDL blocks for `comments`, `refresh_tokens`, `subscriptions`, `video_likes`, `watch_history`, `playlists`, `playlist_items`, and `audit_logs` before Phase-1 Flyway migrations, and clarify whether a user has one primary channel or multiple channels (which affects JWT `channelId` claims).

#### M3. Transactional Outbox Pattern Is Named but Not Specified
- **Where:** `phase-0-plan.md` L142, L305–L318, L503–L505
- **Issue:** Section 2 describes `module-orchestration` as using the "Outbox pattern" (L142), but Section 5.1 (L503–L504) describes writing to `media_jobs` and then directly publishing to Kafka (`VideoUploadedEvent`). If the app crashes between the DB commit and the Kafka publish, the video remains stuck in `PROCESSING` forever. `media_jobs` (L305–L318) also lacks an outbox dispatch state (e.g., `published_at`).
- **Recommendation:** Add an explicit outbox relay mechanism (e.g., scheduled poller using `SELECT ... FOR UPDATE SKIP LOCKED` on `media_jobs` where `published_at IS NULL`, or Debezium CDC) and define how `VideoTranscodedEvent` updates both `videos` and `media_jobs` idempotently.

#### M4. Java 25 Compatibility Claims Conflict Between `README.md` and `phase-0-plan.md`
- **Where:** `README.md` L7 vs. `phase-0-plan.md` L133, L692–L694, L705–L707
- **Issue:** `README.md` (L7) states *"Spring Boot compatibility will be validated before Phase-1 implementation"*, whereas `phase-0-plan.md` (L693) marks Spring Boot `3.5.x / 4.x` as *"Validated"*. Additionally, L707 mentions compiling with `--enable-preview` on Java 25. On JDK 25, standard Spring Boot 3.x BOMs ship older Lombok and ByteBuddy versions that fail compilation/Mockito instrumentation unless explicitly overridden (e.g., Lombok `1.18.42+` in `annotationProcessorPaths` and `-Dnet.bytebuddy.experimental=true` or newer ByteBuddy).
- **Recommendation:**
  - Align `README.md` and `phase-0-plan.md` on the exact validated Spring Boot + Maven + Lombok + ByteBuddy versions.
  - Drop `--enable-preview` unless a specific preview feature is required, and consider targeting `--release 21` bytecode on JDK 25 for maximum library compatibility.

---

### Minor Findings

#### m1. FFmpeg Sample Command Fails on Silent Videos & Upscales Lower-Res Inputs
- **Where:** `phase-0-plan.md` L532–L553
- **Issue:** `-map a:0` fails if an uploaded video has no audio track (common for screen recordings), and unconditionally splitting into `1920x1080` upscales 720p/480p uploads, wasting CPU and storage.
- **Recommendation:** Use `ffprobe` output in the worker to dynamically build the rendition ladder (`<=` source height) and map audio conditionally (`-map 0:a:0?` or separate audio-less handling).

#### m2. Missing Job/Processing Status Endpoint in Endpoint Inventory
- **Where:** `phase-0-plan.md` L433–L458, L730–L739
- **Issue:** `POST /api/v1/videos/{id}/uploads/complete` returns `202 Accepted { status: "PROCESSING" }` (L505), and Phase-1 acceptance criteria require the creator to "observe transcode completion" (L742), but Section 4.2 lists no dedicated status polling or SSE endpoint (other than polling `GET /api/v1/videos/{id}`).
- **Recommendation:** Document whether the UI polls `GET /api/v1/videos/{id}` / `GET /api/v1/studio/videos` or add a lightweight `GET /api/v1/videos/{id}/status` (or SSE) endpoint.

#### m3. Planned `docs/api-contracts.md` Does Not Exist Yet
- **Where:** `phase-0-plan.md` L182 vs. `README.md` L11–L14
- **Issue:** Section 2's directory tree lists `docs/api-contracts.md`, which is not part of the Phase-0 commit.
- **Recommendation:** Mark `docs/api-contracts.md` as a Phase-1 deliverable (or generate it from Springdoc OpenAPI once controllers are scaffolded).

---

## 3. Recommended Pre-Phase-1 Checklist

1. **Resolve M1** (`stream_key_hash` strategy) before writing `module-live` or `V1__init.sql`.
2. **Resolve M2 & M3** by completing the missing DDL (`comments`, `refresh_tokens`, `audit_logs`, engagement tables) and adding `published_at` / outbox relay semantics to `media_jobs`.
3. **Resolve M4** by creating a minimal Phase-1 Maven skeleton (`pom.xml` + `control-plane-app`) and verifying `mvn test` on JDK 25 before building out all 11 modules.
4. **Update m1–m3** in `docs/phase-0-plan.md` so the FFmpeg worker spec and Studio status polling contract are unambiguous.
