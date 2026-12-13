-- GamerZone Eventos: cambios de la Experiencia 3.
-- S6: gestión de usuarios y administradores. S7: moderación de comentarios ofensivos o ilegales.
-- En una instalación nueva se ejecuta después de 01 a 04; en una base existente se aplica con:
--   Get-Content eventos-gamer-api\db\05_sumativa3.sql -Raw | docker exec -i eventos-db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"'
-- No borra datos: los usuarios se desactivan y los comentarios se ocultan (quedan como registro).

USE eventos_gamer;
SET NAMES utf8mb4;

-- Cuentas desactivadas por un administrador: no pueden iniciar sesión ni usar la API.
ALTER TABLE usuario ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;

-- Estado de moderación de cada comentario.
ALTER TABLE comentario
    ADD COLUMN estado VARCHAR(12) NOT NULL DEFAULT 'PUBLICADO',
    ADD COLUMN motivo_moderacion VARCHAR(200) NULL,
    ADD COLUMN reportes INT NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_comentario_estado CHECK (estado IN ('PUBLICADO', 'OCULTO'));

-- Reportes de la comunidad: un reporte por usuario y comentario.
CREATE TABLE comentario_reporte (
    comentario_id BIGINT    NOT NULL,
    usuario_id    BIGINT    NOT NULL,
    creado        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (comentario_id, usuario_id),
    CONSTRAINT fk_reporte_comentario FOREIGN KEY (comentario_id) REFERENCES comentario (id) ON DELETE CASCADE,
    CONSTRAINT fk_reporte_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE
) ENGINE = InnoDB;
