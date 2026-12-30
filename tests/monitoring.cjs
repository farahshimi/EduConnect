// À lancer après une passe campus et au moins deux collectes, hors tests de panne.
const assert = require("node:assert/strict");
if (!process.env.GRAFANA_ADMIN_PASSWORD) process.loadEnvFile();
const password = process.env.GRAFANA_ADMIN_PASSWORD;
assert(password, "GRAFANA_ADMIN_PASSWORD requis");
const headers = {
  Authorization: "Basic " + Buffer.from("admin:" + password).toString("base64"),
};

async function grafana(path) {
  const response = await fetch("http://127.0.0.1:3000/api/" + path, {
    headers,
    redirect: "error",
    signal: AbortSignal.timeout(15000),
  });
  assert.equal(response.status, 200, path);
  return response.json();
}

async function query(expr, history = false) {
  const params = new URLSearchParams({ query: expr });
  if (history) {
    const now = Math.floor(Date.now() / 1000);
    params.set("start", now - 900);
    params.set("end", now);
    params.set("step", 10);
  }
  const result = await grafana(
    "datasources/proxy/uid/campus/api/v1/" +
      (history ? "query_range?" : "query?") +
      params,
  );
  assert.equal(result.status, "success", expr);
  return result.data.result;
}

async function run() {
  const expected = [
    "Exam",
    "Student",
    "Club",
    "Stages",
    "Gateway",
    "Config",
    "Eureka",
    "Analytics",
    "RabbitMQ",
    "Keycloak",
    "Grafana",
    "Prometheus",
    "Blackbox",
    "MySQL",
    "PostgreSQL",
    "Angular",
    "React",
  ];
  const targets = await query("up");
  assert.deepEqual(
    targets.map((t) => t.metric.service).sort(),
    expected.sort(),
  );
  const probes = await query('probe_success{job="sondes"}');
  assert.deepEqual(probes.map((t) => t.metric.service).sort(), [
    "Angular",
    "MySQL",
    "PostgreSQL",
    "React",
  ]);
  for (const t of targets.concat(probes)) {
    assert.equal(t.value[1], "1", t.metric.service);
  }
  console.log("PASS 17 collectes et 4 sondes");
  for (const port of [8081, 8082, 8083, 8084, 8086, 8090, 8761, 8888]) {
    const path = port === 8086 ? "/metrics" : "/actuator/prometheus";
    const r = await fetch("http://127.0.0.1:" + port + path, {
      redirect: "manual",
    });
    assert([401, 403].includes(r.status), port + " " + r.status);
  }
  console.log("PASS 8 accès anonymes refusés");
  for (const id of ["edu-global", "edu-exam"]) {
    const { dashboard } = await grafana("dashboards/uid/" + id);
    assert.equal(dashboard.panels.length, id === "edu-global" ? 11 : 14);
    for (const panel of dashboard.panels) {
      for (const target of panel.targets) {
        const series = await query(target.expr, !target.instant);
        const populated = series.some((s) =>
          (s.values || [s.value]).some((v) => Number.isFinite(Number(v[1]))),
        );
        assert(populated, panel.title + " sans mesure sur la période");
        if (panel.fieldConfig.defaults.mappings?.length) {
          assert.equal(
            series.length,
            id === "edu-exam" ? 4 : [8, 4, 5][panel.id - 1],
          );
          assert(
            series.every((s) => s.value[1] === "1"),
            panel.title,
          );
        }
      }
    }
    console.log("PASS", dashboard.title, dashboard.panels.length, "panneaux");
  }
}
run().catch((err) => {
  console.error(err.message);
  process.exitCode = 1;
});
