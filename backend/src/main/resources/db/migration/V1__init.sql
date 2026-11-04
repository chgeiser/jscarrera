-- V1: esquema inicial del sistema de gestión del taller JS Carrera
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ============ Seguridad ============
CREATE TABLE permissions (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code        VARCHAR(60)  NOT NULL UNIQUE,
  description VARCHAR(200) NOT NULL
);

CREATE TABLE roles (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code        VARCHAR(40)  NOT NULL UNIQUE,
  name        VARCHAR(80)  NOT NULL,
  system_role BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE role_permissions (
  role_id       BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
  permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
  PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE users (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  username      VARCHAR(60)  NOT NULL,
  email         VARCHAR(160) NOT NULL,
  full_name     VARCHAR(160) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role_id       BIGINT       NOT NULL REFERENCES roles(id),
  active        BOOLEAN      NOT NULL DEFAULT TRUE,
  last_login_at TIMESTAMPTZ,
  created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_users_username ON users (lower(username));
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

CREATE TABLE refresh_tokens (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id    BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash VARCHAR(64) NOT NULL UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  revoked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);

-- ============ Clientes y vehículos ============
CREATE TABLE customers (
  id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  rut          VARCHAR(12)  NOT NULL,
  first_name   VARCHAR(80)  NOT NULL,
  last_name    VARCHAR(80)  NOT NULL DEFAULT '',
  business_name VARCHAR(160),
  phone        VARCHAR(30),
  email        VARCHAR(160),
  address      VARCHAR(200),
  commune      VARCHAR(80),
  city         VARCHAR(80),
  notes        TEXT,
  active       BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
  created_by   BIGINT REFERENCES users(id)
);
CREATE UNIQUE INDEX ux_customers_rut ON customers (rut);
CREATE INDEX ix_customers_name_trgm ON customers USING gin ((first_name || ' ' || last_name) gin_trgm_ops);
CREATE INDEX ix_customers_phone ON customers (phone);

CREATE TABLE vehicles (
  id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  customer_id  BIGINT       NOT NULL REFERENCES customers(id),
  plate        VARCHAR(10)  NOT NULL,
  brand        VARCHAR(60)  NOT NULL,
  model        VARCHAR(60)  NOT NULL,
  year         SMALLINT     CHECK (year BETWEEN 1900 AND 2100),
  version      VARCHAR(80),
  vehicle_type VARCHAR(40),
  vin          VARCHAR(25),
  engine_number VARCHAR(40),
  fuel         VARCHAR(30),
  displacement VARCHAR(20),
  transmission VARCHAR(30),
  mileage      INTEGER      NOT NULL DEFAULT 0 CHECK (mileage >= 0),
  notes        TEXT,
  active       BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
  created_by   BIGINT REFERENCES users(id)
);
-- La patente es única entre vehículos activos; al dar de baja se libera.
CREATE UNIQUE INDEX ux_vehicles_plate_active ON vehicles (upper(plate)) WHERE active;
CREATE UNIQUE INDEX ux_vehicles_vin ON vehicles (upper(vin)) WHERE vin IS NOT NULL AND active;
CREATE INDEX ix_vehicles_customer ON vehicles (customer_id);

-- ============ Personal ============
CREATE TABLE mechanics (
  id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id        BIGINT UNIQUE REFERENCES users(id),
  rut            VARCHAR(12)  NOT NULL UNIQUE,
  full_name      VARCHAR(160) NOT NULL,
  phone          VARCHAR(30),
  email          VARCHAR(160),
  specialty      VARCHAR(100),
  hired_at       DATE,
  hourly_cost    NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (hourly_cost >= 0),
  commission_pct NUMERIC(5,2)  NOT NULL DEFAULT 0 CHECK (commission_pct BETWEEN 0 AND 100),
  active         BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ============ Catálogo ============
CREATE TABLE work_categories (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name       VARCHAR(100) NOT NULL UNIQUE,
  active     BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE services (
  id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  category_id     BIGINT        NOT NULL REFERENCES work_categories(id),
  code            VARCHAR(30)   NOT NULL UNIQUE,
  name            VARCHAR(150)  NOT NULL,
  description     TEXT,
  estimated_minutes INTEGER     NOT NULL DEFAULT 0 CHECK (estimated_minutes >= 0),
  labor_price     NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (labor_price >= 0),
  estimated_cost  NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (estimated_cost >= 0),
  active          BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_services_category ON services (category_id);

CREATE TABLE spare_parts (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  sku        VARCHAR(40)   NOT NULL UNIQUE,
  name       VARCHAR(160)  NOT NULL,
  brand      VARCHAR(80),
  unit_cost  NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (unit_cost >= 0),
  unit_price NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (unit_price >= 0),
  stock      NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (stock >= 0),
  min_stock  NUMERIC(12,2) NOT NULL DEFAULT 0,
  active     BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- ============ Órdenes de trabajo ============
CREATE SEQUENCE work_order_number_seq START 1;

CREATE TABLE work_orders (
  id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  number            BIGINT        NOT NULL UNIQUE DEFAULT nextval('work_order_number_seq'),
  customer_id       BIGINT        NOT NULL REFERENCES customers(id),
  vehicle_id        BIGINT        NOT NULL REFERENCES vehicles(id),
  status            VARCHAR(30)   NOT NULL DEFAULT 'RECEIVED' CHECK (status IN (
                      'RECEIVED','PENDING_DIAGNOSIS','IN_DIAGNOSIS','AWAITING_APPROVAL',
                      'AWAITING_PARTS','IN_REPAIR','IN_TESTING','FINISHED','DELIVERED','CANCELLED')),
  entry_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
  entry_mileage     INTEGER       CHECK (entry_mileage >= 0),
  fuel_level        VARCHAR(20),
  customer_complaint TEXT,
  initial_diagnosis TEXT,
  notes             TEXT,
  estimated_delivery TIMESTAMPTZ,
  delivered_at      TIMESTAMPTZ,
  discount          NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount >= 0),
  tax_rate          NUMERIC(5,2)  NOT NULL DEFAULT 19.00,
  total_billed      NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total_billed >= 0),
  created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
  created_by        BIGINT REFERENCES users(id)
);
CREATE INDEX ix_work_orders_status_entry ON work_orders (status, entry_at DESC);
CREATE INDEX ix_work_orders_vehicle ON work_orders (vehicle_id);
CREATE INDEX ix_work_orders_customer ON work_orders (customer_id);

CREATE TABLE work_order_status_history (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  order_id    BIGINT      NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
  from_status VARCHAR(30),
  to_status   VARCHAR(30) NOT NULL,
  changed_by  BIGINT REFERENCES users(id),
  changed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  comment     VARCHAR(300)
);
CREATE INDEX ix_wo_status_history_order ON work_order_status_history (order_id, changed_at);

CREATE TABLE work_order_items (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  order_id      BIGINT        NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
  service_id    BIGINT        REFERENCES services(id),
  mechanic_id   BIGINT        REFERENCES mechanics(id),
  description   VARCHAR(300)  NOT NULL,
  diagnosis     TEXT,
  procedure_done TEXT,
  technical_notes TEXT,
  minutes_used  INTEGER       NOT NULL DEFAULT 0 CHECK (minutes_used >= 0),
  labor_price   NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (labor_price >= 0),
  labor_cost    NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (labor_cost >= 0),
  public_visible BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_wo_items_order ON work_order_items (order_id);
CREATE INDEX ix_wo_items_service ON work_order_items (service_id);

CREATE TABLE work_order_mechanics (
  order_id          BIGINT        NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
  mechanic_id       BIGINT        NOT NULL REFERENCES mechanics(id),
  hours_worked      NUMERIC(8,2)  NOT NULL DEFAULT 0 CHECK (hours_worked >= 0),
  activity          VARCHAR(300),
  commission_amount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (commission_amount >= 0),
  PRIMARY KEY (order_id, mechanic_id)
);
CREATE INDEX ix_wo_mechanics_mechanic ON work_order_mechanics (mechanic_id);

CREATE TABLE work_order_parts (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  item_id    BIGINT        NOT NULL REFERENCES work_order_items(id) ON DELETE CASCADE,
  part_id    BIGINT        REFERENCES spare_parts(id),
  description VARCHAR(200) NOT NULL,
  quantity   NUMERIC(10,2) NOT NULL CHECK (quantity > 0),
  sale_price NUMERIC(12,2) NOT NULL CHECK (sale_price >= 0),
  cost_price NUMERIC(12,2) NOT NULL CHECK (cost_price >= 0),
  public_visible BOOLEAN   NOT NULL DEFAULT TRUE
);
CREATE INDEX ix_wo_parts_item ON work_order_parts (item_id);
CREATE INDEX ix_wo_parts_part ON work_order_parts (part_id);

CREATE TABLE inventory_movements (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  part_id    BIGINT        NOT NULL REFERENCES spare_parts(id),
  type       VARCHAR(10)   NOT NULL CHECK (type IN ('IN','OUT','ADJUST')),
  quantity   NUMERIC(10,2) NOT NULL CHECK (quantity <> 0),
  unit_cost  NUMERIC(12,2),
  order_id   BIGINT REFERENCES work_orders(id),
  reason     VARCHAR(200),
  created_by BIGINT REFERENCES users(id),
  created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_inventory_part ON inventory_movements (part_id, created_at DESC);

-- ============ Informes técnicos y mantenimientos ============
CREATE TABLE diagnoses (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  order_id    BIGINT      NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
  mechanic_id BIGINT      REFERENCES mechanics(id),
  symptoms    TEXT,
  obd_codes   JSONB       NOT NULL DEFAULT '[]'::jsonb,
  findings    TEXT,
  public_visible BOOLEAN  NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_diagnoses_order ON diagnoses (order_id);

CREATE TABLE maintenance_templates (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name       VARCHAR(120) NOT NULL UNIQUE,
  schema     JSONB        NOT NULL DEFAULT '{}'::jsonb,
  active     BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE technical_reports (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  order_id      BIGINT      NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
  template_id   BIGINT      REFERENCES maintenance_templates(id),
  mechanic_id   BIGINT      REFERENCES mechanics(id),
  report_type   VARCHAR(60) NOT NULL,
  mileage       INTEGER     CHECK (mileage >= 0),
  performed_on  DATE        NOT NULL DEFAULT CURRENT_DATE,
  measurements  JSONB       NOT NULL DEFAULT '[]'::jsonb,
  components_checked  JSONB NOT NULL DEFAULT '[]'::jsonb,
  components_replaced JSONB NOT NULL DEFAULT '[]'::jsonb,
  recommendations TEXT,
  mechanic_notes  TEXT,
  public_visible  BOOLEAN   NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_tech_reports_order ON technical_reports (order_id);

CREATE TABLE maintenance_records (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  vehicle_id    BIGINT      NOT NULL REFERENCES vehicles(id),
  order_id      BIGINT      REFERENCES work_orders(id),
  report_id     BIGINT      REFERENCES technical_reports(id),
  maintenance_type VARCHAR(80) NOT NULL,
  mileage       INTEGER     CHECK (mileage >= 0),
  performed_on  DATE        NOT NULL DEFAULT CURRENT_DATE,
  details       JSONB       NOT NULL DEFAULT '{}'::jsonb, -- aceite, viscosidad, litros, filtros…
  next_mileage  INTEGER     CHECK (next_mileage >= 0),
  next_date     DATE,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_maint_vehicle ON maintenance_records (vehicle_id, performed_on DESC);

-- ============ Finanzas ============
CREATE TABLE payment_methods (
  id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  code   VARCHAR(30) NOT NULL UNIQUE,
  name   VARCHAR(60) NOT NULL,
  active BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE payments (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  order_id    BIGINT        NOT NULL REFERENCES work_orders(id),
  method_id   BIGINT        NOT NULL REFERENCES payment_methods(id),
  amount      NUMERIC(14,2) NOT NULL CHECK (amount > 0),
  paid_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
  reference   VARCHAR(100),
  received_by BIGINT REFERENCES users(id),
  created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_payments_order ON payments (order_id, paid_at);
CREATE INDEX ix_payments_paid_at ON payments (paid_at);

-- Cobros y costos adicionales de una orden (servicios extra, materiales, gastos externos…)
CREATE TABLE work_order_charges (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  order_id    BIGINT        NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
  kind        VARCHAR(10)   NOT NULL CHECK (kind IN ('INCOME','COST')),
  concept     VARCHAR(160)  NOT NULL,
  amount      NUMERIC(14,2) NOT NULL CHECK (amount >= 0),
  created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_wo_charges_order ON work_order_charges (order_id);

CREATE TABLE expenses (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  category    VARCHAR(40)   NOT NULL CHECK (category IN
                ('RENT','ELECTRICITY','WATER','TOOLS','SUPPLIES','SALARIES','OTHER')),
  description VARCHAR(200),
  amount      NUMERIC(14,2) NOT NULL CHECK (amount > 0),
  expense_date DATE         NOT NULL DEFAULT CURRENT_DATE,
  order_id    BIGINT REFERENCES work_orders(id),
  created_by  BIGINT REFERENCES users(id),
  created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_expenses_date ON expenses (expense_date);

-- ============ Portal QR, historial y adjuntos ============
CREATE TABLE qr_access_tokens (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  vehicle_id    BIGINT      NOT NULL REFERENCES vehicles(id),
  public_id     VARCHAR(64) NOT NULL UNIQUE,
  active        BOOLEAN     NOT NULL DEFAULT TRUE,
  visibility    JSONB       NOT NULL DEFAULT '{"maintenances":true,"parts":true,"repairs":true,"diagnoses":true,"photos":true,"recommendations":true}'::jsonb,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  revoked_at    TIMESTAMPTZ,
  created_by    BIGINT REFERENCES users(id)
);
-- Un solo token vigente por vehículo; regenerar revoca el anterior.
CREATE UNIQUE INDEX ux_qr_vehicle_current ON qr_access_tokens (vehicle_id) WHERE revoked_at IS NULL;

CREATE TABLE vehicle_history (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  vehicle_id    BIGINT       NOT NULL REFERENCES vehicles(id),
  order_id      BIGINT       REFERENCES work_orders(id),
  event_type    VARCHAR(30)  NOT NULL,
  title         VARCHAR(200) NOT NULL,
  public_summary TEXT,
  mileage       INTEGER      CHECK (mileage >= 0),
  public_visible BOOLEAN     NOT NULL DEFAULT TRUE,
  occurred_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_vehicle_history_vehicle ON vehicle_history (vehicle_id, occurred_at DESC);

CREATE TABLE attachments (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  owner_type  VARCHAR(30)  NOT NULL,
  owner_id    BIGINT       NOT NULL,
  stage       VARCHAR(10)  CHECK (stage IN ('BEFORE','DURING','AFTER')),
  file_name   VARCHAR(200) NOT NULL,
  storage_path VARCHAR(300) NOT NULL UNIQUE,
  mime_type   VARCHAR(80)  NOT NULL,
  size_bytes  BIGINT       NOT NULL CHECK (size_bytes > 0),
  sha256      VARCHAR(64)  NOT NULL,
  public_visible BOOLEAN   NOT NULL DEFAULT FALSE,
  uploaded_by BIGINT REFERENCES users(id),
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_attachments_owner ON attachments (owner_type, owner_id);

-- ============ Auditoría y configuración ============
CREATE TABLE audit_logs (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id     BIGINT REFERENCES users(id),
  action      VARCHAR(40)  NOT NULL,
  entity      VARCHAR(60)  NOT NULL,
  entity_id   VARCHAR(40),
  before_data JSONB,
  after_data  JSONB,
  ip_address  VARCHAR(45),
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_audit_entity ON audit_logs (entity, entity_id);
CREATE INDEX ix_audit_created ON audit_logs (created_at DESC);

CREATE TABLE workshop_settings (
  setting_key   VARCHAR(60) PRIMARY KEY,
  setting_value TEXT        NOT NULL DEFAULT '',
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ============ Datos de referencia (necesarios en producción) ============
INSERT INTO permissions (code, description) VALUES
  ('USER_MANAGE',       'Administrar usuarios, roles y permisos'),
  ('SETTINGS_MANAGE',   'Configurar el taller'),
  ('CUSTOMER_READ',     'Consultar clientes'),
  ('CUSTOMER_WRITE',    'Crear y editar clientes'),
  ('VEHICLE_READ',      'Consultar vehículos'),
  ('VEHICLE_WRITE',     'Crear y editar vehículos'),
  ('CATALOG_MANAGE',    'Administrar catálogo de servicios'),
  ('MECHANIC_MANAGE',   'Administrar personal'),
  ('ORDER_READ_ALL',    'Ver todas las órdenes'),
  ('ORDER_READ_ASSIGNED','Ver órdenes asignadas'),
  ('ORDER_CREATE',      'Crear órdenes de trabajo'),
  ('ORDER_WORK',        'Registrar diagnósticos, trabajos, repuestos y fotos'),
  ('ORDER_STATUS',      'Cambiar estado de órdenes'),
  ('REPORT_TECH_WRITE', 'Completar informes técnicos'),
  ('PAYMENT_CREATE',    'Registrar pagos'),
  ('FINANCE_READ',      'Consultar finanzas y rentabilidad'),
  ('EXPENSE_MANAGE',    'Administrar gastos'),
  ('QR_MANAGE',         'Gestionar códigos QR'),
  ('DASHBOARD_READ',    'Ver dashboard y estadísticas'),
  ('REPORT_READ',       'Ver y exportar reportes');

INSERT INTO roles (code, name, system_role) VALUES
  ('ADMIN',        'Administrador', TRUE),
  ('RECEPTIONIST', 'Recepcionista', TRUE),
  ('MECHANIC',     'Mecánico',      TRUE),
  ('MANAGEMENT',   'Gerencia',      TRUE);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
  ('CUSTOMER_READ','CUSTOMER_WRITE','VEHICLE_READ','VEHICLE_WRITE','ORDER_READ_ALL',
   'ORDER_CREATE','ORDER_STATUS','PAYMENT_CREATE','QR_MANAGE','DASHBOARD_READ')
WHERE r.code = 'RECEPTIONIST';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
  ('CUSTOMER_READ','VEHICLE_READ','ORDER_READ_ASSIGNED','ORDER_WORK','ORDER_STATUS','REPORT_TECH_WRITE')
WHERE r.code = 'MECHANIC';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
  ('CUSTOMER_READ','VEHICLE_READ','ORDER_READ_ALL','FINANCE_READ','EXPENSE_MANAGE','DASHBOARD_READ','REPORT_READ')
WHERE r.code = 'MANAGEMENT';

INSERT INTO payment_methods (code, name) VALUES
  ('CASH','Efectivo'),('TRANSFER','Transferencia'),('DEBIT','Débito'),('CREDIT','Crédito'),('OTHER','Otros');

INSERT INTO workshop_settings (setting_key, setting_value) VALUES
  ('business_name','JS Carrera'),
  ('address','Av. Alemparte 5965, Concepción'),
  ('phone','+56 9 9772 8106'),
  ('email','jscarrera@gmail.com'),
  ('tax_rate','19');
