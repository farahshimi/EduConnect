// Migration locale des realms déjà importés. Ne remplace aucun client existant.
const assert = require("node:assert/strict");
const realm = require("../infrastructure/keycloak/educonnect-realm.json");
const keycloak = "http://localhost:8180";
const gateway = "http://localhost:8090";

async function main() {
  assert.equal(process.env.KEYCLOAK_PUBLIC_URL, keycloak);
  assert.equal(process.env.GATEWAY_PUBLIC_URL, gateway);
  assert(
    process.env.KC_BOOTSTRAP_ADMIN_PASSWORD,
    "Mot de passe administrateur requis",
  );
  const source = realm.clients.find((c) => c.clientId === "educonnect-swagger");
  const client = JSON.parse(
    JSON.stringify(source).replaceAll("${GATEWAY_PUBLIC_URL}", gateway),
  );
  const response = await fetch(
    keycloak + "/realms/master/protocol/openid-connect/token",
    {
      method: "POST",
      redirect: "error",
      body: new URLSearchParams({
        client_id: "admin-cli",
        grant_type: "password",
        username: "admin",
        password: process.env.KC_BOOTSTRAP_ADMIN_PASSWORD,
      }),
    },
  );
  assert(response.ok, "Authentification administrateur refusée");
  const headers = {
    Authorization: "Bearer " + (await response.json()).access_token,
    "Content-Type": "application/json",
  };
  const url = keycloak + "/admin/realms/educonnect/clients";
  const lookup = async () => {
    const result = await fetch(url + "?clientId=" + client.clientId, {
      headers,
      redirect: "error",
    });
    assert(result.ok, "Lecture du client impossible");
    return (await result.json())[0];
  };
  if (!(await lookup())) {
    const created = await fetch(url, {
      method: "POST",
      headers,
      redirect: "error",
      body: JSON.stringify(client),
    });
    assert.equal(created.status, 201, "Création du client impossible");
  }
  const saved = await lookup();
  for (const key of [
    "publicClient",
    "standardFlowEnabled",
    "directAccessGrantsEnabled",
    "implicitFlowEnabled",
    "redirectUris",
    "webOrigins",
  ]) {
    assert.deepEqual(saved[key], client[key], key);
  }
  assert.equal(saved.attributes["pkce.code.challenge.method"], "S256");
  console.log(
    "Client Swagger vérifié, PKCE S256 et redirection locale unique.",
  );
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
