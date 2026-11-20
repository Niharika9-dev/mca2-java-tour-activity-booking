import { ApplicationConfig, Provider } from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';
import { environment } from '../environments/environment';
import { jwtInterceptor } from './core/services/jwt.interceptor';
import { TourBookingService } from './core/services/tour-booking.service';
import { OperatorAdminService } from './core/services/operator-admin.service';
import { MockTourBookingService } from './core/services/tour-booking.mock.service';
import { MockOperatorAdminService } from './core/services/operator-admin.mock.service';

/**
 * environment.useMockApi = true (`ng serve -c mock`) swaps the live HTTP services for the
 * in-memory mocks; components keep injecting TourBookingService / OperatorAdminService.
 */
const mockApiProviders: Provider[] = environment.useMockApi
  ? [
      MockTourBookingService,
      { provide: TourBookingService, useExisting: MockTourBookingService },
      MockOperatorAdminService,
      { provide: OperatorAdminService, useExisting: MockOperatorAdminService }
    ]
  : [];

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes, withComponentInputBinding(), withInMemoryScrolling({ scrollPositionRestoration: 'top' })),
    provideHttpClient(withInterceptors([jwtInterceptor])),
    ...mockApiProviders
  ]
};
