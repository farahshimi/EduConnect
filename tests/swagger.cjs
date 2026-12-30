const { chromium } = require("@playwright/test");
const assert = require("node:assert/strict");
const login = require("./login.cjs");

const gateway = "http://localhost:8090";
const services = [
  ["Exam Service", "exam-service", "/api/examens"],
  ["Student Service", "student-service", "/api/etudiants"],
  ["Club Service", "club-service", "/api/clubs/stats"],
  ["Internship Service", "internship-service", "/api/offres"],
  ["Smart Analytics", "analytics-service", "/api/analytics/events/resultats"],
];

async function config(name) {
  const response = await fetch("http://localhost:8888/" + name + "/default");
  assert.equal(response.status, 200, name);
  const { propertySources } = await response.json();
  const source = propertySources.find((s) =>
    s.name.endsWith("/" + name + ".properties"),
  );
  assert(source, "Fichier distant absent pour " + name);
  return source.source;
}

const oidc = "http://localhost:8180/realms/educonnect/protocol/openid-connect";

async function authorizeKeycloak(p, user) {
  const oauth = p
    .locator(".auth-container")
    .filter({ hasText: "authorizationCode with PKCE" });
  assert(await oauth.locator("input[type=checkbox]").isChecked());
  const popup = p.waitForEvent("popup");
  const exchange = p.waitForResponse(
    (r) => r.url() === oidc + "/token" && r.request().method() === "POST",
  );
  await oauth.locator("button.authorize").click();
  const kc = await popup;
  // Après réouverture, la session SSO peut renvoyer directement le code.
  if (user) {
    await login.fillCredentials(kc, user);
    const url = new URL(kc.url());
    assert.equal(url.pathname, new URL(oidc + "/auth").pathname);
    assert.equal(url.searchParams.get("client_id"), "educonnect-swagger");
    assert.equal(
      url.searchParams.get("redirect_uri"),
      gateway + "/swagger-ui/oauth2-redirect.html",
    );
    assert.equal(url.searchParams.get("code_challenge_method"), "S256");
    assert(url.searchParams.get("code_challenge"));
    await kc.locator("#kc-login").click();
  }
  const response = await exchange;
  assert.equal(response.status(), 200);
  const body = new URLSearchParams(response.request().postData());
  assert(body.get("code_verifier") && !body.get("client_secret"));
  await oauth.getByText("Authorized", { exact: true }).waitFor();
  return (await response.json()).access_token;
}

chromium.launch().then(async (browser) => {
  try {
    const manual = await browser.newPage();
    const jwt = await login(manual, "enseignant");
    const student = await browser.newPage();
    await student.goto(gateway + "/swagger-ui/index.html");
    await student.locator("button.authorize").first().press("Enter");
    const limited = await authorizeKeycloak(student, "student");
    const denied = await student.request.get(
      gateway + "/analytics-service/api/analytics/dashboard",
      {
        headers: { Authorization: "Bearer " + limited },
      },
    );
    assert.equal(denied.status(), 403);
    console.log(
      "PASS OAuth2 étudiant, accès Analytics refusé",
      denied.status(),
    );
    await student
      .locator(".dialog-ux button")
      .filter({ hasText: "Logout" })
      .click();
    await student.locator(".dialog-ux .close-modal").click();
    await student.locator("button.authorize").first().click();
    const renewed = await authorizeKeycloak(student);
    assert(renewed && renewed !== limited, "Un nouveau JWT est attendu");
    console.log("PASS reconnexion SSO après fermeture du dialogue");
    await student.close();
    const primary = (await config("api-gateway"))[
      "springdoc.swagger-ui.urls-primary-name"
    ];
    assert.equal(primary, "Exam Service");
    for (const [label, name, path] of services) {
      const doc =
        name === "analytics-service" ? "/openapi.json" : "/v3/api-docs";
      const response = await manual.request.get(gateway + "/" + name + doc);
      assert.equal(response.status(), 200, name + " OpenAPI");
      const spec = await response.json();
      assert.equal(
        spec.info.title,
        (await config(name))["educonnect.openapi.title"],
      );
      assert.equal(spec.servers[0].url, "/" + name);
      assert.equal(spec.components.securitySchemes.bearerAuth.scheme, "bearer");
      const flow =
        spec.components.securitySchemes.keycloak.flows.authorizationCode;
      assert.equal(flow.authorizationUrl, oidc + "/auth");
      assert.equal(flow.tokenUrl, oidc + "/token");
      assert.deepEqual(spec.paths[path].get.security ?? spec.security, [
        { keycloak: ["openid"] },
        { bearerAuth: [] },
      ]);
      if (name === "exam-service") {
        assert(
          spec.components.schemas.ExamenRequest &&
            spec.components.schemas.ResultatRequest,
        );
        assert(spec.paths["/api/examens"].post.responses["409"]);
      }
      const url = gateway + "/" + name + path;
      assert.equal((await manual.request.get(url)).status(), 401);
      for (const method of ["keycloak", "bearerAuth"]) {
        const p = method === "keycloak" ? await browser.newPage() : manual;
        p.setDefaultTimeout(15000);
        await p.goto(gateway + "/swagger-ui/index.html");
        const selector = p.locator(".topbar select");
        await selector.waitFor();
        if (label === primary) {
          assert.equal(
            await selector.locator("option:checked").innerText(),
            primary,
          );
        } else {
          await selector.selectOption({ label });
        }
        await p
          .locator(".info .title")
          .filter({ hasText: spec.info.title })
          .waitFor();
        await p.locator("button.authorize").first().click();
        let token = jwt;
        if (method === "keycloak") {
          token = await authorizeKeycloak(p, "enseignant");
        } else {
          const bearer = p
            .locator(".auth-container")
            .filter({ hasText: "bearerAuth" });
          const input = bearer.locator("input");
          assert.equal(await input.inputValue(), "");
          await input.fill(jwt);
          await bearer.locator("button.authorize").click();
        }
        await p.locator(".dialog-ux .close-modal").click();
        const block = p
          .locator(".opblock-get")
          .filter({ has: p.locator('[data-path="' + path + '"]') })
          .first();
        await block.locator(".opblock-summary").click();
        await block.locator(".try-out__btn").click();
        const req = p.waitForResponse(
          (r) =>
            r.url().split("?")[0] === url && r.request().method() === "GET",
        );
        await block.locator(".execute").click();
        const res = await req;
        assert.equal(res.status(), 200, name);
        assert(
          (await res.request().headerValue("authorization")) ===
            "Bearer " + token,
        );
        console.log("PASS", label, method, 401, 200);
        if (p !== manual) await p.close();
      }
    }
  } finally {
    await browser.close();
  }
});
