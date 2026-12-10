import { describe, expect, it } from 'vitest';

import { getProviderProfileStatus } from './providerProfileStatus';

describe('getProviderProfileStatus', () => {
  it('explains that a pending profile is waiting for verification', () => {
    expect(getProviderProfileStatus({ verificationStatus: 'PENDING' })).toMatchObject({
      label: 'Pending review',
      tone: 'pending'
    });
  });

  it('shows a verified and available profile', () => {
    expect(getProviderProfileStatus({ verificationStatus: 'VERIFIED', available: true })).toMatchObject({
      label: 'Verified and available',
      tone: 'verified'
    });
  });

  it('distinguishes verified profiles that are unavailable', () => {
    expect(getProviderProfileStatus({ verificationStatus: 'VERIFIED', available: false })).toMatchObject({
      label: 'Verified, not available',
      tone: 'verified'
    });
  });

  it('explains when verification needs attention', () => {
    expect(getProviderProfileStatus({ verificationStatus: 'REJECTED' })).toMatchObject({
      label: 'Verification needs attention',
      tone: 'rejected'
    });
  });

  it('uses a safe fallback for missing or unknown status values', () => {
    expect(getProviderProfileStatus(null)).toMatchObject({ label: 'Status unavailable', tone: 'neutral' });
    expect(getProviderProfileStatus({ verificationStatus: 'UNKNOWN' })).toMatchObject({
      label: 'Status unavailable',
      tone: 'neutral'
    });
  });
});
