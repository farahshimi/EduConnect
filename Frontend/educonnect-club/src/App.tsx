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
  const [notice, setNotice] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [navOpen, setNavOpen] = useState(false)
  const apiBaseUrl = import.meta.env.VITE_API_URL ?? 'http://localhost:8090'
  const username = keycloak.tokenParsed?.preferred_username ?? 'Visiteur'

  useEffect(() => {
    const controller = new AbortController()

    axios.get<Club[]>(`${apiBaseUrl}/club-service/api/clubs`, {
      signal: controller.signal,
    })
      .then((response) => setClubs(response.data))
      .catch((requestError: unknown) => {
        if (!axios.isCancel(requestError)) {
          setError('Impossible de charger les clubs. Réessayez plus tard.')
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false)
        }
      })

    return () => controller.abort()
  }, [apiBaseUrl])

  const joinClub = async (clubId: number) => {
    if (!keycloak.authenticated) {
      await keycloak.login()
      return
    }

    const studentId = keycloak.tokenParsed?.studentId
    if (!studentId) {
      setError('Votre compte Keycloak ne contient aucun identifiant étudiant.')
      return
    }

    try {
      await axios.post(
        `${apiBaseUrl}/club-service/api/adhesions`,
        { clubId, etudiantId: studentId },
        { headers: { Authorization: `Bearer ${keycloak.token}` } },
      )
      setError('')
      setNotice('Votre demande d’adhésion a été envoyée.')
    } catch {
      setError('Votre demande d’adhésion n’a pas pu être envoyée.')
    }
  }

  return (
    <div className={`app-shell${navOpen ? ' nav-open' : ''}`}>
      <aside className="sidebar">
        <a className="brand" href="#clubs" onClick={() => setNavOpen(false)}>
          <span className="brand-mark">EC</span>
          <span className="brand-text">
            <strong>EduConnect</strong>
            <small>Campus universitaire</small>
          </span>
        </a>

        <nav className="nav" aria-label="Navigation principale">
          <a
            className="nav-link active"
            href="#clubs"
            onClick={() => setNavOpen(false)}
          >
            <span className="nav-icon" aria-hidden="true">◈</span>
            <span>Clubs universitaires</span>
          </a>
        </nav>

        <div className="sidebar-foot">
          <span className="sidebar-label">Session</span>
          <span className="sidebar-value">{username}</span>
          <span className="sidebar-role">
            {keycloak.authenticated ? 'Membre EduConnect' : 'Visiteur'}
          </span>
        </div>
      </aside>

      <button
        className="backdrop"
        type="button"
        aria-label="Fermer le menu"
        onClick={() => setNavOpen(false)}
      />

      <div className="main">
        <header className="topbar">
          <button
            className="menu-btn"
            type="button"
            aria-label="Ouvrir le menu"
            aria-expanded={navOpen}
            onClick={() => setNavOpen((open) => !open)}
          >
            ☰
          </button>

          <div className="topbar-title">
            <strong>EduConnect</strong>
            <span>Examens, stages et services étudiants</span>
          </div>

          <div className="user">
            <span className="avatar" aria-hidden="true">
              {username.slice(0, 2).toUpperCase()}
            </span>
            <div className="user-text">
              <strong>{username}</strong>
              <small>{keycloak.authenticated ? 'Membre EduConnect' : 'Visiteur'}</small>
            </div>
            {keycloak.authenticated ? (
              <button
                className="btn btn-ghost btn-sm"
                type="button"
                onClick={() => keycloak.logout()}
              >
                Déconnexion
              </button>
            ) : (
              <button
                className="btn btn-primary btn-sm"
                type="button"
                onClick={() => keycloak.login()}
              >
                Connexion
              </button>
            )}
          </div>
        </header>

        <main className="content">
          <section className="page" id="clubs">
            <div className="page-header">
              <div>
                <h1>Clubs universitaires</h1>
                <p>Découvrez les clubs du campus et faites une demande d’adhésion.</p>
              </div>
            </div>

            {error && <p className="alert alert-error" role="alert">{error}</p>}
            {notice && (
              <p className="alert alert-success" role="status">{notice}</p>
            )}

            {isLoading ? (
              <div className="loading-block" role="status">
                <span className="spinner" aria-hidden="true" />
                <span>Chargement des clubs…</span>
              </div>
            ) : clubs.length === 0 && error ? null : clubs.length === 0 ? (
              <div className="card empty">
                <strong>Aucun club disponible</strong>
                <span>Les clubs apparaîtront ici lorsqu’ils seront publiés.</span>
              </div>
            ) : (
              <div className="club-grid" aria-live="polite">
                {clubs.map((club) => (
                  <article className="club-card" key={club.idClub}>
                    <span className="badge badge-primary">{club.categorie}</span>
                    <h2>{club.nom}</h2>
                    <p className="club-description">{club.description}</p>
                    <footer>
                      <span className={`badge ${club.statut === 'ACTIF' ? 'badge-success' : 'badge-danger'}`}>
                        {club.statut === 'ACTIF' ? 'Actif' : 'Inactif'}
                      </span>
                      <button
                        className="btn btn-primary btn-sm"
                        type="button"
                        disabled={club.statut !== 'ACTIF'}
                        onClick={() => joinClub(club.idClub)}
                      >
                        Demander à rejoindre
                      </button>
                    </footer>
                  </article>
                ))}
              </div>
            )}
          </section>
        </main>
      </div>
    </div>
  )
}

export default App
