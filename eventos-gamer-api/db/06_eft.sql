-- GamerZone Eventos: cambios de la Evaluación Final Transversal (EFT).
-- Portal de empresas: cuentas con rol EMPRESA que gestionan sus marcas, eligen en qué secciones del sitio
-- se muestra su publicidad y en qué eventos estarán presentes.
-- En una instalación nueva se ejecuta después de 01 a 05; en una base existente se aplica con:
--   Get-Content eventos-gamer-api\db\06_eft.sql -Raw | docker exec -i eventos-db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"'

USE eventos_gamer;
SET NAMES utf8mb4;

-- Nuevo rol EMPRESA.
ALTER TABLE usuario DROP CHECK ck_usuario_rol;
ALTER TABLE usuario ADD CONSTRAINT ck_usuario_rol CHECK (rol IN ('USER', 'ADMIN', 'EMPRESA'));

CREATE TABLE marca (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    empresa_id BIGINT       NOT NULL,
    nombre     VARCHAR(40)  NOT NULL,
    mensaje    VARCHAR(160) NOT NULL,
    oferta     VARCHAR(60)  NULL,
    tema       INT          NOT NULL DEFAULT 1,
    sitio_web  VARCHAR(200) NULL,
    activa     BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT fk_marca_empresa FOREIGN KEY (empresa_id) REFERENCES usuario (id) ON DELETE CASCADE,
    CONSTRAINT ck_marca_tema CHECK (tema BETWEEN 1 AND 3),
    CONSTRAINT ck_marca_sitio CHECK (sitio_web IS NULL OR sitio_web LIKE 'https://%'),
    INDEX idx_marca_empresa (empresa_id)
) ENGINE = InnoDB;

-- Secciones del sitio donde se muestra la publicidad de cada marca.
CREATE TABLE marca_seccion (
    marca_id BIGINT      NOT NULL,
    seccion  VARCHAR(20) NOT NULL,
    PRIMARY KEY (marca_id, seccion),
    CONSTRAINT fk_seccion_marca FOREIGN KEY (marca_id) REFERENCES marca (id) ON DELETE CASCADE,
    CONSTRAINT ck_marca_seccion CHECK (seccion IN ('INICIO', 'BUSQUEDA', 'DETALLE_EVENTO'))
) ENGINE = InnoDB;

-- Eventos donde la marca estará presente.
CREATE TABLE marca_evento (
    marca_id  BIGINT NOT NULL,
    evento_id BIGINT NOT NULL,
    PRIMARY KEY (marca_id, evento_id),
    CONSTRAINT fk_presencia_marca FOREIGN KEY (marca_id) REFERENCES marca (id) ON DELETE CASCADE,
    CONSTRAINT fk_presencia_evento FOREIGN KEY (evento_id) REFERENCES evento (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- Datos de prueba: dos empresas (contraseña de prueba Empresa2026, guardada como hash BCrypt).
INSERT INTO usuario (email, nombre, password_hash, rol) VALUES
('empresa1@eventosgamer.cl', 'NovaGear SpA',   '$2a$10$DIPxdfbbFtxqm7/Jd.oH9uAVPvivSdzq8yJilpFtk4mbl/Y/bWdxm', 'EMPRESA'),
('empresa2@eventosgamer.cl', 'ByteNet Chile',  '$2a$10$DIPxdfbbFtxqm7/Jd.oH9uAVPvivSdzq8yJilpFtk4mbl/Y/bWdxm', 'EMPRESA');

INSERT INTO marca (empresa_id, nombre, mensaje, oferta, tema, sitio_web) VALUES
((SELECT id FROM usuario WHERE email = 'empresa1@eventosgamer.cl'), 'NovaGear',
 'Periféricos para competir: teclados mecánicos y mouse de 26.000 DPI.', '20% dcto. con el código GAMERZONE', 1, NULL),
((SELECT id FROM usuario WHERE email = 'empresa1@eventosgamer.cl'), 'PixelFuel',
 'La bebida oficial de las LAN parties. Energía sin azúcar para jugar toda la noche.', 'Encuéntrala en cada evento', 2, NULL),
((SELECT id FROM usuario WHERE email = 'empresa2@eventosgamer.cl'), 'ByteNet Fibra',
 'Internet de 1 Gbps simétrico con baja latencia para tus partidas online.', 'Primer mes gratis', 3, NULL);

INSERT INTO marca_seccion (marca_id, seccion)
SELECT id, 'INICIO' FROM marca
UNION ALL SELECT id, 'BUSQUEDA' FROM marca WHERE nombre IN ('NovaGear', 'ByteNet Fibra')
UNION ALL SELECT id, 'DETALLE_EVENTO' FROM marca WHERE nombre IN ('PixelFuel', 'ByteNet Fibra');

INSERT INTO marca_evento (marca_id, evento_id)
SELECT id, 1 FROM marca WHERE nombre = 'NovaGear'
UNION ALL SELECT id, 6 FROM marca WHERE nombre = 'NovaGear'
UNION ALL SELECT id, 2 FROM marca WHERE nombre = 'PixelFuel'
UNION ALL SELECT id, 3 FROM marca WHERE nombre = 'PixelFuel'
UNION ALL SELECT id, 9 FROM marca WHERE nombre = 'ByteNet Fibra';
