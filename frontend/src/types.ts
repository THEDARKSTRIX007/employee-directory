export type EmployeeStatus = 'ACTIVE' | 'INACTIVE';

export interface Employee {
  id: number;
  employeeId: string;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string;
  department: string;
  dateOfJoining: string; // YYYY-MM-DD
  status: EmployeeStatus;
  /** Optimistic-locking version; sent back on update. */
  version: number;
}

/** What the add/edit form sends to the API. */
export interface EmployeeInput {
  employeeId: string;
  firstName: string;
  lastName: string;
  email: string;
  department: string;
  dateOfJoining: string;
  status: EmployeeStatus;
  /** Only set when editing: the version the form was loaded from. */
  version?: number;
}

export type FieldErrors = Partial<Record<keyof EmployeeInput, string>>;

export interface Filters {
  search: string;
  department: string;
  status: '' | EmployeeStatus;
}
