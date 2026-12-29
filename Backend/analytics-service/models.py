from sqlalchemy import (
    Column,
    Integer,
    String,
    Float,
    DateTime,
    ForeignKey,
    JSON,
    func
)

from sqlalchemy.orm import relationship
from database import Base


# ==========================================
# RAPPORTS STATISTIQUES
# ==========================================

class RapportStatistique(Base):

    __tablename__ = "rapports_statistiques"

    id_rapport = Column(Integer, primary_key=True, index=True)

    titre = Column(String(200), nullable=False)

    domaine = Column(String(100), nullable=False)

    date_generation = Column(
        DateTime(timezone=True),
        server_default=func.now()
    )

    donnees = Column(JSON, nullable=False)

    indicateurs = relationship(
        "IndicateurPerformance",
        back_populates="rapport"
    )


# ==========================================
# INDICATEURS DE PERFORMANCE
# ==========================================

class IndicateurPerformance(Base):

    __tablename__ = "indicateurs_performance"

    id_indicateur = Column(Integer, primary_key=True, index=True)

    nom = Column(String(200), nullable=False)

    domaine = Column(String(100), nullable=False)

    valeur = Column(Float, nullable=False)

    unite = Column(String(50))

    date_calcul = Column(
        DateTime(timezone=True),
        server_default=func.now()
    )

    id_rapport = Column(
        Integer,
        ForeignKey("rapports_statistiques.id_rapport")
    )

    rapport = relationship(
        "RapportStatistique",
        back_populates="indicateurs"
    )


# ==========================================
# EVENEMENTS RABBITMQ
# ==========================================

class EvenementRecu(Base):

    __tablename__ = "evenements_recus"

    event_id = Column(String(100), primary_key=True)

    event_type = Column(String(100), nullable=False)

    routing_key = Column(String(100), nullable=False)

    donnees = Column(JSON, nullable=False)

    date_reception = Column(
        DateTime(timezone=True),
        server_default=func.now(),
        nullable=False
    )