import { useCallback, useEffect, useRef, useState } from 'react';
import { api, ApiError } from './api/client';
import { ConfirmDeactivate } from './components/ConfirmDeactivate';
import { EmployeeForm } from './components/EmployeeForm';
import { EmployeeTable } from './components/EmployeeTable';
import { Toasts, type Toast } from './components/Toasts';
import type { Employee, EmployeeInput, Filters } from './types';

const NO_FILTERS: Filters = { search: '', department: '', status: '' };

/** Delays a value so we don't call the API on every keystroke. */
function useDebounced<T>(value: T, ms: number): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), ms);
    return () => clearTimeout(t);
  }, [value, ms]);
  return debounced;
}

export default function App() {
  const [filters, setFilters] = useState<Filters>(NO_FILTERS);
  const [employees, setEmployees] = useState<Employee[]>([]);
  const [departments, setDepartments] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  // Which dialog is open: the form (null employee = add) or the deactivate confirmation.
  const [editing, setEditing] = useState<Employee | null | undefined>(undefined);
  const [deactivating, setDeactivating] = useState<Employee | null>(null);

  const [toasts, setToasts] = useState<Toast[]>([]);
  const toastId = useRef(0);

  const debouncedSearch = useDebounced(filters.search, 300);
  const hasFilters = filters.search !== '' || filters.department !== '' || filters.status !== '';

  const notify = useCallback((kind: Toast['kind'], message: string) => {
    const id = ++toastId.current;
    setToasts((t) => [...t, { id, kind, message }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 4000);
  }, []);

  useEffect(() => {
    api.listDepartments()
      .then(setDepartments)
      .catch(() => setDepartments([]));
  }, []);

  // Reload the list whenever filters change. Aborting the previous request means a slow,
  // older response can never overwrite the results of a newer search.
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setLoadError(null);
    api.listEmployees({ ...filters, search: debouncedSearch }, controller.signal)
      .then((data) => {
        setEmployees(data);
        setLoading(false);
      })
      .catch((err) => {
        if (controller.signal.aborted) return;
        setLoadError(err instanceof ApiError ? err.message : 'Could not load employees.');
        setLoading(false);
      });
    return () => controller.abort();
    // filters.search is deliberately excluded: debouncedSearch drives text searches.
  }, [debouncedSearch, filters.department, filters.status, reloadKey]);

  const reload = () => setReloadKey((k) => k + 1);

  const save = async (input: EmployeeInput) => {
    // Errors are thrown on to the form, which shows them next to the fields.
    if (editing) {
      const updated = await api.updateEmployee(editing.id, input);
      notify('success', `Saved changes to ${updated.fullName}`);
    } else {
      const created = await api.createEmployee(input);
      notify('success', `Added ${created.fullName}`);
    }
    setEditing(undefined);
    reload();
  };

  const deactivate = async () => {
    if (!deactivating) return;
    try {
      const updated = await api.deactivateEmployee(deactivating.id);
      notify('success', `${updated.fullName} has been deactivated`);
      setDeactivating(null);
      reload();
    } catch (err) {
      notify('error', err instanceof ApiError ? err.message : 'Could not deactivate the employee.');
    }
  };

  const activeCount = employees.filter((e) => e.status === 'ACTIVE').length;

  return (
    <div className="page">
      <header className="page-header">
        <div>
          <h1>Employee Directory</h1>
          <p className="muted">
            {loading && employees.length === 0
              ? 'Loading…'
              : `${employees.length} ${employees.length === 1 ? 'employee' : 'employees'} shown · ${activeCount} active`}
          </p>
        </div>
        <button className="button button-primary" onClick={() => setEditing(null)}>
          + Add employee
        </button>
      </header>

      <section className="toolbar" aria-label="Search and filters">
        <input
          className="search"
          type="search"
          placeholder="Search by name or email"
          value={filters.search}
          onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
          aria-label="Search by name or email"
        />
        <select
          value={filters.department}
          onChange={(e) => setFilters((f) => ({ ...f, department: e.target.value }))}
          aria-label="Filter by department"
        >
          <option value="">All departments</option>
          {departments.map((d) => (
            <option key={d} value={d}>
              {d}
            </option>
          ))}
        </select>
        <select
          value={filters.status}
          onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value as Filters['status'] }))}
          aria-label="Filter by status"
        >
          <option value="">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>
        {hasFilters && (
          <button className="link-button" onClick={() => setFilters(NO_FILTERS)}>
            Clear filters
          </button>
        )}
      </section>

      <main className="card">
        {loadError ? (
          <div className="state">
            <p className="state-title">Couldn't load employees</p>
            <p className="muted">{loadError}</p>
            <button className="button" onClick={reload}>
              Try again
            </button>
          </div>
        ) : loading && employees.length === 0 ? (
          <div className="state" aria-busy="true">
            <span className="spinner" aria-hidden="true" />
            <p className="muted">Loading employees…</p>
          </div>
        ) : employees.length === 0 ? (
          <div className="state">
            <p className="state-title">{hasFilters ? 'No employees match your search' : 'No employees yet'}</p>
            <p className="muted">
              {hasFilters ? 'Try a different name, email or department.' : 'Add your first employee to get started.'}
            </p>
            {hasFilters ? (
              <button className="button" onClick={() => setFilters(NO_FILTERS)}>
                Clear filters
              </button>
            ) : (
              <button className="button button-primary" onClick={() => setEditing(null)}>
                + Add employee
              </button>
            )}
          </div>
        ) : (
          <div className={`table-wrap ${loading ? 'is-refreshing' : ''}`} aria-busy={loading}>
            {loading && <span className="spinner refresh-spinner" aria-label="Refreshing" />}
            <EmployeeTable employees={employees} onEdit={setEditing} onDeactivate={setDeactivating} />
          </div>
        )}
      </main>

      {editing !== undefined && (
        <EmployeeForm
          employee={editing}
          departments={departments}
          onSave={save}
          onClose={() => setEditing(undefined)}
        />
      )}

      {deactivating && (
        <ConfirmDeactivate
          employee={deactivating}
          onConfirm={deactivate}
          onCancel={() => setDeactivating(null)}
        />
      )}

      <Toasts toasts={toasts} onDismiss={(id) => setToasts((t) => t.filter((x) => x.id !== id))} />
    </div>
  );
}
