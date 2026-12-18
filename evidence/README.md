# Evidence checklist

Screenshots (PNG/JPG) and exported results, named after what they show. Exported reports go in the same folder.

## github/
- [x] Issues list / Project board with all tasks — `project-board-18-issues-todo.png`, `issues-18-open-labels-top.png`, `issues-18-open-labels-bottom.png`
- [x] A merged PR with CI checks passing — `pr-21-merged-check-passed.png`
- [x] PR linked to its issue and closing it — `pr-19-closes-issue-1.png`, `pr-19-merged-board-to-done.png`, `issue-1-closed-by-pr.png`, `issues-1-to-3-closed.png`
- [ ] Peer review **you gave** on a classmate's PR
- [ ] Review **you received** and how you addressed it

## backend/
- [x] Every endpoint and error case with real responses (201/200/204/404/400/500) — `api-curl-examples.txt`

## ci-cd/
- [x] Full pipeline run green on main (all jobs visible) — `pipeline-main-build-test-then-docker.jpg`, `actions-8-runs-green.png`, `actions-first-runs-pr-and-main.png`, `actions-ci-codeql-dependency-runs.png`, `pipeline-pr-33-build-image-deploy.jpg`, `pipeline-main-deploy-from-dockerhub.jpg`
- [x] Test reports and jar as run artifacts — `run-pr-21-success-artifacts.png`
- [x] Maven cache restored from the previous key after a pom.xml change — `maven-cache-fallback.txt`
- [x] Branch protection on `main` (PR + required **Build & test** check) — `branch-protection-main.png`
- [ ] A PR blocked by a failing test (shows the gate works) — optional, strong for Q&A

## docker/
- [x] Image size, non-root user, healthy container — `image-250mb-non-root-healthy.png`
- [x] Docker Hub page showing pushed tags (`sha-<commit>` + `latest`) — `dockerhub-tags-sha-and-latest.png`, `dockerhub-public-page-tags.jpg` (public view)

## observability/
- [x] `/actuator/prometheus` output showing `http_server_requests_seconds_*` — `prometheus-request-counts-terminal.png`, `prometheus-request-counts.txt`
- [x] Prometheus scraping the app — `prometheus-targets.jpg`, `prometheus-requests-by-status.jpg`
- [x] Grafana dashboard: request rate, latency (p95), error rate — `grafana-dashboard-traffic.jpg`
- [x] JVM heap before/after the container memory limit (17.4 GiB → 371 MiB max) — `grafana-dashboard-jvm-memory-limit.jpg`
- [x] Sample structured JSON log lines (request + error, with traceId) — `sample-logs.json`
- [x] Jaeger trace view of one request — `jaeger-error-trace-local.png`, `jaeger-error-trace-compose.jpg`, `jaeger-trace-list-local.png`, `jaeger-trace-list-compose.jpg`
- [x] Same request in logs and traces (matching traceId) — `trace-log-correlation.txt`

## security/
- [x] CodeQL results — `codeql-pr-28-both-jobs-green.jpg`, `codeql-security-overview-enabled.png`, `codeql-main-6-alerts-before-fix.png`
- [x] CodeQL coverage: 8/8 Java and 2/2 workflow files scanned — `codeql-tool-status-files-scanned.png`
- [x] Code scanning tab after the fixes (0 open, 7 closed) — `codeql-main-alerts-fixed.png`
- [x] Trivy image scan before the fix (59 OS vulnerabilities) — `trivy-image-before-fix.txt`
- [x] Trivy registered as a code scanning tool — `trivy-tool-status.png`
- [x] ZAP report — `zap-report.html` + `zap-report.json` (after fix), `zap-report-before-fix.html`
- [x] Note of what was found and fixed/accepted — `findings.md` (updated per scan)

## kubernetes/
- [x] `kubectl get all`, namespace policy, pod security settings — `kubectl-deploy-and-curl.txt`
- [x] curl to the service through port-forward (201, list, health, heap 371 MiB, JSON log) — `kubectl-deploy-and-curl.txt`
- [x] Self-healing: deleted pod replaced in ~9 s — `self-healing.txt`
- [x] Rolling update + rollback under load: 1000/1000 requests OK — `rolling-update.txt`
