import { NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Sidebar({ isOpen, onClose }) {
  const { isAdmin, isTeamLead } = useAuth();

  return (
    <aside className={`sidebar ${isOpen ? 'open' : ''}`}>
      <div className="sidebar-brand">
        <div className="brand-mark">BT</div>
        <div>
          <div className="brand-title">BugTrack AI</div>
          <div className="brand-subtitle">Issue Tracking Workspace</div>
        </div>
      </div>

      <nav className="sidebar-nav" onClick={onClose}>
        <div className="sidebar-section-label">Workspace</div>
        <NavLink to="/dashboard" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
          Dashboard
        </NavLink>
        <NavLink to="/bugs" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
          Bugs
        </NavLink>
        {(isAdmin || isTeamLead) && (
          <NavLink to="/bugs/new" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Report Bug
          </NavLink>
        )}

        {(isAdmin || isTeamLead) && (
          <>
            <div className="sidebar-section-label">Management</div>
            <NavLink to="/projects" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              Projects
            </NavLink>
          </>
        )}

        {isAdmin && (
          <NavLink to="/users" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Users
          </NavLink>
        )}
      </nav>

      <div className="sidebar-footer">
        <div>Backend API: Port 8082</div>
        <div>Role-Based Access Active</div>
      </div>
    </aside>
  );
}
