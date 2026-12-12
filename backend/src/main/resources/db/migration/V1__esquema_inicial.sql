CREATE TABLE usuario (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre        VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL,
    activo        BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en     DATETIME(6)  NOT NULL,
    CONSTRAINT uk_usuario_email UNIQUE (email)
);

CREATE TABLE reporte (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    autor_id        BIGINT       NOT NULL,
    categoria       VARCHAR(20)  NOT NULL,
    descripcion     VARCHAR(500) NOT NULL,
    latitud         DOUBLE       NOT NULL,
    longitud        DOUBLE       NOT NULL,
    direccion       VARCHAR(200),
    estado          VARCHAR(20)  NOT NULL,
    votos           INT          NOT NULL DEFAULT 0,
    duplicado_de_id BIGINT,
    creado_en       DATETIME(6)  NOT NULL,
    actualizado_en  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_reporte_autor FOREIGN KEY (autor_id) REFERENCES usuario (id),
    CONSTRAINT fk_reporte_duplicado FOREIGN KEY (duplicado_de_id) REFERENCES reporte (id)
);

CREATE INDEX idx_reporte_ubicacion ON reporte (latitud, longitud);
CREATE INDEX idx_reporte_autor ON reporte (autor_id);

CREATE TABLE foto (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporte_id     BIGINT      NOT NULL,
    nombre_archivo VARCHAR(60) NOT NULL,
    tipo_contenido VARCHAR(30) NOT NULL,
    bytes          BIGINT      NOT NULL,
    creada_en      DATETIME(6) NOT NULL,
    CONSTRAINT uk_foto_archivo UNIQUE (nombre_archivo),
    CONSTRAINT fk_foto_reporte FOREIGN KEY (reporte_id) REFERENCES reporte (id)
);

CREATE TABLE voto (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporte_id BIGINT      NOT NULL,
    usuario_id BIGINT      NOT NULL,
    creado_en  DATETIME(6) NOT NULL,
    CONSTRAINT uk_voto UNIQUE (reporte_id, usuario_id),
    CONSTRAINT fk_voto_reporte FOREIGN KEY (reporte_id) REFERENCES reporte (id),
    CONSTRAINT fk_voto_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE TABLE cambio_estado (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporte_id      BIGINT       NOT NULL,
    autor_id        BIGINT       NOT NULL,
    estado_anterior VARCHAR(20),
    estado_nuevo    VARCHAR(20)  NOT NULL,
    comentario      VARCHAR(500) NOT NULL,
    fecha           DATETIME(6)  NOT NULL,
    CONSTRAINT fk_cambio_reporte FOREIGN KEY (reporte_id) REFERENCES reporte (id),
    CONSTRAINT fk_cambio_autor FOREIGN KEY (autor_id) REFERENCES usuario (id)
);

CREATE INDEX idx_cambio_reporte ON cambio_estado (reporte_id, fecha);

CREATE TABLE notificacion (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT       NOT NULL,
    reporte_id BIGINT       NOT NULL,
    mensaje    VARCHAR(300) NOT NULL,
    leida      BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha      DATETIME(6)  NOT NULL,
    CONSTRAINT fk_notificacion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT fk_notificacion_reporte FOREIGN KEY (reporte_id) REFERENCES reporte (id)
);

CREATE INDEX idx_notificacion_usuario ON notificacion (usuario_id, leida);
