import type { EmployeeStatus } from '../types';

export function StatusBadge({ status }: { status: EmployeeStatus }) {
  const active = status === 'ACTIVE';
  return (
    <span className={`badge ${active ? 'badge-active' : 'badge-inactive'}`}>
      <span className="badge-dot" aria-hidden="true" />
      {active ? 'Active' : 'Inactive'}
    </span>
  );
}
