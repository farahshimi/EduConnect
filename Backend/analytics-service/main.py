from fastapi import FastAPI, Header, Depends, HTTPException
from contextlib import asynccontextmanager
from collections import Counter
from datetime import date
from sqlalchemy.orm import Session
import py_eureka_client.eureka_client as eureka_client

from database import Base, engine, get_db
import models
from reports import router, save_report

from internship_client import get_offres
from services_client import (
    get_etudiants,
    get_examens,
    get_club_stats
)


# ==========================================
# INITIALISATION POSTGRESQL ET EUREKA
# ==========================================

@asynccontextmanager
async def lifespan(app: FastAPI):

    Base.metadata.create_all(bind=engine)

    await eureka_client.init_async(
        eureka_server="http://localhost:8761/eureka/",
        app_name="analytics-service",
        instance_port=8086,
        instance_host="localhost",
        instance_ip="127.0.0.1"
    )

    try:
        yield
    finally:
        await eureka_client.stop_async()


# ==========================================
# APPLICATION FASTAPI
# ==========================================

app = FastAPI(
    title="EduConnect - Smart Analytics",
    description="Microservice de statistiques universitaires",
    version="1.0.0",
    lifespan=lifespan
)

app.include_router(router)


@app.get("/")
def home():
    return {
        "service": "Smart Analytics",
        "status": "UP"
    }


@app.get("/health")
def health():
    return {"status": "UP"}


# ==========================================
# STATISTIQUES DES STAGES
# ==========================================

@app.get("/api/analytics/internships", tags=["Stages"])
async def internship_statistics():

    offres = await get_offres()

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
        if offre["dureeMois"] > 0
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


# ==========================================
# STATISTIQUES DES ETUDIANTS
# ==========================================

@app.get("/api/analytics/students", tags=["Etudiants"])
async def student_statistics():

    etudiants = await get_etudiants()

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


# ==========================================
# STATISTIQUES DES EXAMENS
# ==========================================

@app.get("/api/analytics/exams", tags=["Examens"])
async def exam_statistics(
    authorization: str | None = Header(default=None)
):

    examens = await get_examens(authorization)

    return {
        "total_examens_accessibles": len(examens)
    }


# ==========================================
# STATISTIQUES DES CLUBS
# ==========================================

@app.get("/api/analytics/clubs", tags=["Clubs"])
async def club_statistics():

    return await get_club_stats()


# ==========================================
# DASHBOARD GLOBAL
# ==========================================

@app.get("/api/analytics/dashboard", tags=["Dashboard"])
async def global_dashboard(
    authorization: str | None = Header(default=None)
):

    resultats = {}

    fonctions = {
        "stages": internship_statistics,
        "etudiants": student_statistics,
        "clubs": club_statistics
    }

    for domaine, fonction in fonctions.items():

        try:
            resultats[domaine] = await fonction()

        except HTTPException as e:
            resultats[domaine] = {
                "status": "INDISPONIBLE",
                "code": e.status_code
            }

        except Exception:
            resultats[domaine] = {
                "status": "INDISPONIBLE"
            }

    try:

        resultats["examens"] = await exam_statistics(
            authorization
        )

    except HTTPException as e:

        resultats["examens"] = {
            "status": "INDISPONIBLE",
            "code": e.status_code
        }

    except Exception:

        resultats["examens"] = {
            "status": "INDISPONIBLE"
        }

    return resultats


# ==========================================
# GENERATION ET SAUVEGARDE DES RAPPORTS
# ==========================================

@app.post(
    "/api/analytics/reports/{domaine}",
    tags=["Rapports et Indicateurs"]
)
async def generate_report(
    domaine: str,
    authorization: str | None = Header(default=None),
    db: Session = Depends(get_db)
):

    domaine = domaine.lower()

    if domaine == "stages":

        donnees = await internship_statistics()

    elif domaine == "etudiants":

        donnees = await student_statistics()

    elif domaine == "clubs":

        donnees = await club_statistics()

    elif domaine == "examens":

        donnees = await exam_statistics(authorization)

    else:

        raise HTTPException(
            status_code=400,
            detail=(
                "Domaine invalide : "
                "stages, etudiants, clubs, examens"
            )
        )

    return save_report(db, domaine, donnees)