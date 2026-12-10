export function filterProviders(providers, categories, categoryId, searchTerm = '') {
  const selectedCategory = categories.find(category => String(category.id) === String(categoryId));
  const normalizedSearch = String(searchTerm ?? '').trim().toLowerCase();

  return (providers || []).filter(provider => {
    const providerCategories = Array.isArray(provider.categories) ? provider.categories : [];
    const matchesCategory = !categoryId || providerCategories.includes(selectedCategory?.name);
    const searchableFields = [provider.fullName, provider.serviceArea, provider.bio];
    const matchesSearch = !normalizedSearch || searchableFields.some(value =>
      String(value ?? '').toLowerCase().includes(normalizedSearch)
    );
    return matchesCategory && matchesSearch;
  });
}
