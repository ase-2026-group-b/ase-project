import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Auth } from './auth';

/** adds the access token of the logged in user to every API request. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = inject(Auth).getToken();
  if (token === null) {
    return next(request);
  }

  const authorizedRequest = request.clone({
    setHeaders: { Authorization: `Bearer ${token}` },
  });
  return next(authorizedRequest);
};
