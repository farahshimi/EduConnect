const { chromium } = require("@playwright/test");
const login = require("./login.cjs");
const assert = require("node:assert/strict");
const { execFileSync } = require("node:child_process");
const dc = (...args) =>
  execFileSync("docker", ["compose", "-p", "eduaudit", ...args], {
    encoding: "utf8",
  }).trim();
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
async function wait(label, check) {
  for (let n = 0; n < 65; n++) {
    if (await check()) return console.log("PASS", label);
    await sleep(2000);
  }
  throw Error(label);
}
const base = "http://localhost:8090/exam-service/api/";
assert.equal(process.env.EDU_RECOVERY_TEST, "eduaudit");
assert(dc("ps", "--services", "--status", "running").includes("exam-service"));
chromium.launch().then(async (browser) => {
  try {
    const p = await browser.newPage();
    const token = await login(p, "student");
    const call = () =>
      fetch(base + "examens", {
        headers: { Authorization: "Bearer " + token },
      });
    const registered = async (port) => {
      const r = await fetch("http://localhost:8761/eureka/apps", {
        headers: { Accept: "application/json" },
      });
      const instances =
        (await r.json()).applications.application.find(
          (a) => a.name === "STUDENT-SERVICE",
        )?.instance || [];
      return port
        ? instances.length === 1 &&
            instances[0].port.$ === port &&
            instances[0].status === "UP"
        : !instances.length;
    };
    async function ready(port) {
      await wait("Eureka " + port, () => registered(port));
      await wait(
        "Exam étudiant 200 via Student " + port,
        async () => (await call()).status === 200,
      );
    }
    const exam = dc("ps", "-q", "exam-service");
    await ready(8082);
    dc("pause", "student-service");
    try {
      const start = Date.now();
      const stalled = await fetch(base + "examens", {
        headers: { Authorization: "Bearer " + token },
        signal: AbortSignal.timeout(15000),
      });
      const elapsed = Date.now() - start;
      assert.equal(stalled.status, 503);
      assert.equal((await stalled.json()).code, "SERVICE_ETUDIANT_INDISPONIBLE");
      assert(elapsed >= 4500 && elapsed < 15000, "Délai inattendu " + elapsed);
      console.log("PASS délai de lecture", elapsed, "ms");
    } finally {
      dc("unpause", "student-service");
    }
    await ready(8082);
    try {
      dc("stop", "student-service");
      const r = await call();
      assert.equal(r.status, 503);
      assert.equal((await r.json()).code, "SERVICE_ETUDIANT_INDISPONIBLE");
      console.log("PASS 503 Student");
      await wait("retrait Eureka", () => registered(null));
      dc(
        "-f",
        "docker-compose.yml",
        "-f",
        "docker-compose.dev.yml",
        "-f",
        "tests/student-port.yml",
        "up",
        "-d",
        "--no-deps",
        "student-service",
      );
      await ready(18082);
    } finally {
      dc("up", "-d", "--no-deps", "student-service");
      await ready(8082);
    }
    assert.equal(dc("ps", "-q", "exam-service"), exam);
  } finally {
    await browser.close();
  }
});
