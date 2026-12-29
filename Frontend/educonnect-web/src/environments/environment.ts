export type AuthMode = 'dev' | 'keycloak';

export const environment = {
  production: false,
  apiBaseUrl: 'http://localhost:8083',
  gatewayBaseUrl: 'http://localhost:8090',

  internshipApiBaseUrl: 'http://localhost:8090/internship-service',

  authMode: 'keycloak' as AuthMode,
  keycloak: {
    url: 'http://localhost:8180',
    realm: 'educonnect',
    clientId: 'educonnect-web'
  }
};
