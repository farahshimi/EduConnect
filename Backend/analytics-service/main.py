import asyncio
import os
import socket
import secrets
from pathlib import Path
from time import perf_counter

from fastapi import Request, Response
from prometheus_client import CONTENT_TYPE_LATEST, Summary, generate_latest

from fastapi import FastAPI, APIRouter, Header, Depends, HTTPException
from contextlib import asynccontextmanager
from collections import Counter
from datetime import date
from sqlalchemy.orm import Session

import py_eureka_client.eureka_client as eureka_client

import services_client
from config_client import load_config
from database import Base, engine, get_db
import models

from reports import router, save_report
from rabbitmq_consumer import start_consumer
from security import require_staff

from internship_client import get_offres
from services_client import (
    get_etudiants,
    get_examens,
    get_club_stats
)


# INITIALISATION POSTGRESQL, EUREKA ET RABBITMQ

@asynccontextmanager
async def lifespan(app: FastAPI):

    config = await load_config()
    app.title = config.title
    app.openapi_schema = None
    services_client.GATEWAY_TIMEOUT = config.timeout
    Base.metadata.create_all(bind=engine)

    eureka_url = os.getenv(
        "EUREKA_URL",
        "http://localhost:8761/eureka/"
    )

    instance_host = os.getenv(
        "EUREKA_INSTANCE_HOSTNAME",
        "localhost"
    )

    await eureka_client.init_async(
        eureka_server=eureka_url,
        app_name="analytics-service",
        instance_port=8086,
        instance_host=instance_host,
        instance_ip=socket.gethostbyname(instance_host)
    )

    rabbit_connection = None

    try:
        rabbit_connection = await start_consumer(config.prefetch)
        yield

    finally:
        try:
            if rabbit_connection is not None:
                await rabbit_connection.close()
        finally:
            await eureka_client.stop_async()


# APPLICATION FASTAPI

app = FastAPI(
    title="EduConnect - Smart Analytics",
    servers=[{"url": "/analytics-service", "description": "Gateway"}],
    description="Microservice de statistiques universitaires",
    version="1.0.0",
    lifespan=lifespan
)

key_file = Path("/run/metrics/metrics.key")
metrics_key = key_file.read_text().strip() if key_file.is_file() else ""
http_duration = Summary("analytics_http_seconds", "Durée des requêtes HTTP hors collecte", ["status"])


@app.middleware("http")
async def measure_requests(request: Request, call_next):
    if request.url.path == "/metrics":
        return await call_next(request)
    start = perf_counter()
    status = 500
    try:
        response = await call_next(request)
        status = response.status_code
        return response
    finally:
        http_duration.labels(str(status)).observe(perf_counter() - start)


@app.get("/metrics", include_in_schema=False)
def metrics(request: Request):
    header = request.headers.get("Authorization", "")
    if not metrics_key or not secrets.compare_digest(header.encode(), f"Scrape {metrics_key}".encode()):
        raise HTTPException(status_code=403, detail="Accès réservé à la collecte")
    return Response(generate_latest(), headers={"Content-Type": CONTENT_TYPE_LATEST})


analytics_router = APIRouter(
    prefix="/api/analytics",
    dependencies=[Depends(require_staff)]
)

app.include_router(
    router,
    dependencies=[Depends(require_staff)]
)


@app.get("/")
def home():

    return {
        "service": "Smart Analytics",
        "status": "UP"
    }


@app.get("/health")
def health():
    return {"status": "UP"}


# STATISTIQUES DES STAGES

@analytics_router.get("/internships", tags=["Stages"])
async def internship_statistics(
    authorization: str | None = Header(default=None)
):

    offres = await get_offres(authorization)

    total = len(offres)

    publiees = sum(
        1 for offre in offres
        if offre["statut"] == "PUBLIEE"
    )

    brouillons = sum(
        1 for offre in offres
        if offre["statut"] == "BROUILLON"
    )

    par_domaine = Counter(
        offre["domaine"] for offre in offres
    )

    par_entreprise = Counter(
        offre["entreprise"] for offre in offres
    )

    par_localisation = Counter(
        offre["localisation"] for offre in offres
    )

    durees = [
        offre["dureeMois"] for offre in offres
        if offre["dureeMois"] is not None
        and offre["dureeMois"] > 0
    ]

    duree_moyenne = (
        round(sum(durees) / len(durees), 2)
        if durees else 0
    )

    return {
        "total_offres": total,
        "offres_publiees": publiees,
        "offres_brouillons": brouillons,
        "par_domaine": dict(par_domaine),
        "par_entreprise": dict(par_entreprise),
        "par_localisation": dict(par_localisation),
        "duree_moyenne_mois": duree_moyenne
    }


