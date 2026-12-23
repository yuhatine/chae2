# AGENTS.md - Chae

Chae is a single Spring Boot application at the repository root: REST API controllers plus the Vaadin Flow UI, sharing application and domain services. There is no separate frontend or API service.

## Structure

- `src/main/java/cv/yuhatine/chae/api`: REST controllers, query parsing, envelopes, filters, exception mapping.
- `src/main/java/cv/yuhatine/chae/application`: use cases (catalog cache, image proxy).
- `src/main/java/cv/yuhatine/chae/domain`: public domain models.
- `src/main/java/cv/yuhatine/chae/infrastructure`: upstream Shinigami client, image registry/fetcher, proxy pool, cache, security, storage models.
- `src/main/java/cv/yuhatine/chae/ui`: Vaadin views, layout, localization, browser storage bridge.
- `src/main/frontend`: typed bridge JS used only for storage, auto-scroll, pinch zoom, visibility and image retry.
- `src/main/resources/messages`: localized UI messages (en-US, id-ID, ja-JP, es-ES).
- `docs`: OpenAPI, migration inventories and verification records.

## Rules

- Use professional English in code, identifiers, comments, logs, errors, API fields and documentation. No emoji.
- Keep the public API contract under `/v1` and the image proxy under `/cdn-img/proxy/{hash}` stable.
- Never expose upstream CDN hosts or raw upstream payloads in responses, logs or errors.
- Vaadin views call shared services directly; never call this application's REST endpoints over loopback.
- Keep browser storage canonical for preferences, library and progress (localStorage `chae-preferences`, IndexedDB `chae-library` and `chae-progress`), with versioned normalization.
- Preserve both visual styles: Monochrome (default) and Neobrutalism, and all four locales.
- Never commit `proxies.txt`, `.env`, generated frontend files, `target/` or real credentials.
- Run `mvn -B verify` and `mvn -B -Pproduction -DskipTests package` before claiming a build is complete.
