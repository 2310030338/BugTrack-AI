import { Link } from 'react-router-dom';
import Layout from '../components/Layout';

export default function UnauthorizedPage() {
  return (
    <Layout title="Access Denied">
      <div className="card empty-state">
        <h3>403 — Access Restricted</h3>
        <p>Your account role does not have permission to view this page.</p>
        <div style={{ marginTop: 16 }}>
          <Link to="/dashboard" className="btn btn-primary">
            Return to Dashboard
          </Link>
        </div>
      </div>
    </Layout>
  );
}
