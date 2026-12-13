-- GamerZone Eventos: creación del esquema (MySQL 8)
-- Se ejecuta automáticamente al crear el contenedor (docker-entrypoint-initdb.d).

CREATE DATABASE IF NOT EXISTS eventos_gamer CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE eventos_gamer;
SET NAMES utf8mb4;

CREATE TABLE usuario (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    email         VARCHAR(100) NOT NULL,
    nombre        VARCHAR(60)  NOT NULL,
    password_hash VARCHAR(72)  NOT NULL,  -- hash BCrypt, nunca la contraseña en texto plano
    rol           VARCHAR(10)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('USER', 'ADMIN'))
) ENGINE = InnoDB;

CREATE TABLE evento (
    id                 BIGINT        NOT NULL,
    nombre             VARCHAR(120)  NOT NULL,
    resumen            VARCHAR(255)  NOT NULL,
    descripcion        VARCHAR(2000) NOT NULL,
    categoria          VARCHAR(20)   NOT NULL,
    juego              VARCHAR(60)   NOT NULL,
    modalidad          VARCHAR(15)   NOT NULL,
    fecha              DATE          NOT NULL,
    hora               TIME          NOT NULL,
    ciudad             VARCHAR(60)   NOT NULL,
    direccion          VARCHAR(200)  NULL,
    enlace_transmision VARCHAR(200)  NULL,
    afiche             VARCHAR(80)   NOT NULL,
    popularidad        INT           NOT NULL DEFAULT 0,
    destacado          BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT ck_evento_categoria CHECK (categoria IN ('ESPORTS', 'LAN_PARTY', 'CONVENCION', 'RETRO', 'INDIE')),
    CONSTRAINT ck_evento_modalidad CHECK (modalidad IN ('PRESENCIAL', 'ONLINE')),
    CONSTRAINT ck_evento_lugar CHECK (direccion IS NOT NULL OR enlace_transmision IS NOT NULL),
    INDEX idx_evento_fecha (fecha),
    INDEX idx_evento_ciudad (ciudad)
) ENGINE = InnoDB;

CREATE TABLE evento_organizador (
    evento_id BIGINT       NOT NULL,
    orden     INT          NOT NULL,
    nombre    VARCHAR(120) NOT NULL,
    PRIMARY KEY (evento_id, orden),
    CONSTRAINT fk_organizador_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE evento_expositor (
    evento_id BIGINT       NOT NULL,
    orden     INT          NOT NULL,
    nombre    VARCHAR(120) NOT NULL,
    PRIMARY KEY (evento_id, orden),
    CONSTRAINT fk_expositor_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE evento_requisito (
    evento_id   BIGINT       NOT NULL,
    orden       INT          NOT NULL,
    descripcion VARCHAR(200) NOT NULL,
    PRIMARY KEY (evento_id, orden),
    CONSTRAINT fk_requisito_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE evento_servicio (
    evento_id BIGINT      NOT NULL,
    servicio  VARCHAR(20) NOT NULL,
    PRIMARY KEY (evento_id, servicio),
    CONSTRAINT fk_servicio_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT ck_servicio CHECK (servicio IN ('ESTACIONAMIENTO', 'LOCOMOCION', 'COMIDA', 'ALOJAMIENTO'))
) ENGINE = InnoDB;

CREATE TABLE agenda_item (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    evento_id   BIGINT       NOT NULL,
    hora_inicio TIME         NOT NULL,
    hora_fin    TIME         NOT NULL,
    actividad   VARCHAR(150) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_agenda_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT ck_agenda_horas CHECK (hora_fin > hora_inicio)
) ENGINE = InnoDB;

CREATE TABLE perfil (
    usuario_id               BIGINT       NOT NULL,
    gamertag                 VARCHAR(20)  NOT NULL,
    avatar                   VARCHAR(20)  NOT NULL,
    juegos                   VARCHAR(500) NOT NULL,
    notificar_correo         BOOLEAN      NOT NULL DEFAULT FALSE,
    notificar_nuevos_eventos BOOLEAN      NOT NULL DEFAULT FALSE,
    notificar_recordatorios  BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (usuario_id),
    CONSTRAINT uk_perfil_gamertag UNIQUE (gamertag),
    CONSTRAINT fk_perfil_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE
) ENGINE = InnoDB;
