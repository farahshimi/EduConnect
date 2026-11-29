export type AuthMode = 'dev' | 'keycloak';

export const environment = {
  production: false,
  apiBaseUrl: 'http://localhost:8083',
  authMode: 'dev' as AuthMode,
  keycloak: {
    url: 'http://localhost:8180',
    realm: 'educonnect',
    clientId: 'educonnect-web'
  }
};
