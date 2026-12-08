-- (a) Pending transfers created more than one hour ago.
SELECT
    t.id AS transfer_id,
    c.full_name AS customer_name,
    r.full_name AS recipient_name,
    t.amount,
    t.fee,
    t.total,
    t.created_at
FROM transfers AS t
         JOIN customers AS c
              ON c.id = t.customer_id
         JOIN recipients AS r
              ON r.id = t.recipient_id
                  AND r.customer_id = t.customer_id
WHERE t.status = 'PENDING'
  AND t.created_at < CURRENT_TIMESTAMP - INTERVAL '1 hour'
ORDER BY t.created_at;

-- (b) Amounts and fees for transfers created this calendar month.
-- Includes customers with no transfers this month, showing zero totals.
SELECT
    c.id AS customer_id,
    c.full_name AS customer_name,
    COALESCE(SUM(t.amount), 0.00) AS total_amount,
    COALESCE(SUM(t.fee), 0.00) AS total_fees
FROM customers AS c
         LEFT JOIN transfers AS t
                   ON t.customer_id = c.id
                       AND t.created_at >= date_trunc('month', CURRENT_TIMESTAMP)
                       AND t.created_at < date_trunc('month', CURRENT_TIMESTAMP) + INTERVAL '1 month'
GROUP BY c.id, c.full_name
ORDER BY total_amount DESC, c.id;

-- (c) Customers who have never sent a transfer.
SELECT
    c.id AS customer_id,
    c.full_name,
    c.email
FROM customers AS c
WHERE NOT EXISTS (
    SELECT 1
    FROM transfers AS t
    WHERE t.customer_id = c.id
)
ORDER BY c.id;