export function filterProviders(providers, categories, categoryId, searchTerm = '', priceRange = {}) {
  const selectedCategory = categories.find(category => String(category.id) === String(categoryId));
  const normalizedSearch = String(searchTerm ?? '').trim().toLowerCase();
  const minRate = priceRange.minRate === '' || priceRange.minRate == null ? null : Number(priceRange.minRate);
  const maxRate = priceRange.maxRate === '' || priceRange.maxRate == null ? null : Number(priceRange.maxRate);

  return (providers || []).filter(provider => {
    const providerCategories = Array.isArray(provider.categories) ? provider.categories : [];
    const matchesCategory = !categoryId || providerCategories.includes(selectedCategory?.name);
    const searchableFields = [provider.fullName, provider.serviceArea, provider.bio];
    const matchesSearch = !normalizedSearch || searchableFields.some(value =>
      String(value ?? '').toLowerCase().includes(normalizedSearch)
    );
    const hourlyRate = provider.hourlyRate === '' || provider.hourlyRate == null ? null : Number(provider.hourlyRate);
    const hasValidRate = hourlyRate !== null && Number.isFinite(hourlyRate);
    const matchesMinimum = minRate === null || (Number.isFinite(minRate) && hasValidRate && hourlyRate >= minRate);
    const matchesMaximum = maxRate === null || (Number.isFinite(maxRate) && hasValidRate && hourlyRate <= maxRate);
    return matchesCategory && matchesSearch && matchesMinimum && matchesMaximum;
  });
}


export function sortProviders(providers, ratingSummaries = {}, sortBy = 'recommended') {
  const indexed = (providers || []).map((provider, index) => ({ provider, index }));
  const numericValue = value => value === null || value === undefined || value === ''
    ? null
    : Number.isFinite(Number(value)) ? Number(value) : null;

  indexed.sort((left, right) => {
    const a = left.provider;
    const b = right.provider;

    if (sortBy === 'rating') {
      const ratingA = numericValue(ratingSummaries[a.id]?.averageRating);
      const ratingB = numericValue(ratingSummaries[b.id]?.averageRating);
      if (ratingA === null && ratingB !== null) return 1;
      if (ratingB === null && ratingA !== null) return -1;
      if (ratingA !== null && ratingB !== null && ratingA !== ratingB) return ratingB - ratingA;

      const countA = numericValue(ratingSummaries[a.id]?.reviewCount) ?? 0;
      const countB = numericValue(ratingSummaries[b.id]?.reviewCount) ?? 0;
      if (countA !== countB) return countB - countA;
    }

    if (sortBy === 'price-low' || sortBy === 'price-high') {
      const priceA = numericValue(a.hourlyRate);
      const priceB = numericValue(b.hourlyRate);
      if (priceA === null && priceB !== null) return 1;
      if (priceB === null && priceA !== null) return -1;
      if (priceA !== null && priceB !== null && priceA !== priceB) {
        return sortBy === 'price-low' ? priceA - priceB : priceB - priceA;
      }
    }

    return left.index - right.index;
  });

  return indexed.map(entry => entry.provider);
}
