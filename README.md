# devops-api

[![CI](https://github.com/ela-fadhli/devops-api/actions/workflows/ci.yml/badge.svg)](https://github.com/ela-fadhli/devops-api/actions/workflows/ci.yml)
[![CodeQL](https://github.com/ela-fadhli/devops-api/actions/workflows/codeql.yml/badge.svg)](https://github.com/ela-fadhli/devops-api/actions/workflows/codeql.yml)
[![Docker Hub](https://img.shields.io/docker/v/elafadhli/devops-api?sort=date&label=docker%20hub)](https://hub.docker.com/r/elafadhli/devops-api/tags)

A small tasks REST API (Spring Boot 4, Java 25, **under 150 lines** of production code) used to demonstrate the full DevOps loop: GitHub workflow, CI/CD, containers, Kubernetes, observability and security scanning.

The API is deliberately tiny. The work is in the pipeline around it.

## Architecture

```mermaid
flowchart LR
    dev[Developer] -->|pull request| gh[GitHub]
    gh --> ci[GitHub Actions]
    ci -->|build, test, CodeQL, Trivy| img[Docker image]
    img -->|push on main| hub[(Docker Hub)]
    hub -->|deploy| kind[kind cluster]
    kind -->|ZAP API scan| ci

    subgraph Runtime
        app[devops-api] -->|/actuator/prometheus| prom[Prometheus] --> graf[Grafana]
        app -->|OTLP traces| jaeger[Jaeger]
        app -->|JSON logs with traceId| logs[stdout]
    end
```

## Pipeline

Every pull request and every push to `main` runs `.github/workflows/ci.yml`:

```mermaid
flowchart LR
    bt[Build & test] --> di[Docker image<br/>smoke test + Trivy] --> dk[Deploy to kind<br/>smoke test + ZAP]
    ds[Dependency scan<br/>Trivy]
```

| Job | What it does | Fails the build when |
|---|---|---|
| Build & test | `./mvnw verify` (22 tests), uploads test reports and the jar | a test fails |
| Dependency scan (Trivy) | scans `pom.xml` dependencies, results to the Security tab | a CRITICAL vulnerability with a fix exists |
| Docker image | builds the image, smoke-tests it (health, non-root, POST), scans it with Trivy; **on `main`** pushes `sha-<commit>` + `latest` to Docker Hub | smoke test fails, or a fixable CRITICAL is found (before the push) |
| Deploy to kind | creates a kind cluster, deploys `k8s/` with the new image (PRs: the PR's image; `main`: the image from Docker Hub), smoke-tests it, runs the **OWASP ZAP** API scan | rollout or smoke test fails, or ZAP reports a FAIL-level alert |

`.github/workflows/codeql.yml` runs **CodeQL** on Java and on the workflow files (PRs, `main`, weekly). Results of CodeQL and Trivy appear under **Security → Code scanning**.

`main` is protected: changes go through a pull request that must pass *Build & test*.

## Tech stack

| Area | Tools |
|---|---|
| App | Java 25, Spring Boot 4.2.1 (Web MVC, Validation, Actuator), Maven wrapper, in-memory store |
| Containers | multi-stage Dockerfile (Temurin 25 JDK → JRE Alpine, non-root UID 10001), Docker Compose |
| CI/CD | GitHub Actions, Docker Hub, kind |
| Kubernetes | plain manifests + kustomize (`k8s/`) |
| Observability | Micrometer + Prometheus, Grafana (provisioned dashboard), Spring Boot structured JSON logs (ECS), OpenTelemetry → Jaeger |
| Security | CodeQL (SAST), Trivy (dependencies + image), OWASP ZAP API scan (DAST), springdoc OpenAPI spec |

## Prerequisites

- Java 25 (only to run without Docker)
- Docker with Compose v2 and Buildx
- For Kubernetes: [kind](https://kind.sigs.k8s.io/) and `kubectl`

## Run locally

```bash
git clone https://github.com/ela-fadhli/devops-api.git
cd devops-api
./mvnw verify            # build + tests
./mvnw spring-boot:run   # http://localhost:8080
```

## Docker

```bash
docker build -t devops-api:local .
docker run --rm -p 8080:8080 devops-api:local
```

Or pull the image published by CI:

```bash
docker run --rm -p 8080:8080 elafadhli/devops-api:latest
```

Tags: `sha-<commit>` for every commit on `main` (used for deployments) and `latest`.

## Docker Compose: API + Prometheus + Grafana + Jaeger

```bash
docker compose up -d --build
docker compose ps        # all services running, app "healthy"
docker compose down      # stop
```

| Service | URL | Notes |
|---|---|---|
| API | http://localhost:8080/api/tasks | |
| Prometheus | http://localhost:9090 | *Status → Targets*: `devops-api` is UP |
| Grafana | http://localhost:3000 | **DevOps API** dashboard is the home page; anonymous read-only, admin `admin`/`admin` (or `$GRAFANA_ADMIN_PASSWORD`) |
| Jaeger | http://localhost:16686 | service `devops-api` |

Ports are bound to `127.0.0.1` only: the stack is for local use.

## Kubernetes (kind)

```bash
kind create cluster --name devops
kubectl apply -k k8s/
kubectl -n devops-api rollout status deploy/devops-api
kubectl -n devops-api port-forward svc/devops-api 8080:80
curl -s localhost:8080/api/tasks
```

2 replicas with startup/liveness/readiness probes, CPU and memory limits, a read-only non-root container and zero-downtime rolling updates. The namespace enforces the Pod Security Standard *restricted*. Details and demos (self-healing, rolling update, rollback) in [`k8s/README.md`](k8s/README.md).

```bash
kind delete cluster --name devops   # clean up
```

## API

| Method | Path | Success | Errors |
|---|---|---|---|
| `GET` | `/api/tasks` | 200, list sorted by id | |
| `GET` | `/api/tasks/{id}` | 200 | 404 |
| `POST` | `/api/tasks` | 201 + `Location` header | 400 if `title` is blank or > 100 chars |
| `PUT` | `/api/tasks/{id}` | 200 | 400, 404 |
| `DELETE` | `/api/tasks/{id}` | 204 | 404 |
| `GET` | `/api/tasks/fail` | | 500 on purpose: a demo error path visible in logs, metrics and traces |

Errors use RFC 9457 problem details. OpenAPI spec: http://localhost:8080/v3/api-docs

```bash
# create
curl -i -H 'Content-Type: application/json' -d '{"title":"Write Dockerfile"}' localhost:8080/api/tasks
# HTTP/1.1 201
# Location: /api/tasks/1
# {"id":1,"title":"Write Dockerfile","done":false}

# list / get one
curl -s localhost:8080/api/tasks
curl -s localhost:8080/api/tasks/1

# update
curl -s -X PUT -H 'Content-Type: application/json' -d '{"title":"Write Dockerfile","done":true}' localhost:8080/api/tasks/1
# {"id":1,"title":"Write Dockerfile","done":true}

# delete
curl -i -X DELETE localhost:8080/api/tasks/1
# HTTP/1.1 204

# errors
curl -s localhost:8080/api/tasks/42
# {"detail":"Task 42 not found","status":404,"title":"Not Found"}
curl -s -H 'Content-Type: application/json' -d '{"title":""}' localhost:8080/api/tasks
# {"detail":"Invalid request content.","status":400,"title":"Bad Request","errors":["title: must not be blank"]}
curl -s localhost:8080/api/tasks/fail
# {"timestamp":"...","status":500,"error":"Internal Server Error","path":"/api/tasks/fail"}
```

## Observability

All three signals come from configuration (`application.yml`), not hand-written instrumentation, and they connect through the trace id.

| Signal | Where | How |
|---|---|---|
| Health | `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` | Actuator; used by Docker `HEALTHCHECK` and Kubernetes probes |
| Metrics | `/actuator/prometheus` → Prometheus → Grafana | Micrometer: request count, latency histograms (p95), errors by exception, JVM memory, CPU |
| Logs | container stdout | one JSON object per line (ECS); one line per request with method, path, status, duration, `traceId`, `spanId` |
| Traces | Jaeger | OpenTelemetry, every request sampled; exported when `MANAGEMENT_OPENTELEMETRY_TRACING_EXPORT_OTLP_ENDPOINT` is set (compose does) |

To follow one request: call `/api/tasks/fail`, copy the `traceId` from its log line (`docker compose logs app`), paste it in Jaeger's search box.

## Security

| Check | Tool | When | Result |
|---|---|---|---|
| SAST | CodeQL (`security-extended`, Java + workflows) | PRs, `main`, weekly | 7 found, 7 fixed |
| Dependencies + image | Trivy | every build | 59 found (base image), 59 fixed |
| DAST | OWASP ZAP API scan against the kind deployment | every build | 5 found, 2 fixed, 3 accepted with a reason |

Hardening: non-root container, read-only root filesystem in Kubernetes, all capabilities dropped, third-party actions pinned by commit SHA, secrets only in GitHub repository secrets. Triage of every finding: [`evidence/security/findings.md`](evidence/security/findings.md).

## Repository layout

```
src/main/java/        the API (4 files, 142 lines)
src/test/java/        tests (MockMvc, metrics, logging)
Dockerfile            multi-stage build, non-root runtime
docker-compose.yml    API + Prometheus + Grafana + Jaeger
observability/        Prometheus config, Grafana provisioning and dashboard
k8s/                  Kubernetes manifests + kustomization
.github/workflows/    ci.yml (build → image → deploy + scans), codeql.yml
.zap/rules.tsv        ZAP rule overrides, each with a reason
evidence/             screenshots and exported results
```

## Known limitations

- Tasks live in memory, per instance: they are lost on restart, and the 2 Kubernetes replicas do not share them. A real service would use a database.
- The kind cluster in CI is temporary: it proves the image and manifests work and gives ZAP a live target; it is not a long-running environment.
