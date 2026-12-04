-- Esquema del microservicio de autenticación (diagrama Usuario / Rol)

CREATE TABLE IF NOT EXISTS rol (
    id_rol      BIGSERIAL    PRIMARY KEY,
    nombre      VARCHAR(50)  NOT NULL,
    descripcion VARCHAR(255),
    CONSTRAINT uk_rol_nombre UNIQUE (nombre)
);

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario          BIGSERIAL     PRIMARY KEY,
    nombre              VARCHAR(100)  NOT NULL,
    apellido            VARCHAR(100)  NOT NULL,
    email               VARCHAR(150)  NOT NULL,
    documento_identidad VARCHAR(30),
    telefono            VARCHAR(20),
    fecha_nacimiento    DATE,
    direccion           VARCHAR(255),
    id_rol              BIGINT        NOT NULL,
    salario_base        NUMERIC(12,2) NOT NULL,
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol),
    CONSTRAINT ck_usuario_salario_base CHECK (salario_base BETWEEN 0 AND 15000000)
);

CREATE INDEX IF NOT EXISTS idx_usuario_id_rol ON usuario (id_rol);

INSERT INTO rol (nombre, descripcion) VALUES
    ('ADMIN',   'Administrador del sistema'),
    ('ASESOR',  'Asesor que gestiona solicitudes'),
    ('CLIENTE', 'Solicitante de créditos')
ON CONFLICT (nombre) DO NOTHING;
