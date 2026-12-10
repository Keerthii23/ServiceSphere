const STATUS_DETAILS = {
  PENDING: {
    label: 'Pending review',
    tone: 'pending',
    description: 'Your profile has been submitted and is awaiting verification. It will not appear in customer discovery until it is approved.'
  },
  VERIFIED: {
    label: 'Verified and available',
    tone: 'verified',
    description: 'Your profile is verified and available to customers in the marketplace.'
  },
  REJECTED: {
    label: 'Verification needs attention',
    tone: 'rejected',
    description: 'Your profile was not approved. Contact the platform administrator for next steps.'
  }
};

export function getProviderProfileStatus(profile) {
  const status = String(profile?.verificationStatus || '').toUpperCase();
  if (status === 'VERIFIED' && profile?.available === false) {
    return {
      label: 'Verified, not available',
      tone: 'verified',
      description: 'Your profile is verified, but customers cannot request your services while it is marked unavailable.'
    };
  }
  return STATUS_DETAILS[status] || {
    label: 'Status unavailable',
    tone: 'neutral',
    description: 'Your profile status could not be determined. Please refresh or contact the platform administrator.'
  };
}
