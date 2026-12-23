from datetime import date, datetime, time, timezone
from io import BytesIO
from xml.sax.saxutils import escape

from fastapi import APIRouter, Depends, HTTPException
from fastapi.responses import StreamingResponse
from sqlalchemy.orm import Session
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer
from reportlab.lib.styles import getSampleStyleSheet

from database import get_db
from models import RapportStatistique, IndicateurPerformance

router = APIRouter(
    prefix="/api/analytics",
    tags=["Rapports et Indicateurs"]
)


def serialize_report(rapport):
    return {
        "id_rapport": rapport.id_rapport,
        "titre": rapport.titre,
        "domaine": rapport.domaine,
        "date_generation": rapport.date_generation,
        "donnees": rapport.donnees,
        "indicateurs": [
            {
                "nom": i.nom,
                "valeur": i.valeur,
                "unite": i.unite
            }
            for i in rapport.indicateurs
        ]
    }


def save_report(db, domaine, donnees):
    rapport = RapportStatistique(
        titre=f"Rapport statistique - {domaine}",
        domaine=domaine,
        donnees=donnees
    )

    for nom, valeur in donnees.items():
        if isinstance(valeur, (int, float)) and not isinstance(valeur, bool):
            unite = "nombre"

            if "taux" in nom.lower():
                unite = None
            elif "duree" in nom.lower():
                unite = "mois"
            elif "age" in nom.lower():
                unite = "ans"

            rapport.indicateurs.append(
                IndicateurPerformance(
                    nom=nom,
                    domaine=domaine,
                    valeur=float(valeur),
                    unite=unite
                )
            )

    db.add(rapport)
    db.commit()
    db.refresh(rapport)

    return serialize_report(rapport)


@router.get("/reports")
def get_reports(
    domaine: str | None = None,
    date_debut: date | None = None,
    date_fin: date | None = None,
    db: Session = Depends(get_db)
):
    if date_debut and date_fin and date_debut > date_fin:
        raise HTTPException(400, "Periode invalide")

    query = db.query(RapportStatistique)

    if domaine:
        query = query.filter(
            RapportStatistique.domaine == domaine
        )

    if date_debut:
        query = query.filter(
            RapportStatistique.date_generation >=
            datetime.combine(
                date_debut, time.min, tzinfo=timezone.utc
            )
        )

    if date_fin:
        query = query.filter(
            RapportStatistique.date_generation <=
            datetime.combine(
                date_fin, time.max, tzinfo=timezone.utc
            )
        )

    rapports = query.order_by(
        RapportStatistique.date_generation.desc()
    ).all()

    return [serialize_report(r) for r in rapports]


@router.get("/reports/{id_rapport}")
def get_report(
    id_rapport: int,
    db: Session = Depends(get_db)
):
    rapport = db.get(RapportStatistique, id_rapport)

    if not rapport:
        raise HTTPException(404, "Rapport introuvable")

    return serialize_report(rapport)


@router.get("/indicators")
def get_indicators(
    domaine: str | None = None,
    db: Session = Depends(get_db)
):
    query = db.query(IndicateurPerformance)

    if domaine:
        query = query.filter(
            IndicateurPerformance.domaine == domaine
        )

    return [
        {
            "id_indicateur": i.id_indicateur,
            "nom": i.nom,
            "domaine": i.domaine,
            "valeur": i.valeur,
            "unite": i.unite,
            "date_calcul": i.date_calcul,
            "id_rapport": i.id_rapport
        }
        for i in query.all()
    ]


@router.get("/compare")
def compare_reports(
    rapport1: int,
    rapport2: int,
    db: Session = Depends(get_db)
):
    r1 = db.get(RapportStatistique, rapport1)
    r2 = db.get(RapportStatistique, rapport2)

    if not r1 or not r2:
        raise HTTPException(404, "Rapport introuvable")

    if r1.domaine != r2.domaine:
        raise HTTPException(400, "Domaines differents")

    valeurs1 = {i.nom: i.valeur for i in r1.indicateurs}
    valeurs2 = {i.nom: i.valeur for i in r2.indicateurs}

    comparaison = []

    for nom in valeurs1:
        if nom in valeurs2:
            ancienne = valeurs1[nom]
            nouvelle = valeurs2[nom]
            difference = nouvelle - ancienne

            comparaison.append({
                "indicateur": nom,
                "ancienne_valeur": ancienne,
                "nouvelle_valeur": nouvelle,
                "difference": round(difference, 2),
                "variation_pourcentage": (
                    round(difference / ancienne * 100, 2)
                    if ancienne != 0 else None
                )
            })

    return {
        "domaine": r1.domaine,
        "rapport1": rapport1,
        "rapport2": rapport2,
        "comparaison": comparaison
    }


@router.get("/reports/{id_rapport}/pdf")
def export_pdf(
    id_rapport: int,
    db: Session = Depends(get_db)
):
    rapport = db.get(RapportStatistique, id_rapport)

    if not rapport:
        raise HTTPException(404, "Rapport introuvable")

    buffer = BytesIO()
    document = SimpleDocTemplate(buffer)
    styles = getSampleStyleSheet()

    elements = [
        Paragraph("EduConnect - Smart Analytics", styles["Title"]),
        Spacer(1, 20),
        Paragraph(escape(rapport.titre), styles["Heading1"]),
        Paragraph(
            f"Domaine : {escape(rapport.domaine)}",
            styles["Normal"]
        ),
        Paragraph(
            f"Date : {rapport.date_generation}",
            styles["Normal"]
        ),
        Spacer(1, 20),
        Paragraph("Statistiques", styles["Heading2"])
    ]

    for nom, valeur in rapport.donnees.items():
        elements.append(
            Paragraph(
                escape(f"{nom} : {valeur}"),
                styles["Normal"]
            )
        )
        elements.append(Spacer(1, 8))

    document.build(elements)
    buffer.seek(0)

    return StreamingResponse(
        buffer,
        media_type="application/pdf",
        headers={
            "Content-Disposition":
                f"attachment; filename=rapport_{id_rapport}.pdf"
        }
    )