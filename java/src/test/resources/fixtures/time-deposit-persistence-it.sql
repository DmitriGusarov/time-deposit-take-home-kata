-- Test data owned by TimeDepositPersistenceAdapterIT.
-- Rows are inserted out of id order, so the ordering assertions cannot pass by insertion order.
--   deposit 3: one withdrawal
--   deposit 1: two withdrawals, inserted in reverse id order
--   deposit 2: no withdrawals

INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
    (3, 'premium', 46, 3000.00),
    (1, 'basic',   45, 1000.00),
    (2, 'student', 31, 2000.00);

INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
    (12, 1,  20.00, DATE '2026-10-02'),
    (10, 1,  10.00, DATE '2026-10-01'),
    (11, 3, 300.00, DATE '2026-09-30');
