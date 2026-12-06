import { formatEnumLabel } from '../utils/formatters';

export default function StatusBadge({ type = 'status', value }) {
  if (!value) {
    return <span className="badge badge-low">—</span>;
  }
  const normalized = value.toString().toLowerCase();
  const prefix = type === 'role' ? 'badge-role-' : 'badge-';
  return <span className={`badge ${prefix}${normalized}`}>{formatEnumLabel(value)}</span>;
}
