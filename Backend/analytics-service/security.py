import os
import jwt

from fastapi import Depends, HTTPException, Security
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials, OAuth2AuthorizationCodeBearer

ISSUER = os.getenv(
    "KEYCLOAK_ISSUER_URI",
    "http://localhost:8180/realms/educonnect"
)

JWK_SET_URI = os.getenv(
    "KEYCLOAK_JWK_SET_URI",
    "http://localhost:8180/realms/educonnect/protocol/openid-connect/certs"
)

ALLOWED_CLIENTS = {
    "educonnect-frontend",
    "educonnect-web",
    "educonnect-swagger"
}

STAFF_ROLES = {
    "ADMIN",
    "ENSEIGNANT",
    "RESPONSABLE_UNIVERSITAIRE"
}

oidc = ISSUER + "/protocol/openid-connect"
keycloak = OAuth2AuthorizationCodeBearer(
    authorizationUrl=oidc + "/auth",
    tokenUrl=oidc + "/token",
    scheme_name="keycloak",
    scopes={"openid": "Connexion avec Keycloak"},
    description="Connexion Keycloak avec PKCE. Laissez le secret vide.",
    auto_error=False,
)

bearer = HTTPBearer(
    auto_error=False, scheme_name="bearerAuth", bearerFormat="JWT",
    description="Option manuelle. Collez le JWT sans le préfixe Bearer."
)

jwks_client = jwt.PyJWKClient(
    JWK_SET_URI,
    timeout=5
)


def require_staff(
    _oauth_token: str | None = Security(keycloak, scopes=["openid"]),
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
):

    if credentials is None:
        raise HTTPException(
            status_code=401,
            detail="Token JWT manquant",
            headers={"WWW-Authenticate": "Bearer"}
        )

    token = credentials.credentials

    try:
        signing_key = jwks_client.get_signing_key_from_jwt(token)

        claims = jwt.decode(
            token,
            signing_key.key,
            algorithms=["RS256"],
            issuer=ISSUER,
            audience="educonnect-api",
            options={
                "require": ["iss", "exp", "sub", "iat"]
            }
        )

    except jwt.exceptions.PyJWKClientConnectionError:
        raise HTTPException(
            status_code=503,
            detail="Keycloak indisponible"
        )

    except jwt.exceptions.PyJWTError:
        raise HTTPException(
            status_code=401,
            detail="Token JWT invalide ou expire",
            headers={"WWW-Authenticate": "Bearer"}
        )

    if (
        claims.get("azp") not in ALLOWED_CLIENTS
        or claims.get("typ") != "Bearer"
    ):
        raise HTTPException(
            status_code=401,
            detail="Token non autorise",
            headers={"WWW-Authenticate": "Bearer"}
        )

    roles = set(
        claims.get("realm_access", {}).get("roles", [])
    )

    if not roles.intersection(STAFF_ROLES):
        raise HTTPException(
            status_code=403,
            detail="Acces reserve au personnel universitaire"
        )

    return claims