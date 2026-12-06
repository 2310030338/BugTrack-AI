import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { bugApi } from '../api/bugApi';
import { projectApi } from '../api/projectApi';
import { userApi } from '../api/userApi';
import Layout from '../components/Layout';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { BUG_CATEGORIES, PRIORITIES, SEVERITIES } from '../utils/constants';
import { extractErrorMessage, formatEnumLabel } from '../utils/formatters';

export default function BugFormPage() {
  const { id } = useParams();
  const isEditMode = Boolean(id);
  const navigate = useNavigate();
  const { user, isAdmin } = useAuth();

  const [form, setForm] = useState({
    title: '',
    description: '',
    category: 'BACKEND',
    priority: 'MEDIUM',
    severity: 'MODERATE',
    projectId: '',
    assignedToId: ''
  });

  const [projects, setProjects] = useState([]);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const [triageLoading, setTriageLoading] = useState(false);
  const [triageResult, setTriageResult] = useState(null);
  const [triageError, setTriageError] = useState('');
  const [triageAccepted, setTriageAccepted] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadFormData() {
      setLoading(true);
      setError('');
      try {
        const projectList = await projectApi.getAll();
        if (!active) return;
        const safeProjects = Array.isArray(projectList) ? projectList : [];
        setProjects(safeProjects);

        if (isAdmin) {
          try {
            const userList = await userApi.getAll();
            if (active) setUsers(Array.isArray(userList) ? userList : []);
          } catch {
            // Optional assignee dropdown; do not block bug form or Smart Triage
          }
        }

        if (isEditMode) {
          const bug = await bugApi.getById(id);
          if (!active) return;
          setForm({
            title: bug.title || '',
            description: bug.description || '',
            category: bug.category || 'BACKEND',
            priority: bug.priority || 'MEDIUM',
            severity: bug.severity || 'MODERATE',
            projectId: bug.project?.id ? String(bug.project.id) : '',
            assignedToId: bug.assignedTo?.id ? String(bug.assignedTo.id) : ''
          });
        } else if (safeProjects.length > 0) {
          setForm((prev) => ({ ...prev, projectId: String(safeProjects[0].id) }));
        }
      } catch (err) {
        if (active) setError(extractErrorMessage(err, 'Failed to load bug form data.'));
      } finally {
        if (active) setLoading(false);
      }
    }

    loadFormData();
    return () => {
      active = false;
    };
  }, [id, isEditMode, isAdmin]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    if (name === 'category' || name === 'priority' || name === 'severity') {
      setTriageAccepted(false);
    }
  };

  const handleSmartTriage = async () => {
    setTriageError('');
    setTriageAccepted(false);

    if (!form.title.trim() && !form.description.trim()) {
      setTriageError('Enter a bug title or description first to generate Smart Triage suggestions.');
      return;
    }

    setTriageLoading(true);
    try {
      const suggestion = await bugApi.suggestTriage({
        title: form.title,
        description: form.description
      });
      setTriageResult(suggestion);
    } catch (err) {
      setTriageResult(null);
      setTriageError(
        extractErrorMessage(err, 'Smart Triage is currently unavailable. You can still select fields manually.')
      );
    } finally {
      setTriageLoading(false);
    }
  };

  const handleAcceptTriage = () => {
    if (!triageResult) return;
    setForm((prev) => ({
      ...prev,
      category: triageResult.category || prev.category,
      priority: triageResult.priority || prev.priority,
      severity: triageResult.severity || prev.severity
    }));
    setTriageAccepted(true);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!form.title.trim() || !form.description.trim() || !form.projectId) {
      setError('Title, description, and project are required.');
      return;
    }

    setSubmitting(true);
    try {
      if (isEditMode) {
        const updated = await bugApi.update(id, {
          title: form.title.trim(),
          description: form.description.trim(),
          category: form.category,
          priority: form.priority,
          severity: form.severity,
          projectId: Number(form.projectId),
          assignedToId: form.assignedToId ? Number(form.assignedToId) : null
        });
        navigate(`/bugs/${updated.id}`);
      } else {
        const created = await bugApi.create({
          title: form.title.trim(),
          description: form.description.trim(),
          category: form.category,
          priority: form.priority,
          severity: form.severity,
          status: 'OPEN',
          project: { id: Number(form.projectId) },
          reportedBy: { id: user.id },
          assignedTo: form.assignedToId ? { id: Number(form.assignedToId) } : null
        });
        navigate(`/bugs/${created.id}`);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save bug.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Layout title={isEditMode ? `Edit Bug #${id}` : 'Report New Bug'}>
      <div className="page-header">
        <div>
          <h1 className="page-title">{isEditMode ? `Edit Bug #${id}` : 'Report New Bug'}</h1>
          <p className="page-subtitle">
            {isEditMode
              ? 'Update defect details, classification, project, or assignee.'
              : 'Log a new issue and assign it to an engineering project.'}
          </p>
        </div>
        <Link to={isEditMode ? `/bugs/${id}` : '/bugs'} className="btn btn-secondary">
          Cancel
        </Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <LoadingSpinner label="Loading form..." />
      ) : (
        <div className="card">
          {projects.length === 0 && (
            <div className="alert alert-info" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
              <span>
                No projects exist yet. You can still test <strong>Suggest with Smart Triage</strong>, and create a project before submitting.
              </span>
              <Link to="/projects" className="btn btn-secondary btn-sm">
                Go to Projects
              </Link>
            </div>
          )}

          <form onSubmit={handleSubmit}>
            <div className="form-grid">
              <div className="form-group full-width">
                <label className="form-label" htmlFor="bug-title">Title</label>
                <input
                  id="bug-title"
                  name="title"
                  type="text"
                  className="form-control"
                  maxLength={200}
                  placeholder="Concise summary of the defect"
                  value={form.title}
                  onChange={handleChange}
                  required
                />
              </div>

              <div className="form-group full-width">
                <label className="form-label" htmlFor="bug-description">Description</label>
                <textarea
                  id="bug-description"
                  name="description"
                  className="form-control"
                  maxLength={2000}
                  placeholder="Steps to reproduce, expected behavior, and observed behavior..."
                  value={form.description}
                  onChange={handleChange}
                  required
                />
              </div>

              <div className="form-group full-width">
                <div className="triage-panel">
                  <div className="triage-header">
                    <div>
                      <div className="triage-title">Smart Bug Triage</div>
                      <div className="triage-subtitle">
                        Analyse the title and description to suggest Category, Priority, and Severity.
                      </div>
                    </div>
                    <button
                      id="smart-triage-btn"
                      type="button"
                      className="btn btn-triage"
                      onClick={handleSmartTriage}
                      disabled={triageLoading}
                    >
                      {triageLoading ? 'Analysing...' : 'Suggest with Smart Triage'}
                    </button>
                  </div>

                  {triageError && (
                    <div className="alert alert-error" style={{ marginTop: 12, marginBottom: 0 }}>
                      {triageError}
                    </div>
                  )}

                  {triageResult && (
                    <div className="triage-result">
                      <div className="triage-badges">
                        <div className="triage-metric">
                          <span className="triage-metric-label">Category</span>
                          <span className="badge badge-medium">{formatEnumLabel(triageResult.category)}</span>
                        </div>
                        <div className="triage-metric">
                          <span className="triage-metric-label">Priority</span>
                          <StatusBadge type="priority" value={triageResult.priority} />
                        </div>
                        <div className="triage-metric">
                          <span className="triage-metric-label">Severity</span>
                          <StatusBadge type="severity" value={triageResult.severity} />
                        </div>
                      </div>

                      <p className="triage-explanation">{triageResult.explanation}</p>

                      <div className="triage-actions">
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          onClick={handleAcceptTriage}
                        >
                          {triageAccepted ? 'Suggestions Applied' : 'Accept Suggestions'}
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => {
                            setTriageResult(null);
                            setTriageAccepted(false);
                          }}
                        >
                          Dismiss
                        </button>
                        <span className="triage-note">
                          You can accept or manually adjust any dropdown below before submitting.
                        </span>
                      </div>
                    </div>
                  )}
                </div>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="bug-project">Project</label>
                <select
                  id="bug-project"
                  name="projectId"
                  className="form-control"
                  value={form.projectId}
                  onChange={handleChange}
                  required
                >
                  <option value="">Select Project</option>
                  {projects.map((p) => (
                    <option key={p.id} value={p.id}>{p.name}</option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="bug-category">Category</label>
                <select
                  id="bug-category"
                  name="category"
                  className="form-control"
                  value={form.category}
                  onChange={handleChange}
                >
                  {BUG_CATEGORIES.map((c) => (
                    <option key={c} value={c}>{formatEnumLabel(c)}</option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="bug-priority">Priority</label>
                <select
                  id="bug-priority"
                  name="priority"
                  className="form-control"
                  value={form.priority}
                  onChange={handleChange}
                >
                  {PRIORITIES.map((p) => (
                    <option key={p} value={p}>{formatEnumLabel(p)}</option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="bug-severity">Severity</label>
                <select
                  id="bug-severity"
                  name="severity"
                  className="form-control"
                  value={form.severity}
                  onChange={handleChange}
                >
                  {SEVERITIES.map((s) => (
                    <option key={s} value={s}>{formatEnumLabel(s)}</option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="bug-assignee">
                  {isAdmin ? 'Assigned Developer (Optional)' : 'Assigned Developer ID (Optional)'}
                </label>
                {isAdmin ? (
                  <select
                    id="bug-assignee"
                    name="assignedToId"
                    className="form-control"
                    value={form.assignedToId}
                    onChange={handleChange}
                  >
                    <option value="">Unassigned</option>
                    {users.map((u) => (
                      <option key={u.id} value={u.id}>
                        {u.fullName} ({formatEnumLabel(u.role)})
                      </option>
                    ))}
                  </select>
                ) : (
                  <input
                    id="bug-assignee"
                    name="assignedToId"
                    type="number"
                    min="1"
                    className="form-control"
                    placeholder="Enter Developer User ID or leave blank"
                    value={form.assignedToId}
                    onChange={handleChange}
                  />
                )}
              </div>
            </div>

            <div className="form-actions">
              <Link to={isEditMode ? `/bugs/${id}` : '/bugs'} className="btn btn-secondary">
                Cancel
              </Link>
              <button
                type="submit"
                className="btn btn-primary"
                disabled={submitting || projects.length === 0}
              >
                {submitting ? 'Saving...' : isEditMode ? 'Save Changes' : 'Create Bug'}
              </button>
            </div>
          </form>
        </div>
      )}
    </Layout>
  );
}
