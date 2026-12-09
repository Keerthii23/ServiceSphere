export function providerRegistrationPath(accountType) {
  return accountType === 'PROVIDER' ? '/api/auth/register/provider' : '/api/auth/register';
}

export function buildProviderProfilePayload(profile, categoryIds) {
  return {
    bio: profile.bio,
    experienceYears: Number(profile.experienceYears),
    serviceArea: profile.serviceArea.trim(),
    hourlyRate: Number(profile.hourlyRate),
    categoryIds: [...new Set(categoryIds.map(Number))]
  };
}
