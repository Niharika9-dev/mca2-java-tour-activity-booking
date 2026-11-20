/**
 * Production build (`ng build`). Replaced by environment.development.ts for `ng serve`
 * and by environment.mock.ts for `ng serve -c mock` (see angular.json fileReplacements).
 */
export const environment = {
  production: true,
  /** Spring Boot REST API base (CORS allows http://localhost:4200). */
  apiUrl: 'http://localhost:8080/api/v1',
  /** true = in-memory mock services (offline demo); false = live Spring Boot backend. */
  useMockApi: false,
  /** One-click demo sign-in with the seeded accounts (never enabled in production). */
  demoLogin: { enabled: false, password: '' }
};
