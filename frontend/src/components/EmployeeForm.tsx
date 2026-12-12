import { useState, type FormEvent } from 'react';
import { api, ApiError } from '../api/client';
import type { Employee, EmployeeInput, FieldErrors } from '../types';
import { validateEmployee } from '../validation';
import { Modal } from './Modal';

interface Props {
  /** The employee being edited, or null when adding a new one. */
  employee: Employee | null;
  departments: string[];
  onSave: (input: EmployeeInput) => Promise<void>;
  onClose: () => void;
}

const EMPTY: EmployeeInput = {
  employeeId: '',
  firstName: '',
  lastName: '',
  email: '',
  department: '',
  dateOfJoining: '',
  status: 'ACTIVE',
};

function toInput(e: Employee): EmployeeInput {
  const { employeeId, firstName, lastName, email, department, dateOfJoining, status, version } = e;
  return { employeeId, firstName, lastName, email, department, dateOfJoining, status, version };
}

export function EmployeeForm({ employee, departments, onSave, onClose }: Props) {
  const [values, setValues] = useState<EmployeeInput>(employee ? toInput(employee) : EMPTY);
  const [errors, setErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  // Set when the server says someone else saved this employee after the form was opened.
  const [stale, setStale] = useState(false);

  const set = <K extends keyof EmployeeInput>(field: K, value: EmployeeInput[K]) => {
    setValues((v) => ({ ...v, [field]: value }));
    // Clear a field's error as soon as the user starts fixing it.
    if (errors[field]) setErrors((e) => ({ ...e, [field]: undefined }));
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);

    const clientErrors = validateEmployee(values);
    if (Object.keys(clientErrors).length > 0) {
      setErrors(clientErrors);
      return;
    }

    setSaving(true);
    try {
      await onSave(values);
    } catch (err) {
      if (err instanceof ApiError) {
        // Server-side errors (e.g. "Email is already in use") land on the matching field.
        setErrors(err.fieldErrors);
        setFormError(err.message);
        setStale(err.code === 'STALE_VERSION');
      } else {
        setFormError('Something went wrong. Please try again.');
      }
    } finally {
      setSaving(false);
    }
  };

  /** Replaces the form with the latest saved copy, discarding this user's unsaved edits. */
  const loadLatest = async () => {
    if (!employee) return;
    setSaving(true);
    try {
      const latest = await api.getEmployee(employee.id);
      setValues(toInput(latest));
      setErrors({});
      setFormError(null);
      setStale(false);
    } catch (err) {
      setFormError(err instanceof ApiError ? err.message : 'Could not load the latest details.');
    } finally {
      setSaving(false);
    }
  };

  const field = (name: keyof EmployeeInput, label: string, input: JSX.Element) => (
    <div className={`field ${errors[name] ? 'field-invalid' : ''}`}>
      <label htmlFor={name}>
        {label} <span className="required" aria-hidden="true">*</span>
      </label>
      {input}
      {errors[name] && (
        <p className="field-error" id={`${name}-error`}>
          {errors[name]}
        </p>
      )}
    </div>
  );

  const describedBy = (name: keyof EmployeeInput) => (errors[name] ? `${name}-error` : undefined);

  return (
    <Modal title={employee ? `Edit ${employee.fullName}` : 'Add employee'} onClose={onClose} busy={saving}>
      <form onSubmit={submit} noValidate>
        <div className="modal-body">
          {formError && (
            <div className="alert alert-error" role="alert">
              {formError}
              {stale && (
                <div className="alert-actions">
                  <button type="button" className="button" onClick={loadLatest} disabled={saving}>
                    Load latest details
                  </button>
                </div>
              )}
            </div>
          )}

          <div className="grid-2">
            {field(
              'employeeId',
              'Employee ID',
              <input
                id="employeeId"
                value={values.employeeId}
                onChange={(e) => set('employeeId', e.target.value)}
                placeholder="EMP011"
                autoFocus
                aria-invalid={!!errors.employeeId}
                aria-describedby={describedBy('employeeId')}
              />,
            )}
            {field(
              'email',
              'Email',
              <input
                id="email"
                type="email"
                value={values.email}
                onChange={(e) => set('email', e.target.value)}
                placeholder="name@example.com"
                aria-invalid={!!errors.email}
                aria-describedby={describedBy('email')}
              />,
            )}
            {field(
              'firstName',
              'First name',
              <input
                id="firstName"
                value={values.firstName}
                onChange={(e) => set('firstName', e.target.value)}
                aria-invalid={!!errors.firstName}
                aria-describedby={describedBy('firstName')}
              />,
            )}
            {field(
              'lastName',
              'Last name',
              <input
                id="lastName"
                value={values.lastName}
                onChange={(e) => set('lastName', e.target.value)}
                aria-invalid={!!errors.lastName}
                aria-describedby={describedBy('lastName')}
              />,
            )}
            {field(
              'department',
              'Department',
              <select
                id="department"
                value={values.department}
                onChange={(e) => set('department', e.target.value)}
                aria-invalid={!!errors.department}
                aria-describedby={describedBy('department')}
              >
                <option value="">Select a department</option>
                {departments.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>,
            )}
            {field(
              'dateOfJoining',
              'Date of joining',
              <input
                id="dateOfJoining"
                type="date"
                value={values.dateOfJoining}
                onChange={(e) => set('dateOfJoining', e.target.value)}
                aria-invalid={!!errors.dateOfJoining}
                aria-describedby={describedBy('dateOfJoining')}
              />,
            )}
            {field(
              'status',
              'Status',
              <select
                id="status"
                value={values.status}
                onChange={(e) => set('status', e.target.value as EmployeeInput['status'])}
                aria-invalid={!!errors.status}
                aria-describedby={describedBy('status')}
              >
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>,
            )}
          </div>
        </div>

        <div className="modal-footer">
          <button type="button" className="button" onClick={onClose} disabled={saving}>
            Cancel
          </button>
          <button type="submit" className="button button-primary" disabled={saving}>
            {saving ? <span className="spinner spinner-light" aria-hidden="true" /> : null}
            {saving ? 'Saving…' : employee ? 'Save changes' : 'Add employee'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
