# Repository Map and Provenance

Date: 2026-12-23 (UTC)

## Source repositories

| Legacy repository | Local clone | Remote | Branch at migration | HEAD commit | Working tree |
| --- | --- | --- | --- | --- | --- |
| `yuhatine/Chae` | `/root/chae` | `https://github.com/yuhatine/Chae.git` | `main` | `3548aac` Add MIT license and repository links | clean |
| `yuhatine/comic-api` | `/root/comic-api` | `https://github.com/yuhatine/comic-api.git` | `main` | `9803c19` Add MIT license and web client links | clean (untracked `proxies.txt`, ignored) |

Both repositories are public on GitHub. No tags or releases exist in either repository (`git tag` empty, `gh release list` empty).

## History of the legacy repositories

`yuhatine/Chae`:
- `bef8f6c` Bootstrap Chae Next.js client with i18n, typed API client, design system, discovery, library, reader, and settings
- `c4dd166` Complete Stage 1 surfaces with verified browser tests
- `dc8fab2` Redesign Chae with Monochrome Brutalism and Classic style switch
- `b775236` Switch visual styles to Monochrome default with Neobrutalism option
- `3548aac` Add MIT license and repository links

`yuhatine/comic-api`:
- `0f41690` Bootstrap Go/Echo comic API foundation with upstream client, proxy pool, caching, rate limiting, and image proxy scaffolding
- `232672e` Complete resilience controls, documentation, OpenAPI specification, benchmarks, and live-upstream verification
- `9803c19` Add MIT license and web client links

## Backups created before any merge

Local Git bundles of every ref and object, created before changes and verified readable with `git bundle verify`:

- `/tmp/opencode/backups/Chae-20261223T045617Z.bundle` (complete history)
- `/tmp/opencode/backups/comic-api-20261223T045617Z.bundle` (complete history)

The bundles are outside both repositories. The original clones (`/root/comic-api`, `/root/chae` history) remain untouched until the final retirement step.

## Merge strategy

1. `migration-reference/api-go/` contains the complete `yuhatine/comic-api` tree from `9803c19`, excluding `.git`, the compiled `bin/` artifact, and the untracked `proxies.txt` credential file. The full commit history is preserved in the bundle and still exists in `yuhatine/comic-api` until retirement.
2. `migration-reference/frontend-next/` contains the complete Next.js source, tests, scripts, and configuration from `yuhatine/Chae` `3548aac`, excluding `.git`, `node_modules`, build output, screenshots, and documentation already at the root.
3. The root Chae tree keeps its `README.md`, `DESIGN.md`, `LICENSE`, and `.gitignore`; the root Next.js application is replaced by the Spring Boot + Vaadin application once Stage 2 parity is verified. `migration-reference/` is removed in Stage 3 after parity checks.

## Final layout

```
/                      Spring Boot application (pom.xml, src/main/java, src/main/resources, src/main/frontend)
docs/                  OpenAPI, verification, migration record and retirement evidence
README.md            Unified application documentation
PLAN.md              Migration plan
```

## Secrets and internal data

- `proxies.txt` is never copied into Git; it is gitignored and only `.example` templates are committed.
- No `.env`, tokens, private keys, or personal data are committed.
- Local screenshots and build outputs are gitignored.
