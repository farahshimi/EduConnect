import os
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


async def process_message(message):

    async with message.process(requeue=False):

        payload = json.loads(message.body.decode("utf-8"))

        event_id = payload.get("eventId") or message.message_id

        # Club-service events do not provide an eventId
        if not event_id and message.routing_key == "adhesion.acceptee":
            event_id = "club-" + hashlib.sha256(
                message.body
            ).hexdigest()

        if not event_id:
            raise ValueError("Event ID manquant")

        event_type = (
            payload.get("eventType")
            or (message.headers or {}).get("eventType")
            or (
                "AdhesionAcceptedEvent"
                if message.routing_key == "adhesion.acceptee"
                else message.routing_key
            )
        )

        await asyncio.to_thread(
            save_event,
            event_id,
            event_type,
            message.routing_key,
            payload
        )

        logger.info(
            "Evenement RabbitMQ recu : %s | ID : %s",
            event_type,
            event_id
        )


async def start_consumer():

    connection = await aio_pika.connect_robust(
        host=os.getenv("RABBITMQ_HOST", "localhost"),
        port=int(os.getenv("RABBITMQ_PORT", "5672")),
        login=os.getenv("RABBITMQ_USERNAME", "guest"),
        password=os.getenv("RABBITMQ_PASSWORD", "guest")
    )

    channel = await connection.channel()

    await channel.set_qos(prefetch_count=10)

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

    # Start all three consumers
    await stage_queue.consume(process_message)
    await exam_queue.consume(process_message)
    await club_queue.consume(process_message)

    logger.info("RabbitMQ Consumer Analytics CONNECTE")
    logger.info("Consumers actifs : Stage, Exam, Club")

    return connection