-- Sample data: 10 employees across 4 departments, including inactive ones.
INSERT INTO employee (employee_id, first_name, last_name, email, department, date_of_joining, status) VALUES
    ('EMP001', 'Aarav',   'Sharma',  'aarav.sharma@example.com',   'Engineering', DATE '2025-04-15', 'ACTIVE'),
    ('EMP002', 'Diya',    'Patel',   'diya.patel@example.com',     'Engineering', DATE '2024-11-01', 'ACTIVE'),
    ('EMP003', 'Kabir',   'Mehta',   'kabir.mehta@example.com',    'Engineering', DATE '2023-07-10', 'INACTIVE'),
    ('EMP004', 'Ananya',  'Iyer',    'ananya.iyer@example.com',    'Human Resources', DATE '2024-02-19', 'ACTIVE'),
    ('EMP005', 'Rohan',   'Verma',   'rohan.verma@example.com',    'Human Resources', DATE '2022-09-05', 'ACTIVE'),
    ('EMP006', 'Ishita',  'Reddy',   'ishita.reddy@example.com',   'Finance',     DATE '2025-01-06', 'ACTIVE'),
    ('EMP007', 'Vihaan',  'Gupta',   'vihaan.gupta@example.com',   'Finance',     DATE '2021-12-13', 'INACTIVE'),
    ('EMP008', 'Meera',   'Nair',    'meera.nair@example.com',     'Sales',       DATE '2025-06-02', 'ACTIVE'),
    ('EMP009', 'Arjun',   'Singh',   'arjun.singh@example.com',    'Sales',       DATE '2023-03-27', 'ACTIVE'),
    ('EMP010', 'Saanvi',  'Joshi',   'saanvi.joshi@example.com',   'Engineering', DATE '2025-08-18', 'ACTIVE');
