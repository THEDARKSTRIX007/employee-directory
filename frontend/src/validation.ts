import type { EmployeeInput, FieldErrors } from './types';

// Mirrors the backend rules so users get instant feedback. The backend still re-checks
// everything (and is the only place uniqueness can be checked).
const EMPLOYEE_ID = /^[A-Za-z0-9-]{3,20}$/;
const EMAIL = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

function isRealDate(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const date = new Date(`${value}T00:00:00Z`);
  return !Number.isNaN(date.getTime()) && date.toISOString().startsWith(value);
}

export function validateEmployee(input: EmployeeInput): FieldErrors {
  const errors: FieldErrors = {};
  const employeeId = input.employeeId.trim();
  const email = input.email.trim();

  if (!employeeId) errors.employeeId = 'Employee ID is required';
  else if (!EMPLOYEE_ID.test(employeeId)) errors.employeeId = 'Employee ID must be 3-20 letters, digits or hyphens';

  if (!input.firstName.trim()) errors.firstName = 'First name is required';
  else if (input.firstName.trim().length > 100) errors.firstName = 'First name must be at most 100 characters';

  if (!input.lastName.trim()) errors.lastName = 'Last name is required';
  else if (input.lastName.trim().length > 100) errors.lastName = 'Last name must be at most 100 characters';

  if (!email) errors.email = 'Email is required';
  else if (!EMAIL.test(email)) errors.email = 'Email must be a valid email address';

  if (!input.department) errors.department = 'Department is required';

  if (!input.dateOfJoining) errors.dateOfJoining = 'Date of joining is required';
  else if (!isRealDate(input.dateOfJoining)) errors.dateOfJoining = 'Date of joining must be a valid date';

  if (!input.status) errors.status = 'Status is required';

  return errors;
}
