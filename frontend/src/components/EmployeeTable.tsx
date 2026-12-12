import type { Employee } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  employees: Employee[];
  onEdit: (e: Employee) => void;
  onDeactivate: (e: Employee) => void;
}

const dateFormat = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });

function formatDate(iso: string) {
  return dateFormat.format(new Date(`${iso}T00:00:00`));
}

export function EmployeeTable({ employees, onEdit, onDeactivate }: Props) {
  return (
    <table className="table">
      <thead>
        <tr>
          <th scope="col">Employee ID</th>
          <th scope="col">Full name</th>
          <th scope="col">Email</th>
          <th scope="col">Department</th>
          <th scope="col">Joined</th>
          <th scope="col">Status</th>
          <th scope="col" className="actions-col">
            <span className="sr-only">Actions</span>
          </th>
        </tr>
      </thead>
      <tbody>
        {employees.map((e) => (
          <tr key={e.id} className={e.status === 'INACTIVE' ? 'row-inactive' : undefined}>
            <td className="mono">{e.employeeId}</td>
            <td className="strong">{e.fullName}</td>
            <td>{e.email}</td>
            <td>{e.department}</td>
            <td className="nowrap">{formatDate(e.dateOfJoining)}</td>
            <td>
              <StatusBadge status={e.status} />
            </td>
            <td className="actions">
              <button className="link-button" onClick={() => onEdit(e)}>
                Edit
              </button>
              <button
                className="link-button link-danger"
                onClick={() => onDeactivate(e)}
                disabled={e.status === 'INACTIVE'}
                title={e.status === 'INACTIVE' ? 'Already inactive' : undefined}
              >
                Deactivate
              </button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
