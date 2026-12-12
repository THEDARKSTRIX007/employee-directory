import type { Employee, EmployeeInput, FieldErrors, Filters } from '../types';

/** Error thrown for any non-2xx response, carrying the backend's per-field messages. */
export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
    public readonly fieldErrors: FieldErrors = {},
    /** Machine-readable reason, e.g. 'STALE_VERSION' or 'DUPLICATE_VALUE'. */
    public readonly code?: string,
  ) {
    super(message);
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, {
      ...init,
      headers: { 'Content-Type': 'application/json', ...init.headers },
    });
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') throw err;
    throw new ApiError(0, "Can't reach the server. Check that the backend is running.");
  }

  if (!response.ok) {
    // The backend always returns { message, fieldErrors }, but be defensive (e.g. a proxy error page).
    const body = await response.json().catch(() => null);
    throw new ApiError(
      response.status,
      body?.message ?? `Request failed (${response.status})`,
      body?.fieldErrors ?? {},
      body?.code,
    );
  }
  return response.json() as Promise<T>;
}

export const api = {
  listEmployees(filters: Filters, signal?: AbortSignal): Promise<Employee[]> {
    const params = new URLSearchParams();
    if (filters.search.trim()) params.set('search', filters.search.trim());
    if (filters.department) params.set('department', filters.department);
    if (filters.status) params.set('status', filters.status);
    const query = params.toString();
    return request(`/api/employees${query ? `?${query}` : ''}`, { signal });
  },

  getEmployee(id: number): Promise<Employee> {
    return request(`/api/employees/${id}`);
  },

  listDepartments(): Promise<string[]> {
    return request('/api/departments');
  },

  createEmployee(input: EmployeeInput): Promise<Employee> {
    return request('/api/employees', { method: 'POST', body: JSON.stringify(input) });
  },

  updateEmployee(id: number, input: EmployeeInput): Promise<Employee> {
    return request(`/api/employees/${id}`, { method: 'PUT', body: JSON.stringify(input) });
  },

  deactivateEmployee(id: number): Promise<Employee> {
    return request(`/api/employees/${id}/deactivate`, { method: 'PATCH' });
  },
};
