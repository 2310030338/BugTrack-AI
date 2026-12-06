export default function LoadingSpinner({ label = 'Loading...' }) {
  return (
    <div className="loading-box" role="status">
      <span className="spinner" aria-hidden="true" />
      <span>{label}</span>
    </div>
  );
}
