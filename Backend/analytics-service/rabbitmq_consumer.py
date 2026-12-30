import os
from functools import partial
from sqlalchemy.exc import SQLAlchemyError
import json
import logging
import asyncio
import hashlib
import aio_pika

from sqlalchemy.dialects.postgresql import insert
from database import engine
from models import EvenementRecu

logger = logging.getLogger("uvicorn.error")


def save_event(event_id, event_type, routing_key, payload):

    statement = insert(EvenementRecu).values(
        event_id=event_id,
        event_type=event_type,
        routing_key=routing_key,
        donnees=payload
    ).on_conflict_do_nothing(
        index_elements=["event_id"]
    )

    with engine.begin() as connection:
        connection.execute(statement)


def decode_event(message):
    payload = json.loads(message.body.decode("utf-8"))
    fields = {
        "stage.cree": ("idOffre",),
        "resultat.publie": ("idResultat", "etudiantId"),
        "adhesion.acceptee": ("adhesionId", "clubId", "etudiantId"),
    }
    key = message.routing_key
    if not isinstance(payload, dict) or key not in fields or any(
        type(payload.get(field)) is not int or payload[field] <= 0 for field in fields[key]
    ):
        raise ValueError("Données événement invalides")
    event_id = payload.get("eventId") or message.message_id
    if not event_id and key == "adhesion.acceptee":
        event_id = "club-" + hashlib.sha256(message.body).hexdigest()
    event_type = payload.get("eventType") or (message.headers or {}).get("eventType") or (
        "AdhesionAcceptedEvent" if key == "adhesion.acceptee" else key
    )
    if not all(isinstance(v, str) and 0 < len(v) <= 100 for v in (event_id, event_type)):
        raise ValueError("Identifiant ou type invalide")
    return event_id, event_type, key, payload


async def process_message(message, quarantine):
    async with message.process(requeue=True):
        try:
            event = decode_event(message)
            for attempt in range(3):
                try:
                    await asyncio.to_thread(save_event, *event)
                    return
                except SQLAlchemyError:
                    if attempt == 2:
                        raise
                    await asyncio.sleep(2 ** attempt)
        except (ValueError, SQLAlchemyError) as error:
            logger.warning("Événement en quarantaine, %s", type(error).__name__)
            # Confirm quarantine before acknowledging the original delivery.
            await quarantine.publish(aio_pika.Message(
                message.body, message_id=message.message_id,
                headers={"routing_key": message.routing_key},
                delivery_mode=aio_pika.DeliveryMode.PERSISTENT,
            ), routing_key="analytics.invalid", mandatory=True)


async def start_consumer(prefetch_count):

    connection = await aio_pika.connect_robust(
        host=os.getenv("RABBITMQ_HOST", "localhost"),
        port=int(os.getenv("RABBITMQ_PORT", "5672")),
        login=os.getenv("RABBITMQ_USERNAME", "guest"),
        password=os.getenv("RABBITMQ_PASSWORD", "guest")
    )

    channel = await connection.channel(on_return_raises=True)

    await channel.set_qos(prefetch_count=prefetch_count)

    # Exchange Internship and Exam
    exchange = await channel.declare_exchange(
        "educonnect.exchange",
        aio_pika.ExchangeType.TOPIC,
        durable=True
    )

    stage_queue = await channel.declare_queue(
        "analytics.stage.queue",
        durable=True
    )

    await stage_queue.bind(
        exchange,
        routing_key="stage.cree"
    )

    exam_queue = await channel.declare_queue(
        "analytics.resultat-publie.queue",
        durable=True
    )

    await exam_queue.bind(
        exchange,
        routing_key="resultat.publie"
    )

    # Exchange Club
    club_exchange = await channel.declare_exchange(
        "educonnect.events",
        aio_pika.ExchangeType.TOPIC,
        durable=True
    )

    club_queue = await channel.declare_queue(
        "analytics.club.adhesion.accepted",
        durable=True,
        arguments={
            "x-dead-letter-exchange": "educonnect.dlx",
            "x-dead-letter-routing-key": "analytics.club.adhesion.accepted",
        },
    )

    await club_queue.bind(
        club_exchange,
        routing_key="adhesion.acceptee"
    )

    dead_letter_exchange = await channel.declare_exchange(
        "educonnect.dlx",
        aio_pika.ExchangeType.DIRECT,
        durable=True
    )
    dead_letter_queue = await channel.declare_queue(
        "analytics.club.adhesion.accepted.dlq",
        durable=True
    )
    await dead_letter_queue.bind(
        dead_letter_exchange,
        routing_key="analytics.club.adhesion.accepted"
    )

    invalid = await channel.declare_queue("analytics.invalid.dlq", durable=True)
    await invalid.bind(dead_letter_exchange, routing_key="analytics.invalid")
    consume = partial(process_message, quarantine=dead_letter_exchange)

    await stage_queue.consume(consume)
    await exam_queue.consume(consume)
    await club_queue.consume(consume)

    logger.info("RabbitMQ Consumer Analytics CONNECTE")
    logger.info("Consumers actifs : Stage, Exam, Club")

    return connection