# ShopCalc — Personalized CI/CD and Monitoring Platform (`csc418-final-151`)

CSC418 Final Lab Exam Take-Home Assignment — **COMSATS University Islamabad (Lahore Campus)**  
**Student:** Syed Irtaza Akram  
**Registration #:** `SP23-BSE-151` (`N = 151`)

## Personal Parameters

| Parameter | Rule | Calculation (`N = 151`) | Value |
|---|---|---|---|
| Application port (on the server) | `8000 + N` | `8000 + 151` | `8151` |
| Personal formula for `/score?x=` | `score(x) = x × K + C`, where `K = (N mod 9) + 2` and `C = N mod 13` | `151 mod 9 = 7 → K = 9`; `151 mod 13 = 8 → C = 8` | `score(x) = x * 9 + 8` (`score(5) = 53`) |
| HighCPU alert threshold | `60 + 5 × (N mod 4)` percent | `151 mod 4 = 3 → 60 + 15` | `75%` |
| Prometheus scrape interval | `N mod 3 = 0→10s; 1→15s; 2→20s` | `151 mod 3 = 1` | `15s` |
| Image and container name | `shopcalc-N` | `N = 151` | `shopcalc-151` |
| GitHub repository | `csc418-final-N` | `N = 151` | `csc418-final-151` |

## Architecture

```mermaid
flowchart LR
    GH["GitHub Repo\ncsc418-final-151\n(main branch)"] --> GHA["GitHub Actions\n1. mvn test\n2. amd64/arm64 build"]
    GH -->|Poll SCM H/2 * * * *| JK["Jenkins Pipeline\nBuild → Test → Package\n→ Docker Build → Approve\n→ Deploy → Smoke Test"]
    JK -->|docker run -p 8151:8080| APP["shopcalc-151\n(Java 17 Container)\nREG_NO=SP23-BSE-151"]
    ANS["Ansible Playbook\n(localhost, idempotent\n+ promtool validate)"] --> PROM["Prometheus :9090\nscrape: 15s\nAlerts: AppDown, HighCPU >75%"]
    ANS --> NE["node_exporter\n127.0.0.1:9100\n(closed externally)"]
    PROM -->|scrape /metrics| APP
    PROM -->|scrape /metrics| NE
```

## Security Group Rules (Least Privilege)

| Direction | Protocol / Port | Source | Reason |
|---|---|---|---|
| Inbound | TCP `8151` | My IP (`/32`) | Allows access to ShopCalc only from the student's IP. |
| Inbound | TCP `8080` | My IP (`/32`) | Restricts Jenkins UI and pipeline controls to the student's IP. |
| Inbound | TCP `9090` | My IP (`/32`) | Restricts Prometheus UI, targets, and alerts to the student's IP. |
| Inbound | TCP `22` (SSH) | EC2 Instance Connect (`us-east-1`) | Allows browser SSH only via AWS EC2 Instance Connect, not `0.0.0.0/0`. |
| Inbound | TCP `9100` | *Not added (closed)* | `node_exporter` binds to `127.0.0.1:9100` and is scraped locally by Prometheus only. |

## Repository Layout

```text
csc418-final-151/
├── pom.xml                                        # Maven project (Java 17, JUnit 5)
├── Dockerfile                                     # Multi-stage Java 17 build/runtime (non-root)
├── Jenkinsfile                                    # Declarative CD pipeline with Poll SCM & approval
├── .github/workflows/ci.yml                       # GitHub Actions CI (test → amd64/arm64 build)
├── src/
│   ├── main/java/pk/edu/comsats/csc418/
│   │   ├── App.java                               # HTTP server + /score + /metrics + /health
│   │   └── Calculator.java                        # Arithmetic + personal score(x) = x * 9 + 8
│   └── test/java/pk/edu/comsats/csc418/
│       └── CalculatorTest.java                    # 5 starter tests + 4 /score tests
└── ansible/
    ├── ansible.cfg
    ├── inventory.ini
    ├── playbook.yml                               # Idempotent monitoring setup + promtool validate
    └── templates/
        ├── prometheus.yml.j2                      # Jinja2 config (scrape interval & targets as vars)
        ├── alerts.yml.j2                          # AppDown (1m) & HighCPU (>75% for 1m)
        ├── node_exporter.service.j2               # systemd unit (binds 127.0.0.1:9100)
        └── prometheus.service.j2                  # systemd unit (port 9090)
```

## Endpoints

| Endpoint | Example | Response |
|---|---|---|
| `/` | `curl http://localhost:8151/` | `ShopCalc - RegNo: SP23-BSE-151` |
| `/health` | `curl http://localhost:8151/health` | `OK` |
| `/score?x=` | `curl "http://localhost:8151/score?x=5"` | `53` (HTTP `200`) |
| `/score?x=` | `curl "http://localhost:8151/score?x=10"` | `98` (HTTP `200`) |
| `/score?x=abc` | `curl -i "http://localhost:8151/score?x=abc"` | HTTP `400` (`Error: missing or non-numeric x`) |
| `/metrics` | `curl http://localhost:8151/metrics` | Prometheus counter `shopcalc_requests_total` |

## Common Commands

```bash
# Run unit tests locally
mvn -B test

# Build and run the Docker container manually
docker build -t shopcalc-151:manual .
docker run -d --name shopcalc-151 --restart unless-stopped \
  -e REG_NO=SP23-BSE-151 -p 8151:8080 shopcalc-151:manual

# Run the Ansible monitoring playbook (first run installs, second run reports changed=0)
cd ansible
ansible-playbook -i inventory.ini playbook.yml
```

## Design Highlights (Quick Viva Notes)

- **Multi-stage Dockerfile with `$BUILDPLATFORM`:** Compiles the architecture-independent JAR natively on the build host and copies only `target/shopcalc.jar` into `eclipse-temurin:17-jre-jammy` (supports both `linux/amd64` and `linux/arm64`), keeping image size small and multi-arch builds fast. Runs as non-root `appuser`.
- **Fail-fast CI (`needs: test`):** In GitHub Actions, `build-image` depends on `test`, so broken code never triggers an image build. `push: false` validates both `linux/amd64` and `linux/arm64` with zero stored secrets.
- **Safe CD (`Jenkinsfile`):** Uses Poll SCM (`H/2 * * * *`), publishes JUnit reports, archives `target/shopcalc.jar`, tags Docker images with `${BUILD_NUMBER}`, pauses for manual approval (10m timeout), deploys, and smoke-tests `/score?x=5` (`53`), `/score?x=10` (`98`), and `/score?x=abc` (`400`).
- **Idempotent Ansible + `promtool` validation:** `stat` guards prevent re-downloading binaries, `validate:` checks both `alerts.yml` and `prometheus.yml` via `promtool` before overwriting live configs, and handlers restart Prometheus only when a config/rule/unit actually changes.
