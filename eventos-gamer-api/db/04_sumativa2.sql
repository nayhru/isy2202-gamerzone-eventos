-- GamerZone Eventos: cambios de la Experiencia 2 (Sumativa 2).
-- Publicar eventos, fotos y videos, compartir, comentarios y valoraciones.
-- En una instalación nueva se ejecuta después de 01, 02 y 03; en una base existente se aplica con:
--   docker exec -i eventos-db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < eventos-gamer-api/db/04_sumativa2.sql
-- El usuario de la aplicación (app_eventos) ya tiene SELECT/INSERT/UPDATE/DELETE sobre eventos_gamer.*,
-- así que no necesita permisos nuevos ni de DDL.

USE eventos_gamer;
SET NAMES utf8mb4;

-- Los eventos publicados por usuarios reciben su id de la base de datos.
SET FOREIGN_KEY_CHECKS = 0;
ALTER TABLE evento MODIFY id BIGINT NOT NULL AUTO_INCREMENT;
SET FOREIGN_KEY_CHECKS = 1;

-- Quién publicó cada evento (define quién puede agregarle fotos y videos).
ALTER TABLE evento
    ADD COLUMN publicado_por BIGINT NULL,
    ADD CONSTRAINT fk_evento_usuario FOREIGN KEY (publicado_por) REFERENCES usuario (id) ON DELETE SET NULL;

-- Los eventos iniciales quedan a nombre de la administradora.
UPDATE evento SET publicado_por = (SELECT id FROM usuario WHERE email = 'admin@eventosgamer.cl') WHERE publicado_por IS NULL;

-- Fotos: se guarda la imagen ya validada y recodificada (sin metadatos EXIF).
CREATE TABLE evento_foto (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    evento_id   BIGINT       NOT NULL,
    tipo        VARCHAR(20)  NOT NULL,
    contenido   MEDIUMBLOB   NOT NULL,
    descripcion VARCHAR(120) NOT NULL,
    subido_por  BIGINT       NOT NULL,
    creado      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_foto_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT fk_foto_usuario FOREIGN KEY (subido_por) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_foto_tipo CHECK (tipo IN ('image/jpeg', 'image/png'))
) ENGINE = InnoDB;

-- Videos: solo se guarda el identificador de YouTube (11 caracteres), nunca una URL libre.
CREATE TABLE evento_video (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    evento_id  BIGINT       NOT NULL,
    youtube_id CHAR(11)     NOT NULL,
    titulo     VARCHAR(120) NOT NULL,
    subido_por BIGINT       NOT NULL,
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_video_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT fk_video_usuario FOREIGN KEY (subido_por) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_video_id CHECK (REGEXP_LIKE(youtube_id, '^[A-Za-z0-9_-]{11}$', 'c'))
) ENGINE = InnoDB;

CREATE TABLE comentario (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    evento_id  BIGINT       NOT NULL,
    usuario_id BIGINT       NOT NULL,
    texto      VARCHAR(500) NOT NULL,
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_comentario_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT fk_comentario_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    INDEX idx_comentario_evento (evento_id, creado)
) ENGINE = InnoDB;

-- Una valoración por usuario y evento (si vuelve a valorar, se actualiza).
CREATE TABLE valoracion (
    evento_id  BIGINT    NOT NULL,
    usuario_id BIGINT    NOT NULL,
    estrellas  TINYINT   NOT NULL,
    actualizado TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (evento_id, usuario_id),
    CONSTRAINT fk_valoracion_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT fk_valoracion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_valoracion_estrellas CHECK (estrellas BETWEEN 1 AND 5)
) ENGINE = InnoDB;

-- Compartidos: en el sitio (muro de la comunidad) o hacia una red social de una lista cerrada.
CREATE TABLE compartido (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    evento_id  BIGINT       NOT NULL,
    usuario_id BIGINT       NOT NULL,
    destino    VARCHAR(12)  NOT NULL,
    mensaje    VARCHAR(200) NULL,
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_compartido_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE,
    CONSTRAINT fk_compartido_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_compartido_destino CHECK (destino IN ('SITIO', 'X', 'FACEBOOK', 'WHATSAPP')),
    INDEX idx_compartido_creado (creado)
) ENGINE = InnoDB;

-- Datos de ejemplo para la comunidad.
INSERT INTO comentario (evento_id, usuario_id, texto)
SELECT 1, id, '¡Ya tengo mi entrada! Nos vemos en la final.' FROM usuario WHERE email = 'gamer2@eventosgamer.cl';
INSERT INTO valoracion (evento_id, usuario_id, estrellas)
SELECT 1, id, 5 FROM usuario WHERE email = 'gamer2@eventosgamer.cl';
INSERT INTO compartido (evento_id, usuario_id, destino, mensaje)
SELECT 1, id, 'SITIO', '¿Quién se anima a ir en grupo?' FROM usuario WHERE email = 'gamer2@eventosgamer.cl';
