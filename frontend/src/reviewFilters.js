export function filterReviews(reviews, ratingFilter = 'ALL', searchTerm = '') {
  const query = String(searchTerm ?? '').trim().toLowerCase();
  return (reviews || []).filter(review => {
    const matchesRating = ratingFilter === 'ALL' || String(review.rating) === String(ratingFilter);
    const searchable = [review.customerName, review.comment];
    const matchesSearch = !query || searchable.some(value =>
      String(value ?? '').toLowerCase().includes(query)
    );
    return matchesRating && matchesSearch;
  });
}
