import { useEffect, useState } from 'react';
import { api } from './api';

const emptyForm = { name: '', description: '', imageUrl: '' };

export default function AdminCategoryManager({ token }) {
  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  async function loadCategories(signal) {
    const data = await api('/api/admin/categories', { token, signal });
    setCategories(data || []);
  }

  useEffect(() => {
    const controller = new AbortController();
    loadCategories(controller.signal).catch(reason => {
      if (!controller.signal.aborted) setError(reason.message || 'Unable to load categories.');
    });
    return () => controller.abort();
  }, [token]);

  function resetForm() {
    setForm(emptyForm);
    setEditingId(null);
  }

  async function submitCategory(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const editing = editingId !== null;
      await api(editing ? `/api/admin/categories/${editingId}` : '/api/admin/categories', {
        token,
        method: editing ? 'PUT' : 'POST',
        body: JSON.stringify(form)
      });
      await loadCategories();
      setNotice(editing ? 'Category updated.' : 'Category created.');
      resetForm();
    } catch (reason) {
      setError(reason.message || 'Unable to save category.');
    } finally {
      setBusy(false);
    }
  }

  async function toggleCategory(category) {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await api(`/api/admin/categories/${category.id}/status?active=${!category.active}`, {
        token,
        method: 'PATCH'
      });
      await loadCategories();
      setNotice(`${category.name} ${category.active ? 'deactivated' : 'activated'}.`);
    } catch (reason) {
      setError(reason.message || 'Unable to update category status.');
    } finally {
      setBusy(false);
    }
  }

  function editCategory(category) {
    setEditingId(category.id);
    setForm({
      name: category.name || '',
      description: category.description || '',
      imageUrl: category.imageUrl || ''
    });
    setError('');
    setNotice('');
  }

  return (
    <section className="admin-category-manager">
      <section className="section-heading">
        <div><span className="eyebrow">ADMINISTRATION</span><h2>Service categories</h2></div>
        <span className="result-count">{categories.length} categories</span>
      </section>
      {error && <p className="error" role="alert">{error}</p>}
      {notice && <p className="notice" role="status">{notice}</p>}
      <form className="auth-card provider-onboarding" onSubmit={submitCategory}>
        <h3>{editingId === null ? 'Add a category' : `Edit category #${editingId}`}</h3>
        <label>Category name
          <input required maxLength="100" value={form.name}
            onChange={event => setForm(current => ({ ...current, name: event.target.value }))} />
        </label>
        <label>Description
          <textarea maxLength="500" rows="3" value={form.description}
            onChange={event => setForm(current => ({ ...current, description: event.target.value }))} />
        </label>
        <label>Image URL
          <input maxLength="255" type="url" value={form.imageUrl}
            onChange={event => setForm(current => ({ ...current, imageUrl: event.target.value }))} />
        </label>
        <div className="booking-actions">
          <button className="primary-btn" disabled={busy || !form.name.trim()}>
            {busy ? 'Saving…' : editingId === null ? 'Create category' : 'Save changes'}
          </button>
          {editingId !== null && <button type="button" className="outline-btn" disabled={busy} onClick={resetForm}>Cancel edit</button>}
        </div>
      </form>
      {categories.length === 0 ? <div className="empty-state"><h3>No categories found</h3><p>Create the first service category above.</p></div> :
        <div className="booking-list">{categories.map(category => (
          <article className="booking-card" key={category.id}>
            <div className="booking-icon">✳</div>
            <div className="booking-main">
              <span className="eyebrow">CATEGORY #{category.id}</span>
              <h3>{category.name}</h3>
              <p>{category.description || 'No description provided.'}</p>
              <span className={category.active ? 'status status-completed' : 'status status-cancelled'}>
                {category.active ? 'ACTIVE' : 'INACTIVE'}
              </span>
            </div>
            <div className="booking-actions">
              <button type="button" className="outline-btn" disabled={busy} onClick={() => editCategory(category)}>Edit</button>
              <button type="button" className={category.active ? 'text-danger' : 'outline-btn'}
                disabled={busy} onClick={() => toggleCategory(category)}>
                {category.active ? 'Deactivate' : 'Activate'}
              </button>
            </div>
          </article>
        ))}</div>}
    </section>
  );
}
