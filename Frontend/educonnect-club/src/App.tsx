import { useEffect, useState } from 'react'
import axios from 'axios'
import type Keycloak from 'keycloak-js'
import './App.css'

type Club = {
  idClub: number
  nom: string
  description: string
  categorie: string
  statut: 'ACTIF' | 'INACTIF'
}

type Props = {
  keycloak: Keycloak
}

function App({ keycloak }: Props) {
  const [clubs, setClubs] = useState<Club[]>([])
  const [error, setError] = useState('')
  const apiBaseUrl = import.meta.env.VITE_API_URL ?? 'http://localhost:8090'

  useEffect(() => {
    axios.get<Club[]>(`${apiBaseUrl}/club-service/api/clubs`)
      .then((response) => setClubs(response.data))
      .catch(() => setError('Impossible de charger les clubs'))
  }, [apiBaseUrl])

  const joinClub = async (clubId: number) => {
    if (!keycloak.authenticated) {
      await keycloak.login()
      return
    }

    const studentId = keycloak.tokenParsed?.studentId
    if (!studentId) {
      setError('Votre compte Keycloak ne contient aucun studentId')
      return
    }

    try {
      await axios.post(
        `${apiBaseUrl}/club-service/api/adhesions`,
        { clubId, etudiantId: studentId },
        { headers: { Authorization: `Bearer ${keycloak.token}` } },
      )
      setError('')
      window.alert('Demande d\'adhesion envoyee')
    } catch {
      setError('L\'adhesion n\'a pas pu etre envoyee')
    }
  }

  return (
    <main className="app">
      <header>
        <div>
          <p className="eyebrow">EduConnect</p>
          <h1>Clubs universitaires</h1>
        </div>
        {keycloak.authenticated ? (
          <button type="button" onClick={() => keycloak.logout()}>
            Se deconnecter
          </button>
        ) : (
          <button type="button" onClick={() => keycloak.login()}>
            Se connecter
          </button>
        )}
      </header>

      {error && <p className="error">{error}</p>}

      <section className="club-grid" aria-live="polite">
        {clubs.map((club) => (
          <article className="club-card" key={club.idClub}>
            <span>{club.categorie}</span>
            <h2>{club.nom}</h2>
            <p>{club.description}</p>
            <footer>
              <b className={club.statut === 'ACTIF' ? 'active' : 'inactive'}>
                {club.statut}
              </b>
              <button
                type="button"
                disabled={club.statut !== 'ACTIF'}
                onClick={() => joinClub(club.idClub)}
              >
                Demander a rejoindre
              </button>
            </footer>
          </article>
        ))}
      </section>
    </main>
  )
}

export default App
