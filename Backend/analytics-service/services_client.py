import os
import httpx

from fastapi import HTTPException

GATEWAY_TIMEOUT = 10.0
GATEWAY_URL = os.getenv(
    "GATEWAY_URL",
    "http://localhost:8090"
)


async def fetch_data(path, authorization=None):

    headers = {}

    if authorization:
        headers["Authorization"] = authorization

    try:
        async with httpx.AsyncClient(timeout=GATEWAY_TIMEOUT) as client:

            response = await client.get(
                f"{GATEWAY_URL}{path}",
                headers=headers
            )

            response.raise_for_status()

            return response.json()

    except httpx.HTTPStatusError as e:
        raise HTTPException(
            status_code=e.response.status_code,
            detail=f"Erreur du microservice : {path}"
        )

    except httpx.RequestError:
        raise HTTPException(
            status_code=503,
            detail=f"Microservice indisponible : {path}"
        )


async def get_etudiants(authorization=None):

    return await fetch_data(
        "/student-service/api/etudiants",
        authorization
    )


async def get_examens(authorization=None):

    return await fetch_data(
        "/exam-service/api/examens",
        authorization
    )


async def get_club_stats(authorization=None):

    return await fetch_data(
        "/club-service/api/clubs/stats",
        authorization
    )