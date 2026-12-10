import { useEffect, useMemo, useState } from 'react';

import { api } from './api';
import CustomerProfileManager from './CustomerProfileManager';
import AdminCategoryManager from './AdminCategoryManager';
import { buildProviderProfilePayload, providerRegistrationPath } from './providerOnboarding';
import { getProviderProfileStatus } from './providerProfileStatus';
import { filterProviders, sortProviders } from './providerDiscovery';
import { filterBookings } from './bookingFilters';
import { getBookingDateTimeMinimum } from './bookingDates';
import { buildBookingsCsv } from './bookingExport';
import { filterReviews } from './reviewFilters';

const readSession = () => {
  try { return JSON.parse(localStorage.getItem('servicesphere.session') || 'null'); }
  catch { return null; }
};

function App() {
  const [session, setSession] = useState(readSession);
  const [mode, setMode] = useState('login');
  const [accountType, setAccountType] = useState('CUSTOMER');
  const [providerProfile, setProviderProfile] = useState(null);
  const [profileChecked, setProfileChecked] = useState(false);
  const [editingProfile, setEditingProfile] = useState(false);
  const [profileForm, setProfileForm] = useState({ bio: '', experienceYears: '0', serviceArea: '', hourlyRate: '' });
  const [profileCategories, setProfileCategories] = useState([]);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [categories, setCategories] = useState([]);
  const [providers, setProviders] = useState([]);
  const [providerRatingSummaries, setProviderRatingSummaries] = useState({});
  const [bookings, setBookings] = useState([]);
  const [bookingStatusFilter, setBookingStatusFilter] = useState('ALL');
  const [bookingSearch, setBookingSearch] = useState('');
  const [bookingDateFilter, setBookingDateFilter] = useState('ALL');
  const [reviewedBookingIds, setReviewedBookingIds] = useState([]);
  const [selectedReviewBooking, setSelectedReviewBooking] = useState(null);
  const [reviewRating, setReviewRating] = useState('5');
  const [reviewComment, setReviewComment] = useState('');
  const [reviewProvider, setReviewProvider] = useState(null);
  const [providerReviews, setProviderReviews] = useState([]);
  const [reviewSearch, setReviewSearch] = useState('');
  const [reviewRatingFilter, setReviewRatingFilter] = useState('ALL');
  const [pendingProviders, setPendingProviders] = useState([]);
  const [selectedProvider, setSelectedProvider] = useState(null);
  const [selectedRescheduleBooking, setSelectedRescheduleBooking] = useState(null);
  const [rescheduleAt, setRescheduleAt] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [providerSearch, setProviderSearch] = useState('');
  const [providerMinRate, setProviderMinRate] = useState('');
  const [providerMaxRate, setProviderMaxRate] = useState('');
  const [providerSort, setProviderSort] = useState('recommended');
  const [scheduledAt, setScheduledAt] = useState('');
  const [address, setAddress] = useState('');
  const [description, setDescription] = useState('');
  const [activeTab, setActiveTab] = useState('discover');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');

  const isProvider = session?.role === 'PROVIDER';
  const isAdmin = session?.role === 'ADMIN';
  const providerProfileStatus = getProviderProfileStatus(providerProfile);
  const visibleBookings = useMemo(
    () => filterBookings(bookings, bookingStatusFilter, bookingSearch, bookingDateFilter),
    [bookings, bookingStatusFilter, bookingSearch, bookingDateFilter]
  );
  const filteredProviderReviews = useMemo(
    () => filterReviews(providerReviews, reviewRatingFilter, reviewSearch),
    [providerReviews, reviewRatingFilter, reviewSearch]
  );
  const matchingProviders = useMemo(
    () => filterProviders(providers, categories, categoryId, providerSearch, { minRate: providerMinRate, maxRate: providerMaxRate }),
    [providers, categories, categoryId, providerSearch, providerMinRate, providerMaxRate]
  );
  const displayedProviders = useMemo(
    () => sortProviders(matchingProviders, providerRatingSummaries, providerSort),
    [matchingProviders, providerRatingSummaries, providerSort]
  );

  function exportBookingHistory() {
    const csv = buildBookingsCsv(visibleBookings);
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'servicesphere-booking-history.csv';
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    setNotice(`Exported ${visibleBookings.length} booking(s) to CSV.`);
  }

  function saveSession(next) {
    localStorage.setItem('servicesphere.session', JSON.stringify(next));
    setSession(next);
  }
  function logout() {
    localStorage.removeItem('servicesphere.session');
    setSession(null);
    setProviderProfile(null); setProfileChecked(false); setEditingProfile(false);
    setProfileCategories([]); setCategories([]); setProviders([]); setProviderRatingSummaries({});
    setBookings([]); setBookingStatusFilter('ALL'); setBookingSearch(''); setReviewedBookingIds([]); setSelectedReviewBooking(null);
    setReviewProvider(null); setProviderReviews([]); setPendingProviders([]);
    setSelectedProvider(null); setSelectedRescheduleBooking(null); setRescheduleAt(''); setCategoryId(''); setScheduledAt(''); setAddress(''); setDescription('');
    setNotice('You have signed out.'); setError('');
  }

  async function loadMarketplace(token, signal) {
    const [categoryData, providerData, ratingData] = await Promise.all([
      api('/api/categories', { token, signal }),
      api('/api/providers/available', { token, signal }),
      api('/api/reviews/provider-summaries', { token, signal })
    ]);
    if (signal?.aborted) return;
    setCategories(categoryData || []);
    setProviders(providerData || []);
    setProviderRatingSummaries(Object.fromEntries(
      (ratingData || []).map(summary => [summary.providerId, summary])
    ));
  }
  async function loadPendingProviders(token, signal) {
    try {
      const pending = await api('/api/admin/providers/pending', { token, signal });
      if (!signal?.aborted) setPendingProviders(pending || []);
    } catch (e) {
      if (!signal?.aborted) setError(e.message);
    }
  }

  async function loadReviewedBookingIds(token, signal) {
    try {
      const reviewedIds = await api('/api/bookings/reviewed', { token, signal });
      if (!signal?.aborted) setReviewedBookingIds(reviewedIds || []);
    } catch (e) {
      if (!signal?.aborted) setError(e.message);
    }
  }

  async function loadBookings(token, role = session?.role, signal) {
    const endpoint = role === 'PROVIDER' ? '/api/bookings/provider' : '/api/bookings/my';
    const bookingData = await api(endpoint, { token, signal });
    if (!signal?.aborted) setBookings(bookingData || []);
  }

  useEffect(() => {
    if (!session?.token) return;
    let cancelled = false;
    const controller = new AbortController();
    const signal = controller.signal;
    const tasks = [loadMarketplace(session.token, signal)];
    if (session.role === 'ADMIN') {
      setActiveTab('reviews');
      tasks.push(loadPendingProviders(session.token, signal));
    } else {
      tasks.push(loadBookings(session.token, session.role, signal));
    }
    if (session.role === 'CUSTOMER') {
      tasks.push(loadReviewedBookingIds(session.token, signal));
    }
    if (session.role === 'PROVIDER') {
      tasks.push(api('/api/providers/me', { token: session.token, signal })
        .then(profile => { if (!cancelled) setProviderProfile(profile); })
        .catch(e => {
          if (cancelled) return;
          if (e.status === 404) setProviderProfile(null);
          else setError(e.message);
        })
        .finally(() => { if (!cancelled) setProfileChecked(true); }));
    } else {
      setProfileChecked(true);
    }
    Promise.all(tasks).catch(e => { if (!signal.aborted) setError(e.message); });
    return () => { cancelled = true; controller.abort(); };
  }, [session?.token, session?.role]);

  async function submitAuth(event) {
    event.preventDefault(); setBusy(true); setError(''); setNotice('');
    try {
      const payload = mode === 'register' ? { fullName, email, password } : { email, password };
      const endpoint = mode === 'register' ? providerRegistrationPath(accountType) : '/api/auth/login';
      const result = await api(endpoint, {
        method: 'POST', body: JSON.stringify(payload)
      });
      if (mode === 'register') {
        setMode('login'); setNotice(accountType === 'PROVIDER'
          ? 'Provider account created. Sign in to complete your professional profile.'
          : 'Account created. Sign in to explore available services.');
      } else {
        saveSession({ token: result.token, fullName: result.fullName, email: result.email, role: result.role });
      }
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  function startEditingProviderProfile() {
    setProfileForm({
      bio: providerProfile.bio || '',
      experienceYears: String(providerProfile.experienceYears ?? 0),
      serviceArea: providerProfile.serviceArea || '',
      hourlyRate: String(providerProfile.hourlyRate ?? '')
    });
    setProfileCategories(categories
      .filter(category => (providerProfile.categories || []).includes(category.name))
      .map(category => String(category.id)));
    setEditingProfile(true);
    setError('');
    setNotice('');
  }

  async function saveProviderProfile(event) {
    event.preventDefault(); setBusy(true); setError(''); setNotice('');
    const isEditing = Boolean(providerProfile);
    try {
      const profile = await api(isEditing ? '/api/providers/me/profile' : '/api/providers/profile', {
        token: session.token,
        method: isEditing ? 'PUT' : 'POST',
        body: JSON.stringify(buildProviderProfilePayload(profileForm, profileCategories))
      });
      setProviderProfile(profile);
      setEditingProfile(false);
      setNotice(isEditing
        ? 'Your profile was updated and sent for verification. It is hidden from customers until approved.'
        : 'Your professional profile was submitted. It will remain unavailable until it is verified.');
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function updateProviderVerification(providerId, verificationStatus) {
    setBusy(true); setError(''); setNotice('');
    try {
      const updated = await api(`/api/admin/providers/${providerId}/verification`, {
        token: session.token,
        method: 'PATCH',
        body: JSON.stringify({ verificationStatus })
      });
      setPendingProviders(current => current.filter(provider => provider.id !== providerId));
      setNotice(`${updated.fullName}'s profile was ${verificationStatus.toLowerCase()}.`);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function updateProviderAvailability(available) {
    setBusy(true); setError(''); setNotice('');
    try {
      const profile = await api('/api/providers/me/availability', {
        token: session.token,
        method: 'PATCH',
        body: JSON.stringify({ available })
      });
      setProviderProfile(profile);
      setNotice(available ? 'Your profile is now available to customers.' : 'Your profile is no longer accepting new requests.');
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function createBooking(event) {
    event.preventDefault();
    if (!selectedProvider) return;
    setBusy(true); setError(''); setNotice('');
    try {
      await api('/api/bookings', {
        token: session.token, method: 'POST',
        body: JSON.stringify({
          providerId: selectedProvider.id,
          categoryId: Number(categoryId),
          scheduledAt,
          serviceAddress: address,
          description
        })
      });
      setSelectedProvider(null); setAddress(''); setDescription(''); setScheduledAt('');
      await loadBookings(session.token);
      setActiveTab('bookings'); setNotice('Your booking request was sent to the provider.');
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function updateBooking(bookingId, status) {
    setBusy(true); setError(''); setNotice('');
    try {
      await api(`/api/bookings/${bookingId}/status`, {
        token: session.token, method: 'PATCH', body: JSON.stringify({ status })
      });
      await loadBookings(session.token);
      setNotice(`Booking #${bookingId} updated to ${status.toLowerCase()}.`);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function submitReview(event) {
    event.preventDefault();
    if (!selectedReviewBooking) return;
    setBusy(true); setError(''); setNotice('');
    try {
      await api(`/api/bookings/${selectedReviewBooking.id}/review`, {
        token: session.token,
        method: 'POST',
        body: JSON.stringify({ rating: Number(reviewRating), comment: reviewComment })
      });
      setReviewedBookingIds(current => [...current, selectedReviewBooking.id]);
      setSelectedReviewBooking(null);
      setReviewComment('');
      setReviewRating('5');
      setNotice('Thank you. Your review has been shared with the service provider.');
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function showProviderReviews(provider) {
    setBusy(true); setError('');
    try {
      const reviews = await api(`/api/providers/${provider.id}/reviews`, { token: session.token });
      setProviderReviews(reviews || []);
      setReviewProvider(provider);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function cancelBooking(bookingId) {
    setBusy(true); setError(''); setNotice('');
    try {
      await api(`/api/bookings/${bookingId}/cancel`, { token: session.token, method: 'POST' });
      await loadBookings(session.token);
      setNotice(`Booking #${bookingId} cancelled.`);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  async function rescheduleBooking(event) {
    event.preventDefault();
    if (!selectedRescheduleBooking || !rescheduleAt) return;
    setBusy(true); setError(''); setNotice('');
    try {
      await api(`/api/bookings/${selectedRescheduleBooking.id}/schedule`, {
        token: session.token,
        method: 'PATCH',
        body: JSON.stringify({ scheduledAt: rescheduleAt })
      });
      const bookingId = selectedRescheduleBooking.id;
      setSelectedRescheduleBooking(null);
      setRescheduleAt('');
      await loadBookings(session.token);
      setNotice(`Booking #${bookingId} rescheduled successfully.`);
    } catch (e) { setError(e.message); }
    finally { setBusy(false); }
  }

  if (!session?.token) return (
    <main className="auth-shell">
      <section className="auth-story">
        <div className="brand"><span className="brand-mark">S</span> ServiceSphere</div>
        <div className="story-copy">
          <span className="eyebrow">YOUR HOME, IN GOOD HANDS</span>
          <h1>Good help.<br /><em>Right at home.</em></h1>
          <p>Discover service professionals, request a visit, and keep every booking in one calm, simple place.</p>
          <div className="story-note"><span>✳</span><span>One place for the little things that make a house feel like home.</span></div>
        </div>
        <span className="story-footer">SERVICE, SIMPLIFIED.</span>
      </section>
      <section className="auth-panel">
        <div className="mobile-brand brand"><span className="brand-mark">S</span> ServiceSphere</div>
        <div className="auth-card">
          <span className="eyebrow">{mode === 'login' ? 'WELCOME BACK' : 'GET STARTED'}</span>
          <h2>{mode === 'login' ? 'Sign in to your space' : 'Create your account'}</h2>
          <p className="muted">{mode === 'login' ? 'Your next home task is closer than you think.' : 'Join ServiceSphere and find the help you need.'}</p>
          <form onSubmit={submitAuth} className="form-stack">
            {mode === 'register' && <>
              <label>Full name<input required minLength="2" maxLength="100" value={fullName} onChange={e => setFullName(e.target.value)} placeholder="Your name" /></label>
              <label>Account type<select value={accountType} onChange={e => setAccountType(e.target.value)}><option value="CUSTOMER">Customer — find services</option><option value="PROVIDER">Service provider — offer services</option></select></label>
            </>}
            <label>Email address<input required type="email" value={email} onChange={e => setEmail(e.target.value)} placeholder="you@example.com" /></label>
            <label>Password<input required type="password" minLength="8" value={password} onChange={e => setPassword(e.target.value)} placeholder="At least 8 characters" /></label>
            <button className="primary-btn" disabled={busy}>{busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'} <span>↗</span></button>
          </form>
          <p className="switch-mode">{mode === 'login' ? 'New to ServiceSphere?' : 'Already have an account?'} <button onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); }}>{mode === 'login' ? 'Create an account' : 'Sign in'}</button></p>
          {notice && <p className="notice">{notice}</p>}{error && <p className="error">{error}</p>}
        </div>
        <span className="auth-legal">By continuing, you agree to use ServiceSphere responsibly.</span>
      </section>
    </main>
  );

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#home"><span className="brand-mark">S</span> ServiceSphere</a>
        <nav>{isAdmin
          ? <><button className={activeTab === 'reviews' ? 'nav-active' : ''} onClick={() => { setActiveTab('reviews'); loadPendingProviders(session.token); }}>Review providers</button><button className={activeTab === 'categories' ? 'nav-active' : ''} onClick={() => setActiveTab('categories')}>Manage categories</button></>
          : <><button className={activeTab === 'discover' ? 'nav-active' : ''} onClick={() => setActiveTab('discover')}>Discover</button><button className={activeTab === 'bookings' ? 'nav-active' : ''} onClick={() => { setActiveTab('bookings'); loadBookings(session.token); }}>My bookings</button>{!isProvider && <button className={activeTab === 'profile' ? 'nav-active' : ''} onClick={() => setActiveTab('profile')}>My profile</button>}</>}
        </nav>
        <div className="account"><span className="avatar">{(session.fullName || session.email || 'U').slice(0,1).toUpperCase()}</span><span className="account-name">{session.fullName || session.email}</span><button className="logout" onClick={logout}>Sign out</button></div>
      </header>
      <main className="dashboard">
        <section className="welcome-row"><div><span className="eyebrow">SERVICE THAT FITS YOUR DAY</span><h1>{isAdmin ? activeTab === 'categories' ? 'Manage service categories.' : 'Provider verification desk.' : activeTab === 'discover' ? 'Make room for what matters.' : 'Your service schedule.'}</h1><p>{isAdmin ? activeTab === 'categories' ? 'Create, edit, and temporarily deactivate marketplace services.' : 'Review professional profiles before they become visible in the marketplace.' : activeTab === 'discover' ? 'Find a trusted professional for the jobs on your list.' : 'Track requests and stay up to date on every visit.'}</p></div><div className="welcome-stamp">✳ <span>HOME, MADE<br />EASIER</span></div></section>
        {notice && <p className="notice">{notice}</p>}{error && <p className="error">{error}</p>}
        {isAdmin ? activeTab === 'categories' ? <AdminCategoryManager token={session.token} /> : <>
          <AdminDashboardSummary token={session.token} />
          <section className="section-heading"><div><span className="eyebrow">ADMINISTRATION</span><h2>Pending provider profiles</h2></div><span className="result-count">{pendingProviders.length} awaiting review</span></section>
          {pendingProviders.length === 0 ? <div className="empty-state"><span>✓</span><h3>All caught up</h3><p>There are no provider profiles waiting for verification.</p></div> :
            <div className="booking-list">{pendingProviders.map(provider => <article className="booking-card admin-provider-card" key={provider.id}>
              <div className="booking-icon">✳</div>
              <div className="booking-main">
                <span className="eyebrow">PROVIDER PROFILE #{provider.id}</span>
                <h3>{provider.fullName}</h3>
                <p>{provider.serviceArea || 'Service area not provided'} · {provider.experienceYears ?? 0} years experience · ₹{provider.hourlyRate ?? '—'} / hour</p>
                <p>{provider.bio || 'No professional bio provided.'}</p>
                <div className="tag-row">{(provider.categories || []).map(category => <span key={category}>{category}</span>)}</div>
              </div>
              <div className="booking-actions admin-provider-actions">
                <button disabled={busy} onClick={() => updateProviderVerification(provider.id, 'VERIFIED')}>Approve</button>
                <button className="text-danger" disabled={busy} onClick={() => updateProviderVerification(provider.id, 'REJECTED')}>Reject</button>
              </div>
            </article>)}</div>}
        </> : activeTab === 'profile' && !isProvider ? <CustomerProfileManager token={session.token} /> : isProvider && profileChecked && providerProfile && !editingProfile && <section className="provider-status-card">
          <div className="provider-status-heading">
            <div><span className="eyebrow">PROFESSIONAL PROFILE</span><h2>Profile overview</h2><p>{providerProfileStatus.description}</p></div>
            <span className={`profile-status-pill profile-status-${providerProfileStatus.tone}`}>{providerProfileStatus.label}</span>
          </div>
          <div className="provider-profile-details">
            <div><span>Service area</span><strong>{providerProfile.serviceArea || 'Not provided'}</strong></div>
            <div><span>Hourly rate</span><strong>{providerProfile.hourlyRate == null ? 'Not provided' : `₹${providerProfile.hourlyRate} / hour`}</strong></div>
            <div><span>Experience</span><strong>{providerProfile.experienceYears ?? 0} years</strong></div>
            <div><span>Services</span><strong>{providerProfile.categories?.join(', ') || 'No services selected'}</strong></div>
            <div><span>Customer rating</span><strong>{providerRatingSummaries[providerProfile.id] ? `★ ${Number(providerRatingSummaries[providerProfile.id].averageRating).toFixed(1)} · ${providerRatingSummaries[providerProfile.id].reviewCount} reviews` : 'No reviews yet'}</strong></div>
          </div>
          <div className="provider-profile-edit-action">
            <button className="outline-btn" onClick={startEditingProviderProfile}>Edit profile</button>
          </div>
          {providerProfile.verificationStatus === 'VERIFIED' && <div className="provider-availability-action">
            <p>{providerProfile.available ? 'You are visible to customers and can receive new service requests.' : 'Your profile is verified but hidden from customers until you become available.'}</p>
            <button className="outline-btn availability-toggle-btn" disabled={busy}
              onClick={() => updateProviderAvailability(!providerProfile.available)}>
              {busy ? 'Updating…' : providerProfile.available ? 'Pause new requests' : 'Start receiving requests'}
            </button>
          </div>}
        </section>}
        {!isAdmin && (isProvider && profileChecked && (!providerProfile || editingProfile) ? <section className="auth-card provider-onboarding">
          <span className="eyebrow">{providerProfile ? 'UPDATE PROFESSIONAL PROFILE' : 'PROFESSIONAL ONBOARDING'}</span><h2>{providerProfile ? 'Edit your service profile' : 'Set up your service profile'}</h2>
          <p className="muted">{providerProfile ? 'Changes to your profile must be reviewed again. Your profile will be hidden from customers until it is approved.' : 'Tell customers what you do, where you work, and your hourly rate. Your profile will be reviewed before it appears in discovery.'}</p>
          <form className="form-stack" onSubmit={saveProviderProfile}>
            <label>Professional bio<textarea rows="4" maxLength="1000" value={profileForm.bio} onChange={e => setProfileForm(v => ({ ...v, bio: e.target.value }))} placeholder="Describe your services and experience" /></label>
            <label>Years of experience<input required type="number" min="0" max="60" value={profileForm.experienceYears} onChange={e => setProfileForm(v => ({ ...v, experienceYears: e.target.value }))} /></label>
            <label>Service area<input required maxLength="150" value={profileForm.serviceArea} onChange={e => setProfileForm(v => ({ ...v, serviceArea: e.target.value }))} placeholder="City or areas you serve" /></label>
            <label>Hourly rate (₹)<input required type="number" min="0.01" max="99999999" step="0.01" value={profileForm.hourlyRate} onChange={e => setProfileForm(v => ({ ...v, hourlyRate: e.target.value }))} /></label>
            <fieldset><legend>Services you provide</legend><div className="category-strip">{categories.map(category => <label className="category-chip" key={category.id}><input type="checkbox" checked={profileCategories.includes(String(category.id))} onChange={e => setProfileCategories(current => e.target.checked ? [...current, String(category.id)] : current.filter(id => id !== String(category.id)))} />{category.name}</label>)}</div></fieldset>
            <button className="primary-btn" disabled={busy || profileCategories.length === 0}>{busy ? 'Saving profile…' : providerProfile ? 'Resubmit profile for verification ↗' : 'Submit professional profile ↗'}</button>
            {providerProfile && <button type="button" className="outline-btn" onClick={() => setEditingProfile(false)} disabled={busy}>Cancel editing</button>}
          </form>
        </section> : activeTab === 'discover' ? <>
          <section className="section-heading"><div><span className="eyebrow">EXPLORE</span><h2>Find your service</h2></div><div className="provider-filters"><input className="provider-search" type="search" value={providerSearch} onChange={e => setProviderSearch(e.target.value)} placeholder="Search by name, area, or service" aria-label="Search providers by name, service area, or bio" /><input type="number" min="0" step="0.01" value={providerMinRate} onChange={e => setProviderMinRate(e.target.value)} placeholder="Min ₹/hour" aria-label="Minimum hourly rate" /><input type="number" min="0" step="0.01" value={providerMaxRate} onChange={e => setProviderMaxRate(e.target.value)} placeholder="Max ₹/hour" aria-label="Maximum hourly rate" /><select value={categoryId} onChange={e => setCategoryId(e.target.value)}><option value="">All categories</option>{categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div></section>
          <div className="category-strip">{categories.map((c, i) => <button key={c.id} className={String(c.id) === categoryId ? 'category-chip selected' : 'category-chip'} onClick={() => setCategoryId(String(c.id) === categoryId ? '' : String(c.id))}><span>{['⌂','✦','⌁','✳','◈','⌘'][i % 6]}</span>{c.name}</button>)}</div>
          <section className="section-heading provider-heading"><div><span className="eyebrow">LOCAL PROFESSIONALS</span><h2>Available experts</h2></div><div className="provider-sort"><label htmlFor="provider-sort">Sort by</label><select id="provider-sort" value={providerSort} onChange={e => setProviderSort(e.target.value)}><option value="recommended">Recommended</option><option value="rating">Highest rated</option><option value="price-low">Lowest hourly rate</option><option value="price-high">Highest hourly rate</option></select><span className="result-count">{displayedProviders.length} professionals</span></div></section>
          {displayedProviders.length === 0 ? <div className="empty-state"><span>✳</span><h3>No professionals to show yet</h3><p>Try another category or check back as more providers join ServiceSphere.</p></div> :
            <div className="provider-grid">{displayedProviders.map(p => <article className="provider-card" key={p.id}><div className="provider-top"><span className="provider-avatar">{(p.fullName || 'P').slice(0,1)}</span><span className={p.available ? 'availability' : 'availability unavailable'}>{p.available ? 'Available' : 'Not available'}</span></div><h3>{p.fullName}</h3><p className="provider-area">{p.serviceArea || 'Service area not listed'}</p><p className="provider-bio">{p.bio || 'A local professional ready to help with your home service needs.'}</p><div className="provider-meta"><span>{p.experienceYears ?? 0} yrs experience · {providerRatingSummaries[p.id] ? `★ ${Number(providerRatingSummaries[p.id].averageRating).toFixed(1)} (${providerRatingSummaries[p.id].reviewCount})` : 'New provider'}</span><strong>₹{p.hourlyRate ?? '—'}<small> / hour</small></strong></div><div className="tag-row">{(p.categories || []).map(c => <span key={c}>{c}</span>)}</div><button className="outline-btn" disabled={!p.available || isProvider} onClick={() => { setSelectedProvider(p); if (!categoryId && p.categories?.length) { const match = categories.find(c => c.name === p.categories[0]); if (match) setCategoryId(String(match.id)); } }}>Request a service <span>↗</span></button><button className="review-link-btn" onClick={() => showProviderReviews(p)}>Read reviews</button></article>)}</div>}
        </> : <>
          <section className="section-heading"><div><span className="eyebrow">YOUR ACTIVITY</span><h2>{isProvider ? 'Requests for your services' : 'Booking history'}</h2></div><div className="booking-filters"><input className="booking-search" type="search" value={bookingSearch} onChange={e => setBookingSearch(e.target.value)} placeholder="Search bookings" aria-label="Search bookings by provider, customer, category, address, or ID" /><label htmlFor="booking-status-filter">Status</label><select id="booking-status-filter" value={bookingStatusFilter} onChange={e => setBookingStatusFilter(e.target.value)}><option value="ALL">All statuses</option><option value="PENDING">Pending</option><option value="ACCEPTED">Accepted</option><option value="REJECTED">Rejected</option><option value="COMPLETED">Completed</option><option value="CANCELLED">Cancelled</option></select><label htmlFor="booking-date-filter">Date</label><select id="booking-date-filter" value={bookingDateFilter} onChange={e => setBookingDateFilter(e.target.value)}><option value="ALL">All dates</option><option value="UPCOMING">Upcoming</option><option value="PAST">Past</option></select><span className="result-count">{visibleBookings.length} of {bookings.length}</span><button type="button" className="outline-btn compact" onClick={exportBookingHistory} disabled={visibleBookings.length === 0}>Export CSV</button></div></section>
          {bookings.length === 0 ? <div className="empty-state"><span>⌂</span><h3>No bookings yet</h3><p>{isProvider ? 'New customer requests will appear here.' : 'Your service requests will appear here once you book a professional.'}</p><button className="primary-btn compact" onClick={() => setActiveTab('discover')}>Explore services ↗</button></div> : visibleBookings.length === 0 ? <div className="empty-state"><h3>No matching bookings</h3><p>There are no bookings with the selected status.</p><button className="outline-btn compact" onClick={() => setBookingStatusFilter('ALL')}>Show all bookings</button></div> :
            <div className="booking-list">{visibleBookings.map(b => <article className="booking-card" key={b.id}><div className="booking-icon">⌂</div><div className="booking-main"><span className="eyebrow">BOOKING #{b.id}</span><h3>{b.categoryName}</h3><p>{isProvider ? `Customer: ${b.customerName}` : `Professional: ${b.providerName}`} · {new Date(b.scheduledAt).toLocaleString()}</p><p className="muted">{b.serviceAddress}</p></div><div className="booking-actions"><span className={`status status-${b.status.toLowerCase()}`}>{b.status}</span>{isProvider && b.status === 'PENDING' && <><button onClick={() => updateBooking(b.id, 'ACCEPTED')} disabled={busy}>Accept</button><button className="text-danger" onClick={() => updateBooking(b.id, 'REJECTED')} disabled={busy}>Decline</button></>}{isProvider && b.status === 'ACCEPTED' && <button onClick={() => updateBooking(b.id, 'COMPLETED')} disabled={busy}>Mark complete</button>}{!isProvider && b.status === 'PENDING' && <button onClick={() => { setSelectedRescheduleBooking(b); setRescheduleAt(new Date(new Date(b.scheduledAt).getTime() - new Date(b.scheduledAt).getTimezoneOffset() * 60000).toISOString().slice(0,16)); }} disabled={busy}>Reschedule</button>}{!isProvider && ['PENDING','ACCEPTED'].includes(b.status) && <button className="text-danger" onClick={() => cancelBooking(b.id)} disabled={busy}>Cancel booking</button>}{!isProvider && b.status === 'COMPLETED' && (reviewedBookingIds.includes(b.id) ? <span className="status status-completed">Reviewed</span> : <button onClick={() => setSelectedReviewBooking(b)} disabled={busy}>Leave a review</button>)}</div></article>)}</div>}
        </>)}
      </main>
      <footer className="footer"><span>© {new Date().getFullYear()} ServiceSphere</span><span>Good help, right at home.</span></footer>
      {selectedProvider && <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setSelectedProvider(null); }}><section className="booking-modal" role="dialog" aria-modal="true" aria-labelledby="booking-title"><button className="modal-close" onClick={() => setSelectedProvider(null)} aria-label="Close">×</button><span className="eyebrow">NEW SERVICE REQUEST</span><h2 id="booking-title">Book {selectedProvider.fullName}</h2><p className="muted">Choose a suitable time and share where the work is needed.</p><form className="form-stack" onSubmit={createBooking}><label>Service category<select required value={categoryId} onChange={e => setCategoryId(e.target.value)}><option value="">Choose category</option>{categories.filter(c => (selectedProvider.categories || []).includes(c.name)).map(c => <option key={c.id} value={c.id}>{c.name}</option>)}</select></label><label>Preferred date and time<input required type="datetime-local" min={getBookingDateTimeMinimum()} value={scheduledAt} onChange={e => setScheduledAt(e.target.value)} /></label><label>Service address<input required maxLength="500" value={address} onChange={e => setAddress(e.target.value)} placeholder="Where should the professional visit?" /></label><label>Describe the work<textarea maxLength="2000" rows="3" value={description} onChange={e => setDescription(e.target.value)} placeholder="Add details that will help the professional prepare." /></label><button className="primary-btn" disabled={busy || !categoryId}>{busy ? 'Sending request…' : 'Send booking request ↗'}</button></form></section></div>}

      {selectedRescheduleBooking && <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setSelectedRescheduleBooking(null); }}>
        <section className="booking-modal" role="dialog" aria-modal="true" aria-labelledby="reschedule-title">
          <button className="modal-close" onClick={() => setSelectedRescheduleBooking(null)} aria-label="Close">×</button>
          <span className="eyebrow">CHANGE YOUR APPOINTMENT</span>
          <h2 id="reschedule-title">Reschedule booking #{selectedRescheduleBooking.id}</h2>
          <p className="muted">Pending requests can be moved to a new future date and time. Once a provider accepts, contact them to arrange a change.</p>
          <form className="form-stack" onSubmit={rescheduleBooking}>
            <label>New date and time<input required type="datetime-local" min={getBookingDateTimeMinimum()} value={rescheduleAt} onChange={e => setRescheduleAt(e.target.value)} /></label>
            <button className="primary-btn" disabled={busy || !rescheduleAt}>{busy ? 'Updating…' : 'Save new appointment ↗'}</button>
          </form>
        </section>
      </div>}
      {selectedReviewBooking && <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setSelectedReviewBooking(null); }}>
        <section className="booking-modal" role="dialog" aria-modal="true" aria-labelledby="review-title">
          <button className="modal-close" onClick={() => setSelectedReviewBooking(null)} aria-label="Close">×</button>
          <span className="eyebrow">SHARE YOUR EXPERIENCE</span>
          <h2 id="review-title">Review {selectedReviewBooking.providerName}</h2>
          <p className="muted">Your feedback helps other customers choose a professional.</p>
          <form className="form-stack" onSubmit={submitReview}>
            <label>Rating<select value={reviewRating} onChange={e => setReviewRating(e.target.value)}>
              <option value="5">5 — Excellent</option><option value="4">4 — Very good</option><option value="3">3 — Good</option><option value="2">2 — Needs improvement</option><option value="1">1 — Poor</option>
            </select></label>
            <label>Comment (optional)<textarea rows="4" maxLength="1000" value={reviewComment} onChange={e => setReviewComment(e.target.value)} placeholder="What went well? What should other customers know?" /></label>
            <button className="primary-btn" disabled={busy}>{busy ? 'Submitting…' : 'Submit review ↗'}</button>
          </form>
        </section>
      </div>}
      {reviewProvider && <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setReviewProvider(null); }}>
        <section className="booking-modal reviews-modal" role="dialog" aria-modal="true" aria-labelledby="provider-reviews-title">
          <button className="modal-close" onClick={() => setReviewProvider(null)} aria-label="Close">×</button>
          <span className="eyebrow">CUSTOMER FEEDBACK</span>
          <h2 id="provider-reviews-title">Reviews for {reviewProvider.fullName}</h2>
          {providerReviews.length === 0 ? <div className="empty-state"><h3>No reviews yet</h3><p>Completed customers can leave the first review for this professional.</p></div> : <>
            <div className="review-filters">
              <input type="search" value={reviewSearch} onChange={e => setReviewSearch(e.target.value)} placeholder="Search reviews" aria-label="Search reviews by customer or comment" />
              <select value={reviewRatingFilter} onChange={e => setReviewRatingFilter(e.target.value)} aria-label="Filter reviews by rating">
                <option value="ALL">All ratings</option><option value="5">5 stars</option><option value="4">4 stars</option><option value="3">3 stars</option><option value="2">2 stars</option><option value="1">1 star</option>
              </select>
            </div>
            {filteredProviderReviews.length === 0 ? <div className="empty-state"><h3>No matching reviews</h3><p>Try a different rating or search term.</p></div> :
              <div className="review-list">{filteredProviderReviews.map(review => <article className="review-item" key={review.id}>
                <div className="review-item-heading"><strong>{review.customerName}</strong><span>{'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)} <b>{review.rating}/5</b></span></div>
                <p>{review.comment || 'No written comment.'}</p>
                <small>{review.createdAt ? new Date(review.createdAt).toLocaleDateString() : ''}</small>
              </article>)}</div>}
          </>}
        </section>
      </div>}
    </div>
  );
}

export default App;