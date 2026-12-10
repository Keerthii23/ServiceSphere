import { useEffect, useState } from 'react';
import { api } from './api';

export default function CustomerProfileManager({ token }) {
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({ fullName: '', phone: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    api('/api/customers/me', { token, signal: controller.signal })
      .then(data => {
        if (!controller.signal.aborted) {
          setProfile(data);
          setForm({ fullName: data.fullName || '', phone: data.phone || '' });
        }
      })
      .catch(reason => {
        if (!controller.signal.aborted) setError(reason.message || 'Unable to load profile.');
      });
    return () => controller.abort();
  }, [token]);

  async function saveProfile(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const updated = await api('/api/customers/me', {
        token,
        method: 'PUT',
        body: JSON.stringify(form)
      });
      setProfile(updated);
      setForm({ fullName: updated.fullName || '', phone: updated.phone || '' });
      setNotice('Your profile has been updated.');
    } catch (reason) {
      setError(reason.message || 'Unable to update profile.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="customer-profile-manager">
      <section className="section-heading">
        <div><span className="eyebrow">ACCOUNT SETTINGS</span><h2>Your profile</h2></div>
      </section>
      {error && <p className="error" role="alert">{error}</p>}
      {notice && <p className="notice" role="status">{notice}</p>}
      {!profile ? <p className="muted" role="status">Loading your profile…</p> :
        <form className="auth-card provider-onboarding" onSubmit={saveProfile}>
          <label>Email address
            <input type="email" value={profile.email || ''} readOnly disabled />
          </label>
          <label>Full name
            <input required maxLength="100" value={form.fullName}
              onChange={event => setForm(current => ({ ...current, fullName: event.target.value }))} />
          </label>
          <label>Phone number
            <input type="tel" maxLength="15" pattern="\\+?[0-9]{10,14}" value={form.phone}
              onChange={event => setForm(current => ({ ...current, phone: event.target.value }))}
              placeholder="Optional, e.g. +919876543210" />
          </label>
          <button className="primary-btn" disabled={busy || !form.fullName.trim()}>
            {busy ? 'Saving…' : 'Save profile changes'}
          </button>
        </form>}
    </section>
  );
}
