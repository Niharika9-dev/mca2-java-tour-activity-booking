/** `ng serve` — live Spring Boot backend on localhost:8080. */
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api/v1',
  useMockApi: false,
  /** Seeded demo accounts from database/seed_data.sql (traveler@j11.in, operator@j11.in, admin@j11.in). */
  demoLogin: { enabled: true, password: 'password123' }
};
