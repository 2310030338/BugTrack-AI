import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { projectApi } from '../api/projectApi';
import { userApi } from '../api/userApi';
import ConfirmModal from '../components/ConfirmModal';
import Layout from '../components/Layout';
import LoadingSpinner from '../components/LoadingSpinner';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage, formatDateTime, formatEnumLabel } from '../utils/formatters';

export default function ProjectsPage() {
  const { isAdmin, user } = useAuth();
  const [projects, setProjects] = useState([]);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [selectedProject, setSelectedProject] = useState(null);
  const [editingProject, setEditingProject] = useState(null);
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [isBusy, setIsBusy] = useState(false);

  const [form, setForm] = useState({ name: '', description: '', teamLeadId: '' });

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const projectData = await projectApi.getAll();
      setProjects(Array.isArray(projectData) ? projectData : []);

      if (isAdmin) {
        const userData = await userApi.getAll();
        setUsers(Array.isArray(userData) ? userData : []);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load projects.'));
    } finally {
      setLoading(false);
    }
  }, [isAdmin]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openCreate = () => {
    setEditingProject(null);
    setForm({ name: '', description: '', teamLeadId: '' });
    setShowCreateForm(true);
  };

  const openEdit = (project) => {
    setShowCreateForm(false);
    setEditingProject(project);
    setForm({
      name: project.name || '',
      description: project.description || '',
      teamLeadId: project.teamLead?.id ? String(project.teamLead.id) : ''
    });
  };

  const closeForm = () => {
    setShowCreateForm(false);
    setEditingProject(null);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');
    if (!form.name.trim()) {
      setError('Project name is required.');
      return;
    }

    setIsBusy(true);
    try {
      const payload = {
        name: form.name.trim(),
        description: form.description.trim(),
        teamLeadId: isAdmin
          ? (form.teamLeadId ? Number(form.teamLeadId) : null)
          : (editingProject?.teamLead?.id || user?.id || null)
      };

      if (editingProject) {
        await projectApi.update(editingProject.id, payload);
        setNotice(`Project "${payload.name}" updated.`);
      } else {
        await projectApi.create(payload);
        setNotice(`Project "${payload.name}" created.`);
      }
      closeForm();
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save project.'));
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
      await projectApi.remove(deleteTarget.id);
      setNotice(`Project "${deleteTarget.name}" deleted.`);
      if (selectedProject?.id === deleteTarget.id) setSelectedProject(null);
      setDeleteTarget(null);
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete project.'));
      setDeleteTarget(null);
    } finally {
      setIsBusy(false);
    }
  };

  return (
    <Layout title="Projects">
      <div className="page-header">
        <div>
          <h1 className="page-title">Projects</h1>
          <p className="page-subtitle">
            {isAdmin
              ? 'Create and oversee engineering projects and assign team leads.'
              : 'Manage projects assigned under your leadership.'}
          </p>
        </div>
        {isAdmin && (
          <button type="button" className="btn btn-primary" onClick={openCreate}>
            + Create Project
          </button>
        )}
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {notice && <div className="alert alert-success">{notice}</div>}

      {(showCreateForm || editingProject) && (
        <section className="card" style={{ marginBottom: 20 }}>
          <div className="card-header">
            <h3 className="card-title">{editingProject ? `Edit Project: ${editingProject.name}` : 'New Project'}</h3>
            <button type="button" className="btn btn-secondary btn-sm" onClick={closeForm}>
              Close
            </button>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="form-grid">
              <div className="form-group">
                <label className="form-label" htmlFor="proj-name">Project Name</label>
                <input
                  id="proj-name"
                  type="text"
                  className="form-control"
                  value={form.name}
                  onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
                  required
                />
              </div>

              {isAdmin && (
                <div className="form-group">
                  <label className="form-label" htmlFor="proj-lead">Team Lead</label>
                  <select
                    id="proj-lead"
                    className="form-control"
                    value={form.teamLeadId}
                    onChange={(e) => setForm((prev) => ({ ...prev, teamLeadId: e.target.value }))}
                  >
                    <option value="">Unassigned</option>
                    {users.map((u) => (
                      <option key={u.id} value={u.id}>
                        {u.fullName} ({formatEnumLabel(u.role)})
                      </option>
                    ))}
                  </select>
                </div>
              )}

              <div className="form-group full-width">
                <label className="form-label" htmlFor="proj-desc">Description</label>
                <textarea
                  id="proj-desc"
                  className="form-control"
                  value={form.description}
                  onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
                />
              </div>
            </div>

            <div className="form-actions">
              <button type="button" className="btn btn-secondary" onClick={closeForm}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={isBusy}>
                {isBusy ? 'Saving...' : editingProject ? 'Update Project' : 'Create Project'}
              </button>
            </div>
          </form>
        </section>
      )}

      {selectedProject && (
        <section className="card" style={{ marginBottom: 20 }}>
          <div className="card-header">
            <h3 className="card-title">Project Details — {selectedProject.name}</h3>
            <div className="table-actions">
              <Link to={`/bugs?projectId=${selectedProject.id}`} className="btn btn-primary btn-sm">
                View Project Bugs
              </Link>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setSelectedProject(null)}
              >
                Close
              </button>
            </div>
          </div>
          <p style={{ marginTop: 0 }}>{selectedProject.description || 'No description provided.'}</p>
          <div className="meta-list">
            <div className="meta-item">
              <span className="meta-key">Team Lead</span>
              <span className="meta-val">
                {selectedProject.teamLead
                  ? `${selectedProject.teamLead.fullName} (${selectedProject.teamLead.email})`
                  : 'Unassigned'}
              </span>
            </div>
            <div className="meta-item" style={{ borderBottom: 'none', paddingBottom: 0 }}>
              <span className="meta-key">Created</span>
              <span className="meta-val">{formatDateTime(selectedProject.createdAt)}</span>
            </div>
          </div>
        </section>
      )}

      <section className="card">
        {loading ? (
          <LoadingSpinner label="Loading projects..." />
        ) : projects.length === 0 ? (
          <div className="empty-state">
            <h3>No projects found</h3>
            <p>
              {isAdmin
                ? 'Create your first project to begin tracking bugs.'
                : 'No projects are currently assigned to your account.'}
            </p>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Description</th>
                  <th>Team Lead</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {projects.map((project) => (
                  <tr key={project.id}>
                    <td>#{project.id}</td>
                    <td style={{ fontWeight: 600 }}>{project.name}</td>
                    <td>{project.description || '—'}</td>
                    <td>{project.teamLead?.fullName || 'Unassigned'}</td>
                    <td>{formatDateTime(project.createdAt)}</td>
                    <td>
                      <div className="table-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => setSelectedProject(project)}
                        >
                          Details
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEdit(project)}
                        >
                          Edit
                        </button>
                        {isAdmin && (
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => setDeleteTarget(project)}
                          >
                            Delete
                          </button>
                        )}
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
        title="Delete Project"
        message={`Are you sure you want to delete project "${deleteTarget?.name}"?`}
        confirmLabel="Delete Project"
        isBusy={isBusy}
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Layout>
  );
}
