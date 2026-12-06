import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { bugApi } from '../api/bugApi';
import { commentApi } from '../api/commentApi';
import { userApi } from '../api/userApi';
import ConfirmModal from '../components/ConfirmModal';
import Layout from '../components/Layout';
import LoadingSpinner from '../components/LoadingSpinner';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { BUG_STATUSES } from '../utils/constants';
import { extractErrorMessage, formatDateTime, formatEnumLabel } from '../utils/formatters';

export default function BugDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, isAdmin, isTeamLead } = useAuth();

  const [bug, setBug] = useState(null);
  const [comments, setComments] = useState([]);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [selectedStatus, setSelectedStatus] = useState('');
  const [developerIdInput, setDeveloperIdInput] = useState('');
  const [newComment, setNewComment] = useState('');

  const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);
  const [isAssigning, setIsAssigning] = useState(false);
  const [isCommenting, setIsCommenting] = useState(false);
  const [showDeleteBug, setShowDeleteBug] = useState(false);
  const [isDeletingBug, setIsDeletingBug] = useState(false);
  const [deleteCommentTarget, setDeleteCommentTarget] = useState(null);
  const [isDeletingComment, setIsDeletingComment] = useState(false);

  const loadDetails = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [bugData, commentData] = await Promise.all([
        bugApi.getById(id),
        commentApi.getByBugId(id)
      ]);
      setBug(bugData);
      setSelectedStatus(bugData.status || 'OPEN');
      setDeveloperIdInput(bugData.assignedTo?.id ? String(bugData.assignedTo.id) : '');
      setComments(Array.isArray(commentData) ? commentData : []);

      if (isAdmin) {
        const userList = await userApi.getAll();
        setUsers(Array.isArray(userList) ? userList : []);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load bug details.'));
    } finally {
      setLoading(false);
    }
  }, [id, isAdmin]);

  useEffect(() => {
    loadDetails();
  }, [loadDetails]);

  const handleStatusUpdate = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');
    setIsUpdatingStatus(true);
    try {
      const updated = await bugApi.updateStatus(id, selectedStatus);
      setBug(updated);
      setNotice(`Status updated to ${formatEnumLabel(updated.status)}.`);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to update status.'));
    } finally {
      setIsUpdatingStatus(false);
    }
  };

  const handleAssignDeveloper = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');
    if (!developerIdInput) {
      setError('Please select or enter a developer ID.');
      return;
    }
    setIsAssigning(true);
    try {
      const updated = await bugApi.assign(id, Number(developerIdInput));
      setBug(updated);
      setNotice(`Bug assigned to ${updated.assignedTo?.fullName || `User #${developerIdInput}`}.`);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to assign developer.'));
    } finally {
      setIsAssigning(false);
    }
  };

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!newComment.trim()) return;
    setError('');
    setNotice('');
    setIsCommenting(true);
    try {
      const created = await commentApi.createForBug(id, {
        userId: user.id,
        content: newComment.trim()
      });
      setComments((prev) => [...prev, created]);
      setNewComment('');
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to post comment.'));
    } finally {
      setIsCommenting(false);
    }
  };

  const confirmDeleteBug = async () => {
    setIsDeletingBug(true);
    try {
      await bugApi.remove(id);
      navigate('/bugs', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete bug.'));
      setShowDeleteBug(false);
    } finally {
      setIsDeletingBug(false);
    }
  };

  const confirmDeleteComment = async () => {
    if (!deleteCommentTarget) return;
    setIsDeletingComment(true);
    try {
      await commentApi.remove(deleteCommentTarget.id);
      setComments((prev) => prev.filter((c) => c.id !== deleteCommentTarget.id));
      setDeleteCommentTarget(null);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete comment.'));
    } finally {
      setIsDeletingComment(false);
    }
  };

  return (
    <Layout title={bug ? `Bug #${bug.id}` : 'Bug Details'}>
      <div className="page-header">
        <div>
          <h1 className="page-title">{bug ? `#${bug.id} — ${bug.title}` : 'Bug Details'}</h1>
          <p className="page-subtitle">
            {bug?.project?.name ? `Project: ${bug.project.name}` : 'Ticket details and discussion'}
          </p>
        </div>
        <div className="header-actions">
          <Link to="/bugs" className="btn btn-secondary">
            &larr; Back to Bugs
          </Link>
          {bug && (isAdmin || isTeamLead) && (
            <>
              <Link to={`/bugs/${bug.id}/edit`} className="btn btn-secondary">
                Edit Bug
              </Link>
              <button type="button" className="btn btn-danger" onClick={() => setShowDeleteBug(true)}>
                Delete
              </button>
            </>
          )}
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {notice && <div className="alert alert-success">{notice}</div>}

      {loading ? (
        <LoadingSpinner label="Loading bug details..." />
      ) : !bug ? (
        <div className="card empty-state">
          <h3>Bug not available</h3>
          <p>The requested ticket could not be loaded or you do not have access.</p>
        </div>
      ) : (
        <div className="detail-grid">
          <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
            <section className="card">
              <div className="card-header">
                <h3 className="card-title">Description</h3>
                <div className="table-actions">
                  <StatusBadge type="status" value={bug.status} />
                  <StatusBadge type="priority" value={bug.priority} />
                  <StatusBadge type="severity" value={bug.severity} />
                </div>
              </div>
              <p style={{ margin: 0, whiteSpace: 'pre-wrap' }}>{bug.description}</p>
            </section>

            <section className="card">
              <div className="card-header">
                <h3 className="card-title">Comments ({comments.length})</h3>
              </div>

              {comments.length === 0 ? (
                <div className="empty-state" style={{ padding: '20px 10px' }}>
                  <p style={{ margin: 0 }}>No comments yet. Start the discussion below.</p>
                </div>
              ) : (
                <div className="comment-list">
                  {comments.map((comment) => {
                    const canDelete = isAdmin || isTeamLead || comment.user?.id === user?.id;
                    return (
                      <div key={comment.id} className="comment-item">
                        <div className="comment-header">
                          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                            <span className="comment-author">{comment.user?.fullName || 'Unknown User'}</span>
                            {comment.user?.role && <StatusBadge type="role" value={comment.user.role} />}
                          </div>
                          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                            <span className="comment-time">{formatDateTime(comment.createdAt)}</span>
                            {canDelete && (
                              <button
                                type="button"
                                className="btn btn-danger btn-sm"
                                onClick={() => setDeleteCommentTarget(comment)}
                              >
                                Delete
                              </button>
                            )}
                          </div>
                        </div>
                        <p className="comment-body">{comment.content}</p>
                      </div>
                    );
                  })}
                </div>
              )}

              <form onSubmit={handleAddComment}>
                <div className="form-group">
                  <label className="form-label" htmlFor="new-comment">Add Comment</label>
                  <textarea
                    id="new-comment"
                    className="form-control"
                    placeholder="Share investigation notes, fix details, or status updates..."
                    value={newComment}
                    onChange={(e) => setNewComment(e.target.value)}
                    required
                  />
                </div>
                <div className="form-actions">
                  <button type="submit" className="btn btn-primary" disabled={isCommenting}>
                    {isCommenting ? 'Posting...' : 'Post Comment'}
                  </button>
                </div>
              </form>
            </section>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
            <section className="card">
              <div className="card-header">
                <h3 className="card-title">Ticket Metadata</h3>
              </div>
              <div className="meta-list">
                <div className="meta-item">
                  <span className="meta-key">Category</span>
                  <span className="meta-val">{formatEnumLabel(bug.category)}</span>
                </div>
                <div className="meta-item">
                  <span className="meta-key">Project</span>
                  <span className="meta-val">{bug.project?.name || '—'}</span>
                </div>
                <div className="meta-item">
                  <span className="meta-key">Reported By</span>
                  <span className="meta-val">{bug.reportedBy?.fullName || '—'}</span>
                </div>
                <div className="meta-item">
                  <span className="meta-key">Assigned To</span>
                  <span className="meta-val">{bug.assignedTo?.fullName || 'Unassigned'}</span>
                </div>
                <div className="meta-item">
                  <span className="meta-key">Created</span>
                  <span className="meta-val">{formatDateTime(bug.createdAt)}</span>
                </div>
                <div className="meta-item" style={{ borderBottom: 'none', paddingBottom: 0 }}>
                  <span className="meta-key">Last Updated</span>
                  <span className="meta-val">{formatDateTime(bug.updatedAt)}</span>
                </div>
              </div>
            </section>

            <section className="card">
              <div className="card-header">
                <h3 className="card-title">Update Status</h3>
              </div>
              <form onSubmit={handleStatusUpdate}>
                <div className="form-group" style={{ marginBottom: 12 }}>
                  <label className="form-label" htmlFor="detail-status">Lifecycle Status</label>
                  <select
                    id="detail-status"
                    className="form-control"
                    value={selectedStatus}
                    onChange={(e) => setSelectedStatus(e.target.value)}
                  >
                    {BUG_STATUSES.map((s) => (
                      <option key={s} value={s}>{formatEnumLabel(s)}</option>
                    ))}
                  </select>
                </div>
                <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={isUpdatingStatus}>
                  {isUpdatingStatus ? 'Updating...' : 'Update Status'}
                </button>
              </form>
            </section>

            {(isAdmin || isTeamLead) && (
              <section className="card">
                <div className="card-header">
                  <h3 className="card-title">Assign Developer</h3>
                </div>
                <form onSubmit={handleAssignDeveloper}>
                  <div className="form-group" style={{ marginBottom: 12 }}>
                    <label className="form-label" htmlFor="detail-assign">
                      {isAdmin ? 'Select User' : 'Developer User ID'}
                    </label>
                    {isAdmin ? (
                      <select
                        id="detail-assign"
                        className="form-control"
                        value={developerIdInput}
                        onChange={(e) => setDeveloperIdInput(e.target.value)}
                        required
                      >
                        <option value="">Choose developer...</option>
                        {users.map((u) => (
                          <option key={u.id} value={u.id}>
                            {u.fullName} ({formatEnumLabel(u.role)})
                          </option>
                        ))}
                      </select>
                    ) : (
                      <input
                        id="detail-assign"
                        type="number"
                        min="1"
                        className="form-control"
                        placeholder="Enter Developer User ID"
                        value={developerIdInput}
                        onChange={(e) => setDeveloperIdInput(e.target.value)}
                        required
                      />
                    )}
                  </div>
                  <button type="submit" className="btn btn-secondary" style={{ width: '100%' }} disabled={isAssigning}>
                    {isAssigning ? 'Assigning...' : 'Assign Developer'}
                  </button>
                </form>
              </section>
            )}
          </div>
        </div>
      )}

      <ConfirmModal
        isOpen={showDeleteBug}
        title="Delete Bug"
        message={`Delete bug #${bug?.id} ("${bug?.title}") permanently?`}
        confirmLabel="Delete Bug"
        isBusy={isDeletingBug}
        onConfirm={confirmDeleteBug}
        onCancel={() => setShowDeleteBug(false)}
      />

      <ConfirmModal
        isOpen={Boolean(deleteCommentTarget)}
        title="Delete Comment"
        message="Are you sure you want to delete this comment?"
        confirmLabel="Delete Comment"
        isBusy={isDeletingComment}
        onConfirm={confirmDeleteComment}
        onCancel={() => setDeleteCommentTarget(null)}
      />
    </Layout>
  );
}
