/** `ng serve -c mock` — fully offline demo with in-memory mock services. */
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api/v1',
  useMockApi: true,
  demoLogin: { enabled: true, password: 'password123' }
};
