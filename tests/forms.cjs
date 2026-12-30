const login = require("./login.cjs");
const { chromium } = require("@playwright/test");
const { execFileSync } = require("node:child_process");
const running = execFileSync(
  "docker",
  ["compose", "-p", "eduaudit", "ps", "--services", "--status", "running"],
  { encoding: "utf8" },
);
if (!running.includes("frontend-angular"))
  throw Error("Projet eduaudit requis");
chromium.launch().then(async (browser) => {
  try {
    const p = await browser.newPage();
    p.setDefaultTimeout(12000);
    const assert = require("node:assert/strict");
    for (const port of [4200, 5173]) {
      const path = "/?source=docker";
      const response = await p.request.get("http://127.0.0.1:" + port + path, {
        maxRedirects: 0,
      });
      assert.equal(response.status(), 302);
      assert.equal(response.headers().location, "http://localhost:" + port + path);
    }
    const id = Date.now().toString().slice(-6);
    const goto = async (path) => {
      await p.goto("http://localhost:4200/" + path);
      await p.locator("main h1").waitFor();
    };
    const fill = async (fields) => {
      for (const [name, value] of Object.entries(fields))
        await p.locator("#" + name).fill(value);
    };
    const save = async (
      path,
      method = "POST",
      button = p.locator("button[type=submit]"),
    ) => {
      const [r] = await Promise.all([
        p.waitForResponse(
          (r) => r.url().includes(path) && r.request().method() === method,
        ),
        button.click(),
      ]);
      console.log(method, path, r.status());
      assert(r.ok());
      return r.json();
    };
    p.on("pageerror", (e) => console.log("ERROR", e.message.slice(0, 150)));
    await login(p, "admin");
    await p.waitForURL("**/dashboard");
    await goto("etudiants/nouveau");
    await p.locator("button[type=submit]").click();
    await p.locator(".field-error").first().waitFor();
    await fill({
      prenom: "Lina",
      nom: "Martin",
      matricule: "WEB" + id,
      email: id + "@example.org",
    });
    const s = await save("/api/etudiants");
    await p.waitForURL("**/etudiants/" + s.idEtudiant);
    await fill({
      niveau: "Licence",
      specialite: "Sciences",
      classe: "GL3-A",
      annee: "2026-2027",
    });
    await save("/dossier");
    await goto("etudiants");
    await p.locator("#student-search").fill("WEB" + id);
    await p.getByText("WEB" + id).waitFor();
    assert.equal(await p.locator("tbody tr").count(), 1);
    await p.locator("#student-search").fill("zzzzzz");
    await p.getByText("Aucun étudiant trouvé").waitFor();
    await goto("examens/nouveau");
    await fill({
      matiere: "Systèmes " + id,
      dateExamen: "2030-06-24",
      heureDebut: "13:00",
      dureeMinutes: "90",
      salle: "E" + id,
      classe: "GL3-A",
    });
    const exam = await save("/api/examens");
    await p.waitForURL("**/examens/" + exam.idExamen);
    await goto("resultats");
    await p.locator("#examen").selectOption(String(exam.idExamen));
    await fill({ etudiantId: "1", note: "17" });
    await save("/api/resultats");
    await save(
      "/publier",
      "PATCH",
      p.getByRole("button", { name: "Publier", exact: true }),
    );
    await goto("internships/nouveau");
    await fill({
      titre: "Assistant recherche " + id,
      entreprise: "Campus",
      domaine: "Sciences",
      localisation: "Tunis",
      dureeMois: "4",
      dateLimite: "2030-03-01",
      description: "Observation et analyse des mesures.",
    });
    await save("/api/offres");
    await p.waitForURL("**/internships");
    await p.setViewportSize({ width: 390, height: 844 });
    await p.locator(".menu-btn").click();
    await p.keyboard.press("Escape");
    await p.locator(".sidebar").waitFor({ state: "hidden" });
    await p.getByText("Déconnexion", { exact: true }).click();
    await p.waitForURL("**/login");
    console.log("PASS Angular forms and logout");
    await login(p, "admin", 5173);
    await p.getByText("Créer un club").click();
    const name = "Astronomie " + id;
    await p.locator("[name=nom]").fill(name);
    await p.locator("[name=categorie]").fill("Sciences");
    await p.locator("textarea[name=description]").fill("Observation du ciel");
    await save("/api/clubs", "POST", p.getByText("Enregistrer"));
    await p.getByRole("searchbox").fill(name);
    await p.locator("article").filter({ hasText: name }).waitFor();
    const stud = await browser.newPage();
    await login(stud, "student", 5173);
    const card = stud.locator("article").filter({ hasText: name });
    await card.locator("button").click();
    await stud.getByText(/Demande envoyée/).waitFor();
    await p.reload();
    await p
      .locator(".club-tools")
      .filter({ hasText: name })
      .getByRole("button", { name: "Accepter", exact: true })
      .click();
    await p.getByText("Décision enregistrée.").waitFor();
    console.log("PASS React club and membership");
    await stud.goto("http://localhost:4200/resultats");
    await stud
      .getByText("Systèmes " + id)
      .first()
      .waitFor();
    console.log("PASS SSO and published result");
  } finally {
    await browser.close();
  }
});
