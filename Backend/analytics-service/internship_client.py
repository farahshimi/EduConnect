import httpx

GATEWAY_URL = "http://localhost:8090"


async def get_offres():
    async with httpx.AsyncClient(timeout=10.0) as client:
        response = await client.get(
            f"{GATEWAY_URL}/internship-service/api/offres"
        )
        response.raise_for_status()
        return response.json()