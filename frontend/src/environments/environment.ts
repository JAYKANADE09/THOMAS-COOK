export const environment = {
  production: false,
  // Relative base: same in dev and prod. Dev proxy (proxy.conf.json) and
  // prod Nginx both forward /api to the backend, so this never changes.
  apiBaseUrl: '/api'
};
