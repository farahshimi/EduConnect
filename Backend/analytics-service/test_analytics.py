import json
from types import SimpleNamespace

import pytest
from fastapi.testclient import TestClient

from main import app
from rabbitmq_consumer import decode_event


def test_private_dashboard():
    assert TestClient(app).get("/api/analytics/dashboard").status_code == 401


def test_health():
    assert TestClient(app).get("/health").json() == {"status": "UP"}


def test_stable_legacy_id():
    message = SimpleNamespace(body=b'{"adhesionId":2,"etudiantId":1,"clubId":3}',
                              routing_key="adhesion.acceptee", headers={}, message_id=None)
    assert decode_event(message)[0] == decode_event(message)[0]


@pytest.mark.parametrize("payload", [[], {}, {"idOffre": True}, {"idOffre": -1}, {"idOffre": 1}])
def test_reject_invalid_stage(payload):
    with pytest.raises(ValueError):
        decode_event(SimpleNamespace(body=json.dumps(payload).encode(),
                                     routing_key="stage.cree", headers={}, message_id=None))


def test_analytics_unavailable(monkeypatch):
    import asyncio
    import httpx
    from fastapi import HTTPException
    from services_client import fetch_data

    async def unavailable(*args, **kwargs):
        raise httpx.ConnectError("offline")

    monkeypatch.setattr(httpx.AsyncClient, "get", unavailable)
    with pytest.raises(HTTPException) as error:
        asyncio.run(fetch_data("/unavailable"))
    assert error.value.status_code == 503


def test_retry_database(monkeypatch):
    import asyncio
    from unittest.mock import AsyncMock, MagicMock, Mock
    from sqlalchemy.exc import OperationalError
    import rabbitmq_consumer as consumer

    store = Mock(side_effect=[OperationalError("offline", None, None), None])
    monkeypatch.setattr(consumer, "save_event", store)
    monkeypatch.setattr(asyncio, "sleep", AsyncMock())
    message = MagicMock(body=b'{"eventId":"test","idOffre":1}', routing_key="stage.cree", headers={})
    quarantine = AsyncMock()
    asyncio.run(consumer.process_message(message, quarantine))
    assert store.call_count == 2
    quarantine.publish.assert_not_awaited()


def test_publications_privees():
    assert TestClient(app).get("/api/analytics/events/resultats").status_code == 401


def test_metrics_require_scrape_key(monkeypatch):
    client = TestClient(app)
    monkeypatch.setattr("main.metrics_key", "")
    assert client.get("/metrics").status_code == 403
    monkeypatch.setattr("main.metrics_key", "test-only")
    assert client.get("/metrics", headers={"Authorization": "Bearer test-only"}).status_code == 403
    client.get("/health")
    result = client.get("/metrics", headers={"Authorization": "Scrape test-only"})
    assert result.status_code == 200
    assert 'analytics_http_seconds_count{status="200"}' in result.text
    assert "test-only" not in result.text


def test_config_server_priorite_et_validation(monkeypatch):
    import asyncio
    import httpx
    from config_client import load_config

    specific = {"educonnect.openapi.title": "Examens reçus",
                "analytics.rabbitmq.prefetch-count": "12",
                "analytics.gateway.timeout-seconds": "8"}

    async def get(client, url):
        assert url == "http://config-server:8888/analytics-service/default"
        return httpx.Response(200, request=httpx.Request("GET", url), json={
            "name": "analytics-service",
            "propertySources": [{"source": specific},
                                {"source": {"analytics.gateway.timeout-seconds": "15"}}]
        })

    monkeypatch.setenv("CONFIG_SERVER_URL", "http://config-server:8888/")
    monkeypatch.setattr(httpx.AsyncClient, "get", get)
    config = asyncio.run(load_config())
    assert (config.timeout, config.prefetch, config.title) == (8, 12, "Examens reçus")
    specific["analytics.rabbitmq.prefetch-count"] = "0"
    with pytest.raises(ValueError):
        asyncio.run(load_config())
