import { environment } from '../../environments/environment';

/** Regression test for the hardcoded-URL bug: the API base must be a
 *  relative path in every environment, so the Nginx reverse proxy works. */
describe('API configuration', () => {
  it('uses a relative /api base (no hardcoded host or port)', () => {
    expect(environment.apiBaseUrl).toBe('/api');
    expect(environment.apiBaseUrl).not.toContain('localhost');
    expect(environment.apiBaseUrl).not.toContain('8080');
  });
});
