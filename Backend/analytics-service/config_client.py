"""Paramètres publics d’Analytics lus une fois avant son enregistrement Eureka."""
import os

import httpx
from pydantic import BaseModel, Field


class AnalyticsConfig(BaseModel):
    title: str = Field(alias="educonnect.openapi.title", min_length=1)
    timeout: float = Field(alias="analytics.gateway.timeout-seconds", gt=0, le=60)
    prefetch: int = Field(alias="analytics.rabbitmq.prefetch-count", ge=1, le=1000)


async def load_config():
    url = os.getenv("CONFIG_SERVER_URL", "http://localhost:8888")
    async with httpx.AsyncClient(timeout=5.0) as client:
        response = await client.get(f"{url.rstrip('/')}/analytics-service/default")
        response.raise_for_status()
    config = response.json()
    if config.get("name") != "analytics-service":
        raise ValueError("Configuration Analytics inattendue")
    # Config Server renvoie la source prioritaire en premier.
    values = {}
    for entry in reversed(config["propertySources"]):
        values.update(entry["source"])
    return AnalyticsConfig.model_validate(values)
