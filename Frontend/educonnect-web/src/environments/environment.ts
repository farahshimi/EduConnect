export type AuthMode = 'dev' | 'keycloak';

import { urls } from './urls';

export const environment = {
  production: false,
  clubsUrl: urls.REACT_URL,
  apiBaseUrl: urls.GATEWAY_PUBLIC_URL + '/exam-service',
  gatewayBaseUrl: urls.GATEWAY_PUBLIC_URL,

  internshipApiBaseUrl: urls.GATEWAY_PUBLIC_URL + '/internship-service',

  authMode: 'keycloak' as AuthMode,
  keycloak: {
    url: urls.KEYCLOAK_PUBLIC_URL,
    realm: 'educonnect',
    clientId: 'educonnect-web'
  }
};
