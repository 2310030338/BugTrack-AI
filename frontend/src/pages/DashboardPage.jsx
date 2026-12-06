import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { bugApi } from '../api/bugApi';
import { projectApi } from '../api/projectApi';
import Layout from '../components/Layout';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { BUG_STATUSES, PRIORITIES } from '../utils/constants';
import { extractErrorMessage, formatDateTime, formatEnumLabel } from '../utils/formatters';

export default function DashboardPage() {
  const { user, isAdmin, isTeamLead } = useAuth();
  const [bugs, setBugs] = useState([]);
  const [projectCount, setProjectCount] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    async function loadDashboard() {
      setLoading(true);
      setError('');
      try {
        const requests = [bugApi.getAll()];
        if (isAdmin || isTeamLead) {
          requests.push(projectApi.getAll());
        }
        const [bugData, projectData] = await Promise.all(requests);
        if (!active) return;
        setBugs(Array.isArray(bugData) ? bugData : []);
        if (Array.isArray(projectData)) {
          setProjectCount(projectData.length);
        }
      } catch (err) {
        if (active) {
          setError(extractErrorMessage(err, 'Failed to load dashboard metrics.'));
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadDashboard();
    return () => {
      active = false;
    };
  }, [isAdmin, isTeamLead]);

  const metrics = useMemo(() => {
    const total = bugs.length;
    const open = bugs.filter((b) => b.status === 'OPEN').length;
    const inProgress = bugs.filter((b) => b.status === 'IN_PROGRESS').length;
    const fixed = bugs.filter((b) => b.status === 'FIXED').length;
    const critical = bugs.filter((b) => b.priority === 'CRITICAL' || b.severity === 'CRITICAL').length;

    const priorityCounts = PRIORITIES.map((priority) => {
      const count = bugs.filter((b) => b.priority === priority).length;
      const percent = total > 0 ? Math.round((count / total) * 100) : 0;
      return { key: priority, count, percent };
    });

    const statusCounts = BUG_STATUSES.map((status) => {
      const count = bugs.filter((b) => b.status === status).length;
      const percent = total > 0 ? Math.round((count / total) * 100) : 0;
      return { key: status, count, percent };
    });

    const recentBugs = [...bugs]
      .sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
      .slice(0, 6);

    return { total, open, inProgress, fixed, critical, priorityCounts, statusCounts, recentBugs };
  }, [bugs]);

  return (
    <Layout title="Dashboard">
      <div className="page-header">
        <div>
          <h1 className="page-title">Welcome back, {user?.fullName}</h1>
          <p className="page-subtitle">
            {isAdmin && 'Organization-wide bug tracking and project overview.'}
            {isTeamLead && 'Summary of bugs and projects under your leadership.'}
            {!isAdmin && !isTeamLead && 'Overview of bugs currently assigned to you.'}
            {projectCount !== null ? ` Managing ${projectCount} accessible project${projectCount === 1 ? '' : 's'}.` : ''}
          </p>
        </div>
        <div className="header-actions">
          <Link to="/bugs" className="btn btn-secondary">
            View All Bugs
          </Link>
          {(isAdmin || isTeamLead) && (
            <Link to="/bugs/new" className="btn btn-primary">
              + Report Bug
            </Link>
          )}
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <LoadingSpinner label="Loading live dashboard data..." />
      ) : (
        <>
          <section className="kpi-grid">
            <div className="kpi-card kpi-total">
              <div className="kpi-label">Total Bugs</div>
              <div className="kpi-value">{metrics.total}</div>
              <div className="kpi-hint">Accessible tickets</div>
            </div>
            <div className="kpi-card kpi-open">
              <div className="kpi-label">Open Bugs</div>
              <div className="kpi-value">{metrics.open}</div>
              <div className="kpi-hint">Awaiting triage or start</div>
            </div>
            <div className="kpi-card kpi-progress">
              <div className="kpi-label">In Progress</div>
              <div className="kpi-value">{metrics.inProgress}</div>
              <div className="kpi-hint">Actively being resolved</div>
            </div>
            <div className="kpi-card kpi-fixed">
              <div className="kpi-label">Fixed Bugs</div>
              <div className="kpi-value">{metrics.fixed}</div>
              <div className="kpi-hint">Ready for verification</div>
            </div>
            <div className="kpi-card kpi-critical">
              <div className="kpi-label">Critical Bugs</div>
              <div className="kpi-value">{metrics.critical}</div>
              <div className="kpi-hint">Critical priority or severity</div>
            </div>
          </section>

          <section className="dashboard-grid">
            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Priority Distribution</h3>
                <span className="kpi-hint">{metrics.total} total</span>
              </div>
              <div className="bar-list">
                {metrics.priorityCounts.map((item) => (
                  <div key={item.key}>
                    <div className="bar-row-header">
                      <span>{formatEnumLabel(item.key)}</span>
                      <span>
                        {item.count} ({item.percent}%)
                      </span>
                    </div>
                    <div className="bar-track">
                      <div
                        className={`bar-fill priority-${item.key.toLowerCase()}`}
                        style={{ width: `${item.percent}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="card-title">Bug Status Overview</h3>
                <span className="kpi-hint">Lifecycle breakdown</span>
              </div>
              <div className="bar-list">
                {metrics.statusCounts.map((item) => (
                  <div key={item.key}>
                    <div className="bar-row-header">
                      <span>{formatEnumLabel(item.key)}</span>
                      <span>
                        {item.count} ({item.percent}%)
                      </span>
                    </div>
                    <div className="bar-track">
                      <div
                        className={`bar-fill status-${item.key.toLowerCase()}`}
                        style={{ width: `${item.percent}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </section>

          <section className="card">
            <div className="card-header">
              <h3 className="card-title">Recent Bugs</h3>
              <Link to="/bugs" className="table-link">
                See all bugs &rarr;
              </Link>
            </div>

            {metrics.recentBugs.length === 0 ? (
              <div className="empty-state">
                <h3>No bugs found</h3>
                <p>Bugs accessible to your account will appear here.</p>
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
                      <th>Assignee</th>
                      <th>Created</th>
                    </tr>
                  </thead>
                  <tbody>
                    {metrics.recentBugs.map((bug) => (
                      <tr key={bug.id}>
                        <td>#{bug.id}</td>
                        <td>
                          <Link to={`/bugs/${bug.id}`} className="table-link">
                            {bug.title}
                          </Link>
                        </td>
                        <td>{bug.project?.name || '—'}</td>
                        <td>
                          <StatusBadge type="status" value={bug.status} />
                        </td>
                        <td>
                          <StatusBadge type="priority" value={bug.priority} />
                        </td>
                        <td>{bug.assignedTo?.fullName || 'Unassigned'}</td>
                        <td>{formatDateTime(bug.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </Layout>
  );
}
