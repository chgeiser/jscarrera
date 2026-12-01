-- Fase 8: índices para las consultas de dashboard, rentabilidad y reportes (filtran por delivered_at / entry_at).
CREATE INDEX ix_work_orders_delivered_at ON work_orders (delivered_at) WHERE status = 'DELIVERED';
CREATE INDEX ix_work_orders_entry_at ON work_orders (entry_at);
