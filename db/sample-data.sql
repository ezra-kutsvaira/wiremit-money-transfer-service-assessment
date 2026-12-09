INSERT INTO customers (id, full_name, email, created_at) VALUES
     (1, 'Amara Ndlovu', 'amara.ndlovu@example.test', CURRENT_TIMESTAMP - INTERVAL '2 years'),
     (2, 'Tawanda Moyo', 'tawanda.moyo@example.test', CURRENT_TIMESTAMP - INTERVAL '1 year'),
     (3, 'Rudo Chikowore', 'rudo.chikowore@example.test', CURRENT_TIMESTAMP - INTERVAL '6 months');

INSERT INTO recipients (id, customer_id, full_name, email, created_at) VALUES
    (1, 1, 'Kuda Dube', 'kuda.dube@example.test', CURRENT_TIMESTAMP - INTERVAL '1 year'),
    (2, 1, 'Nyasha Mlambo', 'nyasha.mlambo@example.test', CURRENT_TIMESTAMP - INTERVAL '10 months'),
    (3, 2, 'Tariro Sibanda', 'tariro.sibanda@example.test', CURRENT_TIMESTAMP - INTERVAL '8 months'),
    (4, 2, 'Farai Zhou', 'farai.zhou@example.test', CURRENT_TIMESTAMP - INTERVAL '5 months');

-- Dates are relative to execution time so the pending query and monthly
-- aggregation return useful samples results whenever the seed is run.
INSERT INTO transfers
(id, customer_id, recipient_id, amount, fee, total, status, created_at)
VALUES
    (1, 1, 1, 100.00, 3.00, 103.00, 'PENDING',   CURRENT_TIMESTAMP - INTERVAL '2 hours'),
    (2, 1, 2,  50.00, 2.00,  52.00, 'PAID',      date_trunc('month', CURRENT_TIMESTAMP) + INTERVAL '1 day'),
    (3, 1, 1,  75.50, 2.27,  77.77, 'FAILED',    CURRENT_TIMESTAMP - INTERVAL '3 days'),
    (4, 1, 2, 200.00, 6.00, 206.00, 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '10 days'),
    (5, 2, 3, 300.00, 9.00, 309.00, 'PENDING',   CURRENT_TIMESTAMP - INTERVAL '90 minutes'),
    (6, 2, 4, 125.00, 3.75, 128.75, 'PAID',      CURRENT_TIMESTAMP - INTERVAL '2 days'),
    (7, 2, 3,  10.00, 2.00,  12.00, 'FAILED',    CURRENT_TIMESTAMP - INTERVAL '20 days'),
    (8, 2, 4, 999.99, 30.00, 1029.99, 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '40 days'),
    (9, 1, 1,  25.00, 2.00,  27.00, 'PAID',      CURRENT_TIMESTAMP - INTERVAL '2 months'),
    (10, 2, 3,  45.00, 2.00,  47.00, 'PENDING',  CURRENT_TIMESTAMP - INTERVAL '30 minutes');

-- Keep identity sequences in sync when explicit IDs are supplied.
SELECT setval(pg_get_serial_sequence('customers', 'id') , (SELECT MAX(id) FROM customers));
SELECT setval(pg_get_serial_sequence('recipients', 'id'), (SELECT MAX(id) FROM recipients));
SELECT setval(pg_get_serial_sequence('transfers', 'id'), (SELECT MAX(id) FROM transfers));
