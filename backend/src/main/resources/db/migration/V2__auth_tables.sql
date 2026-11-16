-- V2__auth_tables.sql
-- Create roles table
CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT
);

-- Create permissions table
CREATE TABLE permissions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description TEXT
);

-- Create users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL REFERENCES roles(id),
    active BOOLEAN NOT NULL DEFAULT true,
    last_login TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create role_permissions junction table (M:N relationship)
CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- Create refresh_tokens table
CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create workshop_settings table
CREATE TABLE workshop_settings (
    id BIGSERIAL PRIMARY KEY,
    key VARCHAR(100) NOT NULL UNIQUE,
    value TEXT NOT NULL,
    description TEXT
);

-- Create indexes
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role_id ON users(role_id);
CREATE INDEX idx_roles_code ON roles(code);
CREATE INDEX idx_permissions_code ON permissions(code);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_token_hash ON refresh_tokens(token_hash);
CREATE INDEX idx_workshop_settings_key ON workshop_settings(key);

-- Insert default roles
INSERT INTO roles (code, name, description) VALUES
    ('ADMIN', 'Administrador', 'Acceso completo al sistema'),
    ('RECEPCION', 'Recepción', 'Gestión de órdenes de servicio'),
    ('MECANICO', 'Mecánico', 'Ejecución de órdenes de servicio'),
    ('GERENCIA', 'Gerencia', 'Supervisión y reportes');

-- Insert default permissions
INSERT INTO permissions (code, name, description) VALUES
    ('USER_CREATE', 'Crear usuario', 'Permite crear nuevos usuarios'),
    ('USER_READ', 'Leer usuarios', 'Permite ver información de usuarios'),
    ('USER_UPDATE', 'Actualizar usuario', 'Permite modificar datos de usuarios'),
    ('USER_DELETE', 'Eliminar usuario', 'Permite eliminar usuarios'),
    ('ROLE_CREATE', 'Crear rol', 'Permite crear nuevos roles'),
    ('ROLE_READ', 'Leer roles', 'Permite ver información de roles'),
    ('ROLE_UPDATE', 'Actualizar rol', 'Permite modificar roles'),
    ('ROLE_DELETE', 'Eliminar rol', 'Permite eliminar roles'),
    ('ORDER_CREATE', 'Crear orden', 'Permite crear órdenes de servicio'),
    ('ORDER_READ', 'Leer orden', 'Permite ver órdenes de servicio'),
    ('ORDER_UPDATE', 'Actualizar orden', 'Permite modificar órdenes'),
    ('ORDER_DELETE', 'Eliminar orden', 'Permite eliminar órdenes'),
    ('SETTINGS_READ', 'Leer configuración', 'Permite ver configuración del taller'),
    ('SETTINGS_UPDATE', 'Actualizar configuración', 'Permite modificar configuración'),
    ('SETTINGS_CREATE', 'Crear configuración', 'Permite crear nuevas configuraciones'),
    ('SETTINGS_DELETE', 'Eliminar configuración', 'Permite eliminar configuraciones');

-- Assign all permissions to ADMIN role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.code = 'ADMIN';

-- Assign specific permissions to RECEPCION role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.code = 'RECEPCION' 
AND p.code IN ('ORDER_CREATE', 'ORDER_READ', 'ORDER_UPDATE');

-- Assign specific permissions to MECANICO role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.code = 'MECANICO' 
AND p.code IN ('ORDER_READ', 'ORDER_UPDATE');

-- Assign specific permissions to GERENCIA role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.code = 'GERENCIA' 
AND p.code IN ('ORDER_READ', 'USER_READ', 'SETTINGS_READ');
