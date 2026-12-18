# Kubernetes manifests

Plain YAML + kustomize. `kustomization.yaml` sets the namespace and pins the image tag (`sha-<commit>` from Docker Hub, never `latest`).

| File | What |
|---|---|
| `namespace.yaml` | `devops-api`, Pod Security Standard **restricted** enforced |
| `configmap.yaml` | non-secret settings as env vars (`APP_ENV`) |
| `deployment.yaml` | 2 replicas, rolling update with zero downtime, probes, limits, hardened security context |
| `service.yaml` | ClusterIP, port 80 → container 8080 |

## Run on kind
```bash
kind create cluster --name devops
kubectl apply -k k8s/
kubectl -n devops-api rollout status deploy/devops-api
kubectl -n devops-api port-forward svc/devops-api 8080:80
curl -s localhost:8080/api/tasks
```

## Choices
- **Probes**: `startupProbe` (up to 60 s for the JVM), `livenessProbe` → `/actuator/health/liveness` (restart if stuck), `readinessProbe` → `/actuator/health/readiness` (traffic only when ready).
- **Resources**: request 100m CPU / 256Mi, limit 1 CPU / 512Mi. The JVM sizes its heap from the limit (`-XX:MaxRAMPercentage=75` → 371 MiB).
- **Security**: UID 10001, `runAsNonRoot`, read-only root filesystem (`/tmp` is an `emptyDir`), no privilege escalation, all capabilities dropped, `RuntimeDefault` seccomp, no service-account token.
- **Zero downtime**: `maxUnavailable: 0` + `preStop` sleep 5 s, so a pod keeps serving until the Service has stopped routing to it.
- **Metrics**: `prometheus.io/*` annotations on the pods for a Prometheus that discovers pods.

## Demos
```bash
kubectl -n devops-api delete pod <pod>        # self-healing: the ReplicaSet replaces it
kubectl -n devops-api set image deploy/devops-api app=docker.io/elafadhli/devops-api:<tag>
kubectl -n devops-api rollout undo deploy/devops-api
```

## Known limitation
Tasks are stored in memory **per pod**: with 2 replicas, two requests can land on different pods and see different lists. Fine for this demo API; a real service would keep state in a database.
