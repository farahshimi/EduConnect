import os
import jwt

from fastapi import Depends, HTTPException
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials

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
    "educonnect-web"
}

STAFF_ROLES = {
    "ADMIN",
    "ENSEIGNANT",
    "RESPONSABLE_UNIVERSITAIRE"
}

bearer = HTTPBearer(auto_error=False)

jwks_client = jwt.PyJWKClient(
    JWK_SET_URI,
    timeout=5
)


def require_staff(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer)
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
            options={
                "verify_aud": False,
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