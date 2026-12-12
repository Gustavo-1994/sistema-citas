CREATE TABLE negocio (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    slug VARCHAR(60) NOT NULL,
    telefono VARCHAR(30),
    direccion VARCHAR(150),
    anticipacion_minima_horas INT NOT NULL DEFAULT 2,
    horas_cancelacion_gratis INT NOT NULL DEFAULT 4,
    intervalo_slots_min INT NOT NULL DEFAULT 15,
    limite_inasistencias INT NOT NULL DEFAULT 3,
    creado_en DATETIME(6) NOT NULL,
    CONSTRAINT uk_negocio_slug UNIQUE (slug)
);

CREATE TABLE usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(20) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT fk_usuario_negocio FOREIGN KEY (negocio_id) REFERENCES negocio (id)
);

CREATE TABLE servicio (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    duracion_minutos INT NOT NULL,
    precio DECIMAL(12, 2) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_servicio_negocio FOREIGN KEY (negocio_id) REFERENCES negocio (id)
);

CREATE TABLE empleado (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NOT NULL,
    usuario_id BIGINT,
    nombre VARCHAR(100) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_empleado_usuario UNIQUE (usuario_id),
    CONSTRAINT fk_empleado_negocio FOREIGN KEY (negocio_id) REFERENCES negocio (id),
    CONSTRAINT fk_empleado_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE TABLE empleado_servicio (
    empleado_id BIGINT NOT NULL,
    servicio_id BIGINT NOT NULL,
    PRIMARY KEY (empleado_id, servicio_id),
    CONSTRAINT fk_es_empleado FOREIGN KEY (empleado_id) REFERENCES empleado (id),
    CONSTRAINT fk_es_servicio FOREIGN KEY (servicio_id) REFERENCES servicio (id)
);

CREATE TABLE horario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    empleado_id BIGINT NOT NULL,
    dia_semana VARCHAR(10) NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    CONSTRAINT fk_horario_empleado FOREIGN KEY (empleado_id) REFERENCES empleado (id)
);

CREATE INDEX idx_horario_empleado_dia ON horario (empleado_id, dia_semana);

CREATE TABLE dia_libre (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    empleado_id BIGINT NOT NULL,
    fecha DATE NOT NULL,
    motivo VARCHAR(120),
    CONSTRAINT uk_dia_libre UNIQUE (empleado_id, fecha),
    CONSTRAINT fk_dia_libre_empleado FOREIGN KEY (empleado_id) REFERENCES empleado (id)
);

CREATE TABLE cliente (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL,
    telefono VARCHAR(30),
    inasistencias INT NOT NULL DEFAULT 0,
    marcado BOOLEAN NOT NULL DEFAULT FALSE,
    exige_confirmacion BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_cliente_negocio_email UNIQUE (negocio_id, email),
    CONSTRAINT fk_cliente_negocio FOREIGN KEY (negocio_id) REFERENCES negocio (id)
);

CREATE TABLE cita (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    negocio_id BIGINT NOT NULL,
    empleado_id BIGINT NOT NULL,
    servicio_id BIGINT NOT NULL,
    cliente_id BIGINT NOT NULL,
    inicio DATETIME(6) NOT NULL,
    fin DATETIME(6) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    token VARCHAR(36) NOT NULL,
    cancelacion_tardia BOOLEAN NOT NULL DEFAULT FALSE,
    recordatorio_enviado BOOLEAN NOT NULL DEFAULT FALSE,
    notas VARCHAR(300),
    creada_en DATETIME(6) NOT NULL,
    actualizada_en DATETIME(6) NOT NULL,
    CONSTRAINT uk_cita_token UNIQUE (token),
    CONSTRAINT fk_cita_negocio FOREIGN KEY (negocio_id) REFERENCES negocio (id),
    CONSTRAINT fk_cita_empleado FOREIGN KEY (empleado_id) REFERENCES empleado (id),
    CONSTRAINT fk_cita_servicio FOREIGN KEY (servicio_id) REFERENCES servicio (id),
    CONSTRAINT fk_cita_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id)
);

CREATE INDEX idx_cita_empleado_inicio ON cita (empleado_id, inicio);
CREATE INDEX idx_cita_negocio_inicio ON cita (negocio_id, inicio);
CREATE INDEX idx_cita_recordatorio ON cita (estado, recordatorio_enviado, inicio);

CREATE TABLE notificacion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cita_id BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    destinatario VARCHAR(120) NOT NULL,
    enviada_en DATETIME(6) NOT NULL,
    exitosa BOOLEAN NOT NULL,
    detalle VARCHAR(300),
    CONSTRAINT fk_notificacion_cita FOREIGN KEY (cita_id) REFERENCES cita (id)
);
