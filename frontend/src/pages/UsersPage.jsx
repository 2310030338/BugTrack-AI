import { useCallback, useEffect, useState } from 'react';
import { userApi } from '../api/userApi';
import ConfirmModal from '../components/ConfirmModal';
import Layout from '../components/Layout';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { ROLES, ROLE_LABELS } from '../utils/constants';
import { extractErrorMessage, formatDateTime } from '../utils/formatters';

export default function UsersPage() {
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [showCreateForm, setShowCreateForm] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [isBusy, setIsBusy] = useState(false);

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    role: 'DEVELOPER'
  });

  const loadUsers = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await userApi.getAll();
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load users.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const openCreate = () => {
    setEditingUser(null);
    setForm({ fullName: '', email: '', password: '', role: 'DEVELOPER' });
    setShowCreateForm(true);
  };

  const openEdit = (target) => {
    setShowCreateForm(false);
    setEditingUser(target);
    setForm({
      fullName: target.fullName || '',
      email: target.email || '',
      password: '',
      role: target.role || 'DEVELOPER'
    });
  };

  const closeForm = () => {
    setShowCreateForm(false);
    setEditingUser(null);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');

    if (!form.fullName.trim() || !form.email.trim()) {
      setError('Full name and email are required.');
      return;
    }
    if (!editingUser && form.password.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }

    setIsBusy(true);
    try {
      if (editingUser) {
        const payload = {
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          role: form.role
        };
        if (form.password.trim()) {
          payload.password = form.password;
        }
        await userApi.update(editingUser.id, payload);
        setNotice(`User "${payload.fullName}" updated.`);
      } else {
        await userApi.create({
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          password: form.password,
          role: form.role
        });
        setNotice(`User "${form.fullName.trim()}" created.`);
      }
      closeForm();
      await loadUsers();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save user.'));
    } finally {
      setIsBusy(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setIsBusy(true);
    setError('');
    setNotice('');
    try {
      await userApi.remove(deleteTarget.id);
      setNotice(`User "${deleteTarget.fullName}" deleted.`);
      setDeleteTarget(null);
      await loadUsers();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete user.'));
      setDeleteTarget(null);
    } finally {
      setIsBusy(false);
    }
  };

  return (
    <Layout title="User Management">
      <div className="page-header">
        <div>
          <h1 className="page-title">User Management</h1>
          <p className="page-subtitle">
            Administrator console for creating, updating, and assigning roles to team members.
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          + Create User
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {notice && <div className="alert alert-success">{notice}</div>}

      {(showCreateForm || editingUser) && (
        <section className="card" style={{ marginBottom: 20 }}>
          <div className="card-header">
            <h3 className="card-title">{editingUser ? `Edit User: ${editingUser.fullName}` : 'Create New User'}</h3>
            <button type="button" className="btn btn-secondary btn-sm" onClick={closeForm}>
              Close
            </button>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="form-grid">
              <div className="form-group">
                <label className="form-label" htmlFor="usr-name">Full Name</label>
                <input
                  id="usr-name"
                  type="text"
                  className="form-control"
                  value={form.fullName}
                  onChange={(e) => setForm((prev) => ({ ...prev, fullName: e.target.value }))}
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="usr-email">Email</label>
                <input
                  id="usr-email"
                  type="email"
                  className="form-control"
                  value={form.email}
                  onChange={(e) => setForm((prev) => ({ ...prev, email: e.target.value }))}
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="usr-password">
                  {editingUser ? 'New Password (leave blank to keep current)' : 'Password'}
                </label>
                <input
                  id="usr-password"
                  type="password"
                  className="form-control"
                  placeholder={editingUser ? 'Optional (min 6 chars)' : 'Minimum 6 characters'}
                  value={form.password}
                  onChange={(e) => setForm((prev) => ({ ...prev, password: e.target.value }))}
                  minLength={editingUser ? undefined : 6}
                  required={!editingUser}
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="usr-role">Role</label>
                <select
                  id="usr-role"
                  className="form-control"
                  value={form.role}
                  onChange={(e) => setForm((prev) => ({ ...prev, role: e.target.value }))}
                >
                  {ROLES.map((r) => (
                    <option key={r} value={r}>{ROLE_LABELS[r] || r}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="form-actions">
              <button type="button" className="btn btn-secondary" onClick={closeForm}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={isBusy}>
                {isBusy ? 'Saving...' : editingUser ? 'Update User' : 'Create User'}
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="card">
        {loading ? (
          <LoadingSpinner label="Loading users..." />
        ) : users.length === 0 ? (
          <div className="empty-state">
            <h3>No users found</h3>
            <p>Create users to onboard team leads and developers.</p>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Full Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td>#{u.id}</td>
                    <td style={{ fontWeight: 600 }}>{u.fullName}</td>
                    <td>{u.email}</td>
                    <td><StatusBadge type="role" value={u.role} /></td>
                    <td>{formatDateTime(u.createdAt)}</td>
                    <td>
                      <div className="table-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEdit(u)}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => setDeleteTarget(u)}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <ConfirmModal
        isOpen={Boolean(deleteTarget)}
        title="Delete User"
        message={`Are you sure you want to delete user "${deleteTarget?.fullName}" (${deleteTarget?.email})?`}
        confirmLabel="Delete User"
        isBusy={isBusy}
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Layout>
  );
}
