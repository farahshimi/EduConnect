const login = require("./login.cjs");
const { chromium } = require("@playwright/test");
const assert = require("node:assert/strict");
const { execFileSync } = require("node:child_process");

async function run(browser) {
  const services = execFileSync(
    "docker",
    ["compose", "-p", "eduaudit", "ps", "--services", "--status", "running"],
    { encoding: "utf8" },
  );
  assert(
    services.includes("api-gateway"),
    "Exécuter sur le projet isolé eduaudit",
  );
  // La santé de la Gateway ne garantit pas encore la découverte des routes.
  const routes = [
    "student-service/v3/api-docs",
    "club-service/v3/api-docs",
    "exam-service/v3/api-docs",
    "internship-service/v3/api-docs",
    "analytics-service/openapi.json",
  ];
  for (const route of routes) {
    for (let i = 0; ; i++) {
      const r = await fetch("http://localhost:8090/" + route, {
        signal: AbortSignal.timeout(10000),
      });
      await r.body?.cancel();
      if (r.status === 200) break;
      assert(
        [502, 503, 504].includes(r.status) && i < 45,
        route + " " + r.status,
      );
      await new Promise((resolve) => setTimeout(resolve, 2000));
    }
  }
  const admin = await login(await browser.newPage(), "admin");
  const student = await login(await browser.newPage(), "student");
  const root = "http://localhost:8090/";
  async function check(token, path, status = 200, method = "GET", body) {
    const headers = { "Content-Type": "application/json" };
    if (token) headers.Authorization = "Bearer " + token;
    const res = await fetch(
      path.startsWith("http://localhost:") ? path : root + path,
      { headers, method, body: JSON.stringify(body) },
    );
    const raw = await res.text();
    console.log(method, path, res.status);
    assert.equal(res.status, status, raw.slice(0, 240));
    if (status === 201 && path.startsWith("exam-service/")) {
      const created = JSON.parse(raw);
      const location =
        "/" + path + "/" + (created.idResultat ?? created.idExamen);
      assert.equal(res.headers.get("location"), location);
      await check(token, location.slice(1));
    }
    return raw && res.headers.get("content-type")?.includes("json")
      ? JSON.parse(raw)
      : raw;
  }
  const students = "student-service/api/etudiants",
    clubs = "club-service/api/clubs";
  const joins = "club-service/api/adhesions",
    exams = "exam-service/api/examens";
  const results = "exam-service/api/resultats",
    offers = "internship-service/api/offres";
  const applications = "internship-service/api/candidatures",
    analytics = "analytics-service/api/analytics";
  for (const user of ["enseignant", "responsable"]) {
    const teacher = user === "enseignant";
    const token = await login(await browser.newPage(), user);
    await check(token, students);
    await check(token, students, teacher ? 403 : 400, "POST", {});
    await check(token, exams);
    await check(token, exams, teacher ? 400 : 403, "POST", {});
    await check(token, applications, teacher ? 403 : 200);
    await check(token, clubs + "/stats");
    await check(token, analytics + "/dashboard");
    await check(token, joins, 403);
  }
  await check(null, students, 401);
  await check("invalid", students, 401);
  await check(student, students, 403);
  await check(student, students + "/2", 403);
  await check(student, "http://localhost:8082/api/etudiants/2", 403);
  await check(student, analytics + "/dashboard", 403);
  await check(student, analytics + "/events/resultats", 403);
  await check(student, clubs, 403, "POST", {});
  await check(student, offers, 403, "POST", {});
  await check(student, exams, 403, "POST", {});
  await check(admin, students + "/999999", 404);
  const users = await check(admin, students);
  const profile = {
    nom: "Ben Ali",
    prenom: "Ahmed",
    email: "student@example.com",
    matricule: "DEMO-001",
  };
  assert(
    !users.length ||
      users.some(
        (u) => u.idEtudiant === 1 && u.matricule === profile.matricule,
      ),
    "Base non dédiée",
  );
  if (!users.length)
    assert.equal(
      (await check(admin, students, 201, "POST", profile)).idEtudiant,
      1,
    );
  await check(admin, students, 409, "POST", profile);
  await check(admin, students, 400, "POST", {});
  await check(student, students + "/1");
  const dossier = students + "/1/dossier";
  const file = {
    niveau: "Licence 3",
    specialite: "Informatique",
    classe: "GL3-A",
    anneeUniversitaire: "2026-2027",
    statut: "ACTIF",
  };
  if (!users.length) await check(admin, dossier, 201, "POST", file);
  await check(student, dossier);
  const previous = new Set(
    (await check(admin, analytics + "/events")).evenements.map(
      (e) => e.event_id,
    ),
  );
  const suffix = Date.now().toString();
  const other = {
    ...profile,
    matricule: "QA-" + suffix,
    email: suffix + "@example.org",
  };
  const temporary = (await check(admin, students, 201, "POST", other))
    .idEtudiant;
  await check(admin, students + "/" + temporary, 200, "PUT", {
    ...other,
    prenom: "Lina",
  });
  const tempFile = await check(
    admin,
    students + "/" + temporary + "/dossier",
    201,
    "POST",
    file,
  );
  const fileUrl = "student-service/api/dossiers/" + tempFile.idDossier;
  await check(admin, fileUrl, 200, "PUT", { ...file, classe: "B" });
  await check(admin, fileUrl, 204, "DELETE");
  await check(admin, students + "/" + temporary, 204, "DELETE");
  const workshop = {
    nom: "QA " + suffix,
    categorie: "Sciences",
    description: "Robotique",
  };
  const tempClub = await check(admin, clubs, 201, "POST", workshop);
  await check(admin, clubs + "/" + tempClub.idClub, 200, "PUT", {
    ...workshop,
    description: "Atelier",
  });
  await check(admin, clubs + "/" + tempClub.idClub, 204, "DELETE");
  const club = await check(admin, clubs, 201, "POST", {
    nom: "Robotique " + suffix,
    categorie: "Sciences",
    description: "Atelier de robotique du campus",
  });
  await check(student, joins, 403, "POST", {
    clubId: club.idClub,
    etudiantId: 2,
  });
  const data = { clubId: club.idClub, etudiantId: 1 };
  const join = await check(student, joins, 201, "POST", data);
  await check(student, joins, 409, "POST", data);
  for (let i = 0; i < 2; i++)
    await check(
      admin,
      joins + "/" + join.idAdhesion + "/statut",
      200,
      "PATCH",
      { statut: "ACCEPTEE" },
    );
  const testExam = {
    classe: file.classe,
    matiere: "Réseaux",
    dateExamen: "2030-05-16",
    heureDebut: "10:00",
    dureeMinutes: 90,
    salle: "B" + suffix,
    typeExamen: "FINAL",
  };
  const tempExam = await check(admin, exams, 201, "POST", testExam);
  await check(admin, exams, 409, "POST", testExam);
  await check(admin, exams + "/" + tempExam.idExamen, 200, "PUT", {
    ...testExam,
    dureeMinutes: 100,
  });
  await check(admin, exams + "/" + tempExam.idExamen, 204, "DELETE");
  const exam = await check(admin, exams, 201, "POST", {
    classe: file.classe,
    matiere: "Architecture",
    dateExamen: "2030-05-15",
    heureDebut: "10:00",
    dureeMinutes: 90,
    salle: "A" + suffix,
    typeExamen: "FINAL",
  });
  assert(
    (await check(student, exams)).some((e) => e.idExamen === exam.idExamen),
  );
  const result = await check(admin, results, 201, "POST", {
    examenId: exam.idExamen,
    etudiantId: 1,
    note: 15,
  });
  await check(admin, results + "/" + result.idResultat, 200, "PUT", {
    note: 16,
  });
  await check(
    admin,
    results + "/" + result.idResultat + "/publier",
    200,
    "PATCH",
  );
  await check(student, results + "/etudiant/2", 403);
  assert(
    (await check(student, results + "/etudiant/1")).some(
      (r) => r.idResultat === result.idResultat,
    ),
  );
  await check(admin, exams + "/" + exam.idExamen + "/statistiques");
  const offer = await check(admin, offers, 200, "POST", {
    titre: "Développement web",
    entreprise: "Campus",
    domaine: "Web",
    localisation: "Tunis",
    dureeMois: 3,
  });
  await check(student, offers + "/" + offer.idOffre, 403);
  await check(admin, offers + "/" + offer.idOffre + "/publier", 200, "PUT");
  const apply = applications + "/offre/" + offer.idOffre;
  const cv = { cvUrl: "https://example.org/cv.pdf" };
  await check(student, apply, 400, "POST", { cvUrl: "invalid" });
  const tempApplication = await check(student, apply, 200, "POST", cv);
  await check(
    student,
    applications + "/" + tempApplication.idCandidature,
    200,
    "PUT",
    { cvUrl: "https://example.org/test.pdf" },
  );
  await check(
    student,
    applications + "/" + tempApplication.idCandidature,
    200,
    "DELETE",
  );
  const application = await check(student, apply, 200, "POST", cv);
  await check(student, apply, 409, "POST", cv);
  await check(
    admin,
    applications + "/" + application.idCandidature + "/accepter",
    200,
    "PUT",
  );
  const dashboard = await check(admin, analytics + "/dashboard");
  assert(Object.values(dashboard).every((v) => v.status !== "INDISPONIBLE"));
  await check(admin, analytics + "/reports/stages", 200, "POST");
  const reports = await check(admin, analytics + "/reports");
  const report = reports[0].id_rapport;
  await check(admin, analytics + "/reports/" + report);
  await check(admin, analytics + "/indicators");
  await check(
    admin,
    analytics + "/compare?rapport1=" + report + "&rapport2=" + report,
  );
  assert(
    (await check(admin, analytics + "/reports/" + report + "/pdf")).startsWith(
      "%PDF",
    ),
  );
  for (const service of ["students", "clubs", "exams", "internships"])
    await check(admin, analytics + "/" + service);
  for (let i = 0; i < 35; i++) {
    const events = (await check(admin, analytics + "/events")).evenements;
    const fresh = events.filter((e) => !previous.has(e.event_id));
    if (
      ["stage.cree", "resultat.publie", "adhesion.acceptee"].every((key) =>
        fresh.some((e) => e.routing_key === key),
      )
    ) {
      assert.equal(fresh.length, 3);
      const tempOffer = await check(admin, offers, 200, "POST", {
        titre: "Contrôle",
        entreprise: "Campus",
      });
      await check(admin, offers + "/" + tempOffer.idOffre, 200, "PUT", {
        titre: "Contrôle qualité",
        entreprise: "Campus",
      });
      await check(admin, offers + "/" + tempOffer.idOffre, 200, "DELETE");
      console.log("PASS campus");
      return;
    }
    await new Promise((resolve) => setTimeout(resolve, 1500));
  }
  throw Error("Événements incomplets");
}
chromium.launch().then(async (browser) => {
  try {
    await run(browser);
  } finally {
    await browser.close();
  }
});
