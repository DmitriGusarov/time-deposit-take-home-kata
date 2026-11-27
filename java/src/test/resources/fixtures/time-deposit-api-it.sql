-- Test data owned by TimeDepositApiIT; independent of the demo seed in db/migration/V2,
-- so the demo data can change without breaking the test.
-- The interest rules are pinned by TimeDepositCalculatorCharacterizationTest; end to end only needs
-- a deposit that accrues and one that does not, one with several withdrawals and one with none:
--   1  basic  45 days, two withdrawals -> earns 1%/12
--   2  basic  30 days, no withdrawals  -> grace period: no interest yet

INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
    (1, 'basic', 45, 1000.00),
    (2, 'basic', 30, 2500.00);

INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
    (1, 1, 100.00, DATE '2026-09-15'),
    (2, 1,  50.00, DATE '2026-10-01');
