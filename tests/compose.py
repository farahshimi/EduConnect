"""Contrôle les deux variantes Compose sans démarrer de conteneurs."""
import json
import os
import secrets
import subprocess


def config(*options):
    command = ["docker", "compose", *options, "config", "--format", "json"]
    env = dict(os.environ, TRUSTED_PROXY_CIDR="127.0.0.1/32", KC_DB_PASSWORD=secrets.token_hex(24))
    return json.loads(subprocess.check_output(command, env=env))


dev = config()
prod = config("-f", "docker-compose.yml", "-f", "docker-compose.prod.yml")
for model in (dev, prod):
    services = model["services"]
    assert model["networks"]["database"]["internal"]
    for name, service in services.items():
        if name == "metrics-init":
            assert service["network_mode"] == "none"
            continue
        assert service["healthcheck"]["test"] and service["restart"] == "unless-stopped", name
        assert service["mem_limit"] and service["cpus"], name
        for dependency in service.get("depends_on", {}).values():
            assert dependency["condition"] in ("service_healthy", "service_completed_successfully")
        for port in service.get("ports", []):
            assert port["host_ip"] == "127.0.0.1", name
        env = service.get("environment", {})
        if "KEYCLOAK_ISSUER_URI" in env:
            assert env["KEYCLOAK_ISSUER_URI"] == services["keycloak"]["environment"]["KC_HOSTNAME"] + "/realms/educonnect"
            assert env["KEYCLOAK_JWK_SET_URI"].startswith("http://keycloak:8080/")
    assert "actuator/health" in str(services["api-gateway"]["healthcheck"])
    assert not services["mysql-stages"].get("ports")
    assert not services["postgres-analytics"].get("ports")

assert dev["services"]["student-service"]["ports"]
assert dev["services"]["keycloak"]["command"][0] == "start-dev"
assert prod["services"]["keycloak"]["command"] == ["start"]
assert prod["services"]["keycloak"]["environment"]["KC_DB"] == "postgres"
assert "MYSQL_ROOT_PASSWORD" not in prod["services"]["mysql-stages"]["environment"]
assert {n for n, s in prod["services"].items() if s.get("ports")} == {
    "frontend", "frontend-angular", "api-gateway", "keycloak"
}
print("Compose dev et prod validés")
