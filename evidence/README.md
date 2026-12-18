# Evidence checklist

Save screenshots as PNG with clear names (e.g. `ci/pipeline-green-main.png`). Exported reports go in the same folder.

## github/
- [ ] Issues list / Project board with all tasks
- [ ] A merged PR with CI checks passing
- [ ] Peer review **you gave** on a classmate's PR
- [ ] Review **you received** and how you addressed it

## ci/
- [ ] Full pipeline run green on main (all jobs visible)
- [ ] A PR blocked by a failing test (shows the gate works) — optional, strong for Q&A
- [ ] Docker Hub page showing pushed tags

## observability/
- [ ] `/actuator/prometheus` output showing `http_server_requests_seconds_*`
- [ ] Grafana dashboard: request rate, latency (p95), error rate
- [ ] Sample structured JSON log lines (request + error, with traceId) → `sample-logs.json`
- [ ] Jaeger trace view of one request

## security/
- [ ] CodeQL / Semgrep results (Security tab or SARIF)
- [ ] ZAP report (HTML artifact from CI) → `zap-report.html`
- [ ] Note of what was found and fixed/accepted

## kubernetes/
- [ ] `kubectl get all -n <ns>` output
- [ ] curl to the service through port-forward/NodePort
- [ ] Rolling update or pod restart self-healing (optional, good demo)
