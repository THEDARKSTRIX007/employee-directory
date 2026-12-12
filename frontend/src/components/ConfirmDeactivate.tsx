import { useState } from 'react';
import type { Employee } from '../types';
import { Modal } from './Modal';

interface Props {
  employee: Employee;
  onConfirm: () => Promise<void>;
  onCancel: () => void;
}

export function ConfirmDeactivate({ employee, onConfirm, onCancel }: Props) {
  const [busy, setBusy] = useState(false);

  const confirm = async () => {
    setBusy(true);
    try {
      await onConfirm();
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title="Deactivate employee?" onClose={onCancel} busy={busy} width={440}>
      <div className="modal-body">
        <p>
          <strong>{employee.fullName}</strong> ({employee.employeeId}) will be marked as inactive.
        </p>
        <p className="muted">
          Their record is kept, not deleted. You can make them active again by editing their status.
        </p>
      </div>
      <div className="modal-footer">
        <button className="button" onClick={onCancel} disabled={busy}>
          Cancel
        </button>
        <button className="button button-danger" onClick={confirm} disabled={busy} autoFocus>
          {busy ? <span className="spinner spinner-light" aria-hidden="true" /> : null}
          {busy ? 'Deactivating…' : 'Deactivate'}
        </button>
      </div>
    </Modal>
  );
}
