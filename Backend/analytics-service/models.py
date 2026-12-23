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


class RapportStatistique(Base):

    __tablename__ = "rapports_statistiques"

    id_rapport = Column(
        Integer,
        primary_key=True,
        index=True
    )

    titre = Column(String(200), nullable=False)
    domaine = Column(String(100), nullable=False)

    date_generation = Column(
        DateTime(timezone=True),
        server_default=func.now(),
        nullable=False
    )

    donnees = Column(JSON, nullable=False)

    indicateurs = relationship(
        "IndicateurPerformance",
        back_populates="rapport",
        cascade="all, delete-orphan"
    )


class IndicateurPerformance(Base):

    __tablename__ = "indicateurs_performance"

    id_indicateur = Column(
        Integer,
        primary_key=True,
        index=True
    )

    nom = Column(String(200), nullable=False)
    domaine = Column(String(100), nullable=False)
    valeur = Column(Float, nullable=False)
    unite = Column(String(50))

    date_calcul = Column(
        DateTime(timezone=True),
        server_default=func.now(),
        nullable=False
    )

    id_rapport = Column(
        Integer,
        ForeignKey("rapports_statistiques.id_rapport"),
        nullable=False
    )

    rapport = relationship(
        "RapportStatistique",
        back_populates="indicateurs"
    )