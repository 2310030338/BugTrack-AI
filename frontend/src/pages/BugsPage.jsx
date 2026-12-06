import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { bugApi } from '../api/bugApi';
import { projectApi } from '../api/projectApi';
import { userApi } from '../api/userApi';
import ConfirmModal from '../components/ConfirmModal';
import Layout from '../components/Layout';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { BUG_STATUSES, PRIORITIES, SEVERITIES } from '../utils/constants';
import { extractErrorMessage, formatDateTime, formatEnumLabel } from '../utils/formatters';

export default function BugsPage() {
  const { isAdmin, isTeamLead, isDeveloper, user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [filters, setFilters] = useState({
    status: searchParams.get('status') || '',
    priority: searchParams.get('priority') || '',
    severity: searchParams.get('severity') || '',
    projectId: searchParams.get('projectId') || '',
    assignedToId: searchParams.get('assignedToId') || ''
  });

  const [bugs, setBugs] = useState([]);
  const [projects, setProjects] = useState([]);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [isDeleting, setIsDeleting] = useState(false);

  useEffect(() => {
    let active = true;
    async function loadReferenceData() {
      try {
        if (isAdmin || isTeamLead) {
          const projectList = await projectApi.getAll();
          if (active) setProjects(Array.isArray(projectList) ? projectList : []);
        }
        if (isAdmin) {
          const userList = await userApi.getAll();
          if (active) setUsers(Array.isArray(userList) ? userList : []);
        }
      } catch {
        // Optional dropdown data; bug list remains functional
      }
    }
    loadReferenceData();
    return () => {
      active = false;
    };
  }, [isAdmin, isTeamLead]);

  const fetchBugs = useCallback(async (activeFilters) => {
    setLoading(true);
    setError('');
    try {
      const data = await bugApi.getAll(activeFilters);
      setBugs(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load bugs.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchBugs(filters);
  }, [filters, fetchBugs]);

  const derivedProjects = useMemo(() => {
    if (projects.length > 0) return projects;
    const map = new Map();
    bugs.forEach((b) => {
      if (b.project?.id) map.set(b.project.id, b.project);
    });
    return Array.from(map.values());
  }, [projects, bugs]);

  const derivedAssignees = useMemo(() => {
    if (users.length > 0) return users;
    const map = new Map();
    bugs.forEach((b) => {
      if (b.assignedTo?.id) map.set(b.assignedTo.id, b.assignedTo);
    });
    if (isDeveloper && user?.id) {
      map.set(user.id, user);
    }
    return Array.from(map.values());
  }, [users, bugs, isDeveloper, user]);

  const handleFilterChange = (name, value) => {
    const next = { ...filters, [name]: value };
    setFilters(next);

    const nextParams = new URLSearchParams();
    Object.entries(next).forEach(([k, v]) => {
      if (v) nextParams.set(k, v);
    });
    setSearchParams(nextParams, { replace: true });
  };

  const clearFilters = () => {
    const empty = { status: '', priority: '', severity: '', projectId: '', assignedToId: '' };
    setFilters(empty);
    setSearchParams({}, { replace: true });
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setIsDeleting(true);
    setError('');
    try {
      await bugApi.remove(deleteTarget.id);
      setDeleteTarget(null);
      await fetchBugs(filters);
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to delete bug.'));
    } finally {
      setIsDeleting(false);
    }
  };

  const hasActiveFilters = Object.values(filters).some(Boolean);

  return (
    <Layout title="Bugs">
      <div className="page-header">
        <div>
          <h1 className="page-title">Bug Tracker</h1>
          <p className="page-subtitle">
            Filter, inspect, assign, and update bugs across your accessible projects.
          </p>
        </div>
        {(isAdmin || isTeamLead) && (
          <div className="header-actions">
            <Link to="/bugs/new" className="btn btn-primary">
              + Create Bug
            </Link>
          </div>
        )}
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <section className="card" style={{ marginBottom: 20 }}>
        <div className="filter-bar">
          <div className="form-group">
            <label className="form-label" htmlFor="filter-status">Status</label>
            <select
              id="filter-status"
              className="form-control"
              value={filters.status}
              onChange={(e) => handleFilterChange('status', e.target.value)}
            >
              <option value="">All Statuses</option>
              {BUG_STATUSES.map((s) => (
                <option key={s} value={s}>{formatEnumLabel(s)}</option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="filter-priority">Priority</label>
            <select
              id="filter-priority"
              className="form-control"
              value={filters.priority}
              onChange={(e) => handleFilterChange('priority', e.target.value)}
            >
              <option value="">All Priorities</option>
              {PRIORITIES.map((p) => (
                <option key={p} value={p}>{formatEnumLabel(p)}</option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="filter-severity">Severity</label>
            <select
              id="filter-severity"
              className="form-control"
              value={filters.severity}
              onChange={(e) => handleFilterChange('severity', e.target.value)}
            >
              <option value="">All Severities</option>
              {SEVERITIES.map((s) => (
                <option key={s} value={s}>{formatEnumLabel(s)}</option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="filter-project">Project</label>
            <select
              id="filter-project"
              className="form-control"
              value={filters.projectId}
              onChange={(e) => handleFilterChange('projectId', e.target.value)}
            >
              <option value="">All Projects</option>
              {derivedProjects.map((p) => (
                <option key={p.id} value={p.id}>{p.name}</option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="filter-assignee">Assigned Developer</label>
            <select
              id="filter-assignee"
              className="form-control"
              value={filters.assignedToId}
              onChange={(e) => handleFilterChange('assignedToId', e.target.value)}
              disabled={isDeveloper}
            >
              <option value="">{isDeveloper ? `${user?.fullName} (You)` : 'All Developers'}</option>
              {!isDeveloper &&
                derivedAssignees.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.fullName}
                  </option>
                ))}
            </select>
          </div>

          <div className="form-group" style={{ justifyContent: 'flex-end' }}>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={clearFilters}
              disabled={!hasActiveFilters}
            >
              Clear Filters
            </button>
          </div>
        </div>
      </section>

      <section className="card">
        {loading ? (
          <LoadingSpinner label="Loading bugs..." />
        ) : bugs.length === 0 ? (
          <div className="empty-state">
            <h3>No bugs matched</h3>
            <p>
              {hasActiveFilters
                ? 'Try clearing or adjusting your active filters.'
                : 'No bugs have been reported in your accessible projects yet.'}
            </p>
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Title</th>
                  <th>Project</th>
                  <th>Status</th>
                  <th>Priority</th>
                  <th>Severity</th>
                  <th>Assignee</th>
                  <th>Updated</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {bugs.map((bug) => (
                  <tr key={bug.id}>
                    <td>#{bug.id}</td>
                    <td>
                      <Link to={`/bugs/${bug.id}`} className="table-link">
                        {bug.title}
                      </Link>
                    </td>
                    <td>{bug.project?.name || '—'}</td>
                    <td><StatusBadge type="status" value={bug.status} /></td>
                    <td><StatusBadge type="priority" value={bug.priority} /></td>
                    <td><StatusBadge type="severity" value={bug.severity} /></td>
                    <td>{bug.assignedTo?.fullName || 'Unassigned'}</td>
                    <td>{formatDateTime(bug.updatedAt || bug.createdAt)}</td>
                    <td>
                      <div className="table-actions">
                        <Link to={`/bugs/${bug.id}`} className="btn btn-secondary btn-sm">
                          View
                        </Link>
                        {(isAdmin || isTeamLead) && (
                          <>
                            <Link to={`/bugs/${bug.id}/edit`} className="btn btn-secondary btn-sm">
                              Edit
                            </Link>
                            <button
                              type="button"
                              className="btn btn-danger btn-sm"
                              onClick={() => setDeleteTarget(bug)}
                            >
                              Delete
                            </button>
                          </>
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
        title="Delete Bug"
        message={`Are you sure you want to delete bug #${deleteTarget?.id} ("${deleteTarget?.title}")? All associated comments will also be removed.`}
        confirmLabel="Delete Bug"
        isBusy={isDeleting}
        onConfirm={confirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Layout>
  );
}
