# Prometheus 指标接入说明

## 1. 已接入的 Actuator 端点

`application.yml` 已配置：

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always
  metrics:
    tags:
      application: help-backend
```

可直接访问：

- 健康检查：`http://localhost:8080/actuator/health`
- 指标列表：`http://localhost:8080/actuator/metrics`
- Prometheus 文本：`http://localhost:8080/actuator/prometheus`

本项目已实际验证 `/actuator/prometheus` 返回 HTTP 200。

## 2. Prometheus 抓取配置

`prometheus/prometheus.yml`：

```yaml
global:
  scrape_interval: 15s
  evaluation_interval: 15s

scrape_configs:
  - job_name: help-backend
    metrics_path: /actuator/prometheus
    static_configs:
      - targets: ["backend:8080"]
        labels:
          application: help-backend
```

### 2.1 使用 Docker Compose

`docker-compose.yml` 已包含 `prometheus` 服务，启动后访问：

```text
http://localhost:9090
```

在 Prometheus 的 **Status → Targets** 中应看到 `help-backend` 为 UP。

### 2.2 后端在宿主机运行

若 Prometheus 在 Docker 中而后端在宿主机，把 target 改为：

```yaml
targets: ["host.docker.internal:8080"]
```

Windows/Mac 的 Docker Desktop 支持该域名；Linux 需自行添加 `host-gateway`。

## 3. 建议观察的指标

| 指标 | 用途 |
| --- | --- |
| `http_server_requests_seconds_count` | 各接口请求量 |
| `http_server_requests_seconds_sum` / `_count` | 平均响应时间 |
| `http_server_requests_seconds_max` | 最大响应时间 |
| `hikaricp_connections_active` | 活跃数据库连接 |
| `hikaricp_connections_pending` | 等待连接的线程数 |
| `jvm_memory_used_bytes` | JVM 各区域内存 |
| `jvm_gc_pause_seconds_sum` | GC 停顿 |
| `system_cpu_usage` | 系统 CPU |
| `process_uptime_seconds` | 进程运行时长 |

### 示例 PromQL

```promql
# 每个接口的平均响应时间（毫秒）
sum by (uri) (rate(http_server_requests_seconds_sum[1m]))
/
sum by (uri) (rate(http_server_requests_seconds_count[1m])) * 1000

# 5xx 比例
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
/
sum(rate(http_server_requests_seconds_count[5m]))

# Hikari 连接等待
hikaricp_connections_pending
```

## 4. 当前状态

- Actuator + Prometheus 依赖与端点已配置，`/actuator/prometheus` 实际返回 200。
- 已在本机实际启动 Prometheus 2.53.0，配置临时 target `127.0.0.1:8080`，Targets 页面显示 `UP`，`up` 指标值为 1；截图见 `docs/screenshots/17-prometheus.png`。
- Docker Compose 中的 Prometheus 服务（target `backend:8080`）未在容器中启动（开发机无 Docker 守护进程）。
- 未接入 Grafana；可按需将 Prometheus 作为数据源添加。