# STATISTIQUES DES ETUDIANTS

@analytics_router.get("/students", tags=["Etudiants"])
async def student_statistics(
    authorization: str | None = Header(default=None)
):

    etudiants = await get_etudiants(authorization)

    ages = []
    aujourd_hui = date.today()

    for etudiant in etudiants:

        naissance = etudiant.get("dateNaissance")

        if naissance:

            naissance = date.fromisoformat(naissance)

            age = aujourd_hui.year - naissance.year - (
                (aujourd_hui.month, aujourd_hui.day)
                < (naissance.month, naissance.day)
            )

            if age >= 0:
                ages.append(age)

    tranches = {
        "moins_de_20": sum(
            1 for a in ages if a < 20
        ),
        "20_a_24": sum(
            1 for a in ages if 20 <= a <= 24
        ),
        "25_et_plus": sum(
            1 for a in ages if a >= 25
        )
    }

    return {
        "total_etudiants": len(etudiants),
        "age_moyen": (
            round(sum(ages) / len(ages), 2)
            if ages else None
        ),
        "par_tranche_age": tranches
    }


# STATISTIQUES DES EXAMENS

@analytics_router.get("/exams", tags=["Examens"])
async def exam_statistics(
    authorization: str | None = Header(default=None)
):

    examens = await get_examens(authorization)

    return {
        "total_examens_accessibles": len(examens)
    }


# STATISTIQUES DES CLUBS

@analytics_router.get("/clubs", tags=["Clubs"])
async def club_statistics(
    authorization: str | None = Header(default=None)
):

    return await get_club_stats(authorization)


# DASHBOARD GLOBAL

@analytics_router.get("/dashboard", tags=["Dashboard"])
async def global_dashboard(
    authorization: str | None = Header(default=None)
):

    fonctions = {
        "stages": internship_statistics,
        "etudiants": student_statistics,
        "clubs": club_statistics,
        "examens": exam_statistics
    }

    async def collect(fonction):
        try:
            return await fonction(authorization)
        except HTTPException as exc:
            return {"status": "INDISPONIBLE", "code": exc.status_code}

    values = await asyncio.gather(*(collect(fn) for fn in fonctions.values()))
    return dict(zip(fonctions, values))


# GENERATION ET SAUVEGARDE DES RAPPORTS

@analytics_router.post(
    "/reports/{domaine}",
    tags=["Rapports et Indicateurs"]
)
async def generate_report(
    domaine: str,
    authorization: str | None = Header(default=None),
    db: Session = Depends(get_db)
):

    domaine = domaine.lower()

    if domaine == "stages":

        donnees = await internship_statistics(authorization)

    elif domaine == "etudiants":

        donnees = await student_statistics(authorization)

    elif domaine == "clubs":

        donnees = await club_statistics(authorization)

    elif domaine == "examens":

        donnees = await exam_statistics(authorization)

    else:
        raise HTTPException(
            status_code=400,
            detail="Domaine invalide : stages, etudiants, clubs, examens"
        )

    return save_report(db, domaine, donnees)


# EVENEMENTS RABBITMQ

@analytics_router.get("/events/resultats", tags=["RabbitMQ"])
def publications_recues(db: Session = Depends(get_db)):
    query = db.query(models.EvenementRecu).filter(
        models.EvenementRecu.routing_key == "resultat.publie"
    )
    dernier = query.order_by(models.EvenementRecu.date_reception.desc()).first()
    return {"total": query.count(), "dernier": dernier.event_id if dernier else None}


@analytics_router.get("/events", tags=["RabbitMQ"])
def get_events(db: Session = Depends(get_db)):

    events = db.query(models.EvenementRecu).order_by(
        models.EvenementRecu.date_reception.desc()
    ).all()

    return {
        "total_evenements": len(events),
        "evenements": [
            {
                "event_id": event.event_id,
                "event_type": event.event_type,
                "routing_key": event.routing_key,
                "date_reception": event.date_reception
            }
            for event in events
        ]
    }


app.include_router(analytics_router)