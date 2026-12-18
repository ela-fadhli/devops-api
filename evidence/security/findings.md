# Security findings

Every finding is either fixed or accepted with a reason.

## SAST — CodeQL 2.27.7 (`.github/workflows/codeql.yml`)

| Analysis | How | Queries |
|---|---|---|
| `java-kotlin` | real Maven build (`javac --release 25`), `security-extended` suite | 124 |
| `actions` | the workflow files themselves | 23 |

Coverage (Tools → CodeQL): **8/8 Java files** (4 main + 4 test) and **2/2 workflow files** scanned — `codeql-tool-status-files-scanned.png`.

### First full scan of `main` (after PR #28) — 6 alerts, all Medium

Screenshot: `codeql-main-6-alerts-before-fix.png`.

| # | Rule | Where | What it means | Decision |
|---|---|---|---|---|
| 1–5 | `actions/unpinned-tag` | `ci.yml` — `docker/setup-buildx-action`, `login-action`, `metadata-action`, `build-push-action` ×2 | A tag like `v7` can be moved by whoever controls the action's repo, so a compromised third-party action could run in our pipeline with the Docker Hub token | **Fixed**: pinned to the full commit SHA of the current release, version kept as a comment (`@c3c9e26… # v7.4.0`). GitHub's own `actions/*` are not flagged (trusted publisher) |
| 6 | `java/log-injection` | `RequestLoggingFilter.java` — logs `req.getRequestURI()` | The path comes from the client; a CR/LF in it could forge a fake log line in a plain-text log | **Fixed**: every line break stripped with `replaceAll("\\R", "")` before logging (1 line) + test `lineBreaksInThePathCannotForgeLogLines`. Already low risk: our logs are JSON (the encoder escapes line breaks) and Tomcat rejects raw CR/LF in the request line — fixed anyway as defence in depth, in case the log format changes |

| Found | Fixed | Accepted |
|---|---|---|
| 6 | 6 | 0 |

### Lesson: the PR scan showed 0 alerts
On pull requests `codeql-action@v4` runs *diff-informed* analysis: it only reports alerts on lines the PR changes. PR #28 changed only `codeql.yml`, so the PR check was green with 0 results while the full scan of `main` found 6 existing problems. The weekly scheduled run and every push to `main` do a full scan, so older code is still covered.

### Lesson: use the sanitizer the scanner understands
The first fix, `replaceAll("[\r\n]", "")`, was not recognised by CodeQL: alert #7 reopened on PR #29, and its data flow went straight through `replaceAll`. `\R` (Java regex for *any* line break: `\r\n`, `\n`, `\r`, U+2028, U+0085…) is a pattern CodeQL treats as a sanitizer, and it is also the more complete fix. The test checks CR, LF and U+2028.

## Dependency and image scan — Trivy 0.77.0 (`ci.yml`)

Two scans on every PR and push to `main`, results in Security → Code scanning (categories `trivy-dependencies`, `trivy-image`):

| Scan | What it reads | Packages | Before | After |
|---|---|---|---|---|
| Repository (`fs`) | `pom.xml`, resolved through the Maven cache | 89 (incl. test scope) | 0 | 0 |
| Image | Alpine packages + the 47 libraries inside the Spring Boot jar | 44 OS + 47 Java | **59** (16 HIGH, 25 MEDIUM, 18 LOW) | **0** |

**Policy:** the build fails on a CRITICAL vulnerability that has a fix (`severity: CRITICAL`, `ignore-unfixed: true`); the image scan runs **before** the push, so a failing image never reaches Docker Hub. HIGH and lower are not blocking but are visible in the Security tab and triaged here. Why not fail on unfixed issues: nothing can be done about them except wait, and a red pipeline nobody can turn green gets ignored.

**The 59 image findings** (`trivy-image-before-fix.txt`) were all in Alpine packages of the base image — busybox (wget/ash), openssl (QUIC denial of service), libfontenc — and all had fixed versions in Alpine. The base tag `25.0.5_8-jre-alpine` had not been republished since 2026-11-05, so pulling it again did not help.
**Fixed:** `apk upgrade --no-cache` in the runtime stage applies Alpine's security fixes at build time: 59 → 0, image 259 → 268 MB. Trade-off: two builds a week apart can contain different package versions; acceptable because the image is scanned on every build and pinned by `sha-<commit>` tag.

| Found | Fixed | Accepted |
|---|---|---|
| 59 | 59 | 0 |

Lesson: Trivy's repository scan fetches every POM from Maven Central when `~/.m2` is empty and was rate-limited (HTTP 429, blocked 30 min) on the first local try; CI resolves dependencies with Maven (cached) before scanning.

## DAST — OWASP ZAP
_Issue #14._
