import { createRoot } from 'react-dom/client'
import Keycloak from 'keycloak-js'
import './index.css'
import App from './App.tsx'

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM ?? 'educonnect',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? 'educonnect-frontend',
})

keycloak
  .init({ onLoad: 'check-sso', pkceMethod: 'S256' })
  .catch((error) => console.error('Keycloak initialization failed', error))
  .finally(() => {
    createRoot(document.getElementById('root')!).render(<App keycloak={keycloak} />)
  })
