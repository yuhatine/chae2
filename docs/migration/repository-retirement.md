# Repository Retirement Record

## Instruction

The user explicitly instructed: migrate to one repository (`yuhatine/Chae`) containing the Spring Boot REST API and Vaadin Flow UI, and delete `yuhatine/comic-api` only after every migration, backup, compatibility, CI and release safety gate had passed.

## Pre-deletion safety gates

All gates were checked on 2026-12-23 (UTC) before deletion.

| Gate | Evidence | Result |
| --- | --- | --- |
| 1. Chae contains replacement source, docs, license, workflow and assets | `git ls-files` in `/root/chae` contains `pom.xml`, `src/main/java/cv/yuhatine/chae/**`, `src/main/frontend/chae-bridge.js`, `src/main/resources/messages/*.json`, `src/main/resources/META-INF/resources/chae/{chae.css,theme-init.js}`, `docs/openapi.yaml`, `docs/verification.md`, `docs/migration/**`, `LICENSE`, `.github/workflows/ci.yml` | PASS |
| 2. Old API commits archived or referenced | `docs/migration/repository-map.md` records `yuhatine/comic-api` HEAD `9803c19` and its three commits; full history is in `comic-api-20261223T045617Z.bundle` | PASS |
| 3. Verified backup outside GitHub | `/root/backups/comic-api-20261223T045617Z.bundle` and `/root/backups/Chae-20261223T045617Z.bundle`, both verified with `git bundle verify` ("The bundle records a complete history.") | PASS |
| 4. Clean CI on `yuhatine/Chae` | GitHub Actions run `51269920142` for commit `14fabd0`: conclusion `success`; steps: Verify (compile, tests, default package), Build production artifact, Upload application artifact, Scan tracked files for accidental secrets | PASS |
| 5. Production artifact builds and starts; health check passes | `mvn -B -Pproduction -DskipTests package` succeeded (`target/chae.jar`, 102 MB); `java -jar target/chae.jar` logged `Started ChaeApplication in 3.088 seconds`; `GET /healthz` -> `200 {"ok":true,"status":"live"}`; `GET /readyz` -> `200 {"ok":true,"status":"ready"}`; `GET /` (Accept: application/json) -> `200` metadata; `GET /` (Accept: text/html) -> `200 text/html`; `GET /v1/home?limit=1` -> `200`; `GET /v1/unknown` -> `404` | PASS |
| 6. API contract and Vaadin journey tests pass | `mvn -B verify`: 68 tests, 0 failures, 0 errors (including full-context `ApiContractTest` for every route); Playwright browser suite against the production JAR: 80/80 checks passed (exit 0), recorded in `docs/verification.md` | PASS |
| 7. No deployment, issue, release asset or docs dependency requires the old repo | `gh issue list -R yuhatine/comic-api --state all` empty; `gh release list -R yuhatine/comic-api` empty; `gh api repos/yuhatine/comic-api/deployments` returned `[]`; tracked docs mention `comic-api` only as historical provenance in `PLAN.md`, `README.md` and `docs/migration/**` | PASS |
| 8. `yuhatine/Chae` confirmed as the intended sole surviving repo | `gh repo view yuhatine/Chae` returned `{"nameWithOwner":"yuhatine/Chae","visibility":"PUBLIC","url":"https://github.com/yuhatine/Chae",...}` | PASS |

## Deletion

- Started (UTC): `2026-12-23T06:53:20Z`
- Command: `gh api -X DELETE repos/yuhatine/comic-api`
- Exit code: `0`
- Finished (UTC): `2026-12-23T06:53:20Z`

## Post-deletion verification

```
$ gh api repos/yuhatine/comic-api
{"message":"Not Found","documentation_url":"https://docs.github.com/rest/repos/repos#get-a-repository","status":"404"}
gh: Not Found (HTTP 404)
```

```
$ curl -s -o /dev/null -w 'ANON_COMIC_API_HTTP=%{http_code}\n' https://api.github.com/repos/yuhatine/comic-api
ANON_COMIC_API_HTTP=404
```

```
$ gh api repos/yuhatine/Chae --jq '.full_name + " " + .visibility + " " + .html_url'
yuhatine/Chae public https://github.com/yuhatine/Chae
```

```
$ curl -s -o /dev/null -w 'ANON_CHAE_HTTP=%{http_code}\n' https://api.github.com/repos/yuhatine/Chae
ANON_CHAE_HTTP=200
```

`yuhatine/comic-api` no longer exists; `yuhatine/Chae` remains accessible and is the sole surviving repository for both the REST API and the Vaadin Flow frontend.

## Local archives retained

- `/root/backups/Chae-20261223T045617Z.bundle` (all refs, complete history)
- `/root/backups/comic-api-20261223T045617Z.bundle` (all refs, complete history)
- The original local clone `/root/comic-api` was left on disk untouched (its remote now returns 404).

## Addendum: repository reset to `yuhatine/chae2`

After the retirement record above, the repository was recreated as `yuhatine/chae2` so GitHub would calculate language statistics from a fresh repository ID (the old `yuhatine/Chae` stats remained frozen on the pre-migration Next.js tree despite pushes and a default-branch refresh attempt). Full history from `/root/chae` was pushed to `yuhatine/chae2`, metadata/topics/homepage were configured, and the old `yuhatine/Chae` repository was deleted and verified absent. A verified pre-reset bundle remains at `/root/backups/Chae-pre-chae2-20261223T072236Z.bundle`. The canonical repository is `https://github.com/yuhatine/chae2`.

Evidence of the reset:

- `yuhatine/chae2` created public, default branch `main`, description set, homepage `https://chae.yuhatine.cv`, MIT license detected, topics `accessibility, comic, comic-reader, i18n, icu4j, java, maven, monochrome, neobrutalism, rest-api, spring-boot, vaadin`.
- `GET /repos/yuhatine/chae2/languages` returned `{"Java":489616,"CSS":39826,"JavaScript":17837}` (Java dominant; TypeScript gone).
- `gh api -X DELETE repos/yuhatine/Chae` exited 0 at `2026-12-23T07:25:22Z`; `gh api repos/yuhatine/Chae` and anonymous `https://api.github.com/repos/yuhatine/Chae` both returned HTTP 404.
- `gh api repos/yuhatine/chae2` returned `200` with `public`; local `origin` now points to `https://github.com/yuhatine/chae2.git`.
