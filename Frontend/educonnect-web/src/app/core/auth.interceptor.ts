import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const token = auth.token();

  if (
    token &&
    (request.url.startsWith(environment.apiBaseUrl) ||
      request.url.startsWith(environment.gatewayBaseUrl))
  ) {
    return next(
      request.clone({
        setHeaders: { Authorization: `Bearer ${token}` }
      })
    );
  }
  return next(request);
};
