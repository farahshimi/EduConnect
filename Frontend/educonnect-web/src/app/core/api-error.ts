import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from './models';

/**
 * Transforme une erreur HTTP du MS3 en message lisible par l'utilisateur.
 * Le backend renvoie un format uniforme { code, message, details }.
 */
export function messageErreur(error: unknown, fallback = 'Une erreur est survenue.'): string {
  if (error instanceof HttpErrorResponse) {
    const apiError = error.error as ApiError | string | null;
    if (apiError && typeof apiError === 'object') {
      if (apiError.message) {
        const champs = apiError.details?.['champs'];
        if (champs && typeof champs === 'object') {
          const details = Object.values(champs as Record<string, string>).join(' ');
          return `${apiError.message} ${details}`.trim();
        }
        return apiError.message;
      }
    }
    if (error.status === 0) {
      return "Le service demandé est injoignable. Vérifiez que l'API Gateway et les microservices sont démarrés.";
    }
    if (error.status === 401) {
      return 'Session expirée ou jeton invalide. Reconnectez-vous.';
    }
    if (error.status === 403) {
      return "Vous n'avez pas les droits nécessaires pour cette opération.";
    }
    if (typeof apiError === 'string' && apiError.trim()) {
      return apiError;
    }
    return error.message || fallback;
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return fallback;
}
