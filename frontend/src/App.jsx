import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute';
import { AuthProvider } from './context/AuthContext';
import BugDetailsPage from './pages/BugDetailsPage';
import BugFormPage from './pages/BugFormPage';
import BugsPage from './pages/BugsPage';
import DashboardPage from './pages/DashboardPage';
import LoginPage from './pages/LoginPage';
import ProjectsPage from './pages/ProjectsPage';
import RegisterPage from './pages/RegisterPage';
import UnauthorizedPage from './pages/UnauthorizedPage';
import UsersPage from './pages/UsersPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          <Route
            path="/dashboard"
            element={
              <ProtectedRoute>
                <DashboardPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/bugs"
            element={
              <ProtectedRoute>
                <BugsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/bugs/new"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'TEAM_LEAD']}>
                <BugFormPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/bugs/:id"
            element={
              <ProtectedRoute>
                <BugDetailsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/bugs/:id/edit"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'TEAM_LEAD']}>
                <BugFormPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/projects"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'TEAM_LEAD']}>
                <ProjectsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <UsersPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/unauthorized"
            element={
              <ProtectedRoute>
                <UnauthorizedPage />
              </ProtectedRoute>
            }
          />

          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
