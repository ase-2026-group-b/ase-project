import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Auth } from './auth';

/** lets only logged in users open a page, everybody else is sent to the login page. */
export const authGuard: CanActivateFn = () => {
  if (inject(Auth).isLoggedIn()) {
    return true;
  }
  return inject(Router).createUrlTree(['/login']);
};
