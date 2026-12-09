import { describe, expect, it } from 'vitest';
import { buildProviderProfilePayload, providerRegistrationPath } from './providerOnboarding';

describe('provider onboarding helpers', () => {
  it('uses the dedicated endpoint for provider accounts', () => {
    expect(providerRegistrationPath('PROVIDER')).toBe('/api/auth/register/provider');
  });

  it('keeps ordinary registration on the customer endpoint', () => {
    expect(providerRegistrationPath('CUSTOMER')).toBe('/api/auth/register');
    expect(providerRegistrationPath('anything-else')).toBe('/api/auth/register');
  });

  it('converts profile fields and deduplicates selected category IDs', () => {
    expect(buildProviderProfilePayload({ bio: 'Repairs', experienceYears: '4', serviceArea: ' Guntur ', hourlyRate: '350.50' }, ['2', '4', '2']))
      .toEqual({ bio: 'Repairs', experienceYears: 4, serviceArea: 'Guntur', hourlyRate: 350.5, categoryIds: [2, 4] });
  });
});
