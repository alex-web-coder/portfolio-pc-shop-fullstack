import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { HttpInterceptorFn, provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';

import { routes } from './app.routes';
import { mockApiInterceptor } from './interceptors/mock-api.interceptor';

// Temporary while the backend is built step by step: the catalog already comes
// from the real API, orders stay on the mock until POST /api/orders exists.
const ordersOnlyMockInterceptor: HttpInterceptorFn = (req, next) =>
  req.url === '/api/orders' ? mockApiInterceptor(req, next) : next(req);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors([ordersOnlyMockInterceptor])),
    provideAnimationsAsync(),
  ]
};
