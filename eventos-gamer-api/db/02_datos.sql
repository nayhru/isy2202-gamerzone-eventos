-- GamerZone Eventos: datos iniciales
USE eventos_gamer;
SET NAMES utf8mb4;

-- Contraseñas de prueba: admin = Admin2026, gamer1/gamer2 = Gamer2026 (almacenadas como hash BCrypt).
INSERT INTO usuario (email, nombre, password_hash, rol) VALUES
('admin@eventosgamer.cl',  'Administradora', '$2a$10$4d.JF328RdpOXCuz5G2qredGaz1PvaNFVmZRr6l21KWglC1zey5Su', 'ADMIN'),
('gamer1@eventosgamer.cl', 'Camila Rojas',   '$2a$10$rLk4X3YLb8KN99SD2V2eAOO9H/2B2xUioG/SfgGRfchZ5cbk5ZSmi', 'USER'),
('gamer2@eventosgamer.cl', 'Diego Muñoz',    '$2a$10$lILRj9sJmFwovuoOc2kdhOadomI.JL7taGhOzAN0bOFqCfSQENMpm', 'USER');

INSERT INTO evento (id, nombre, resumen, descripcion, categoria, juego, modalidad, fecha, hora, ciudad, direccion, enlace_transmision, afiche, popularidad, destacado) VALUES
(1, 'Liga Andina de Valorant: Gran Final', 'Los 8 mejores equipos del país se enfrentan por el título nacional.',
 'La gran final de la temporada 2026 de la Liga Andina reúne a los ocho mejores equipos de Valorant de Chile en un formato de eliminación doble. Habrá pantallas gigantes, zona de casteo en vivo y firma de autógrafos con los jugadores.',
 'ESPORTS', 'Valorant', 'PRESENCIAL', '2026-11-14', '15:00:00', 'Santiago', 'Movistar Arena, Av. Beaucheff 1204, Santiago', 'https://twitch.tv/ligaandina', 'esports.svg', 980, TRUE),
(2, 'LAN Party Puerto Byte', '48 horas de juego continuo con tu propio equipo frente al mar.',
 'Trae tu PC y únete a la LAN más grande de la Quinta Región. Torneos internos de Counter-Strike 2, Rocket League y Minecraft, con red cableada de alta velocidad y zona de descanso.',
 'LAN_PARTY', 'Counter-Strike 2', 'PRESENCIAL', '2026-11-21', '10:00:00', 'Valparaíso', 'Centro de Eventos Muelle Barón, Av. Errázuriz 1100, Valparaíso', NULL, 'lan_party.svg', 640, FALSE),
(3, 'GamerFest Chile 2026', 'La convención gamer más grande del año: stands, cosplay y lanzamientos.',
 'Tres pabellones con zonas de prueba de nuevos títulos, concurso de cosplay, charlas de la industria y una feria de coleccionables. Ideal para ir con amigos o en familia.',
 'CONVENCION', 'Varios', 'PRESENCIAL', '2026-12-05', '11:00:00', 'Santiago', 'Espacio Riesco, Av. El Salto 5000, Huechuraba', NULL, 'convencion.svg', 1250, TRUE),
(4, 'Noche Retro Arcade', 'Máquinas arcade clásicas, consolas de los 90 y torneo de Street Fighter.',
 'Una noche para revivir los clásicos: más de 40 máquinas arcade en modo libre, consolas retro y un torneo de Street Fighter II con premios para los tres primeros lugares.',
 'RETRO', 'Street Fighter 6', 'PRESENCIAL', '2026-11-28', '19:30:00', 'Concepción', 'Galpón Cultural Bío Bío, Calle Prat 450, Concepción', NULL, 'retro.svg', 410, FALSE),
(5, 'Indie Game Jam Norte', 'Crea un videojuego en 48 horas junto a otros desarrolladores.',
 'Jam presencial para programadores, artistas y músicos. Se forman equipos el primer día y se presentan los prototipos al cierre ante un jurado de la industria local.',
 'INDIE', 'Desarrollo propio', 'PRESENCIAL', '2026-12-12', '09:00:00', 'Antofagasta', 'Centro de Innovación Costa Norte, Av. Grecia 1500, Antofagasta', NULL, 'indie.svg', 320, TRUE),
(6, 'Copa Sur de League of Legends', 'Torneo abierto 5v5 con clasificatorias online y final transmitida.',
 'Las clasificatorias y la final se juegan online. Inscripción gratuita por equipo; la final se transmite en vivo con casteo en español.',
 'ESPORTS', 'League of Legends', 'ONLINE', '2027-01-16', '16:00:00', 'Online', NULL, 'https://twitch.tv/ligasurgaming', 'esports.svg', 870, FALSE),
(7, 'Encuentro Smash La Serena', 'Torneo de Super Smash Bros. Ultimate y zona de juego libre.',
 'Torneo de singles y dobles en formato de doble eliminación. Las consolas están disponibles para juego libre durante toda la jornada.',
 'ESPORTS', 'Super Smash Bros. Ultimate', 'PRESENCIAL', '2027-02-06', '12:00:00', 'La Serena', 'Centro Cultural Santa Inés, Almagro 250, La Serena', NULL, 'esports.svg', 290, FALSE),
(8, 'Expo Desarrolladores Chilenos', 'Muestra de juegos nacionales, charlas y ronda de negocios.',
 'Estudios chilenos muestran sus proyectos, con charlas sobre publicación, financiamiento y diseño. Incluye una ronda de reuniones con publishers.',
 'INDIE', 'Desarrollo propio', 'PRESENCIAL', '2027-03-13', '10:00:00', 'Santiago', 'Centro Cultural GAM, Av. Libertador Bernardo O''Higgins 227, Santiago', 'https://youtube.com/@expodevschile', 'indie.svg', 530, TRUE),
(9, 'Torneo Online Rocket League 2v2', 'Torneo relámpago 2v2 abierto a todo Chile, sin salir de casa.',
 'Formato suizo con fase final de eliminación directa. Partidas en servidores sudamericanos y transmisión de las semifinales y la final.',
 'ESPORTS', 'Rocket League', 'ONLINE', '2026-11-22', '18:00:00', 'Online', NULL, 'https://twitch.tv/rocketcl', 'esports.svg', 450, FALSE),
(10, 'Speedrun Retro Maratón', 'Maratón online de speedruns de clásicos con fines benéficos.',
 '24 horas de speedruns de juegos clásicos transmitidos en vivo. Las donaciones van a una fundación de educación digital.',
 'RETRO', 'Varios', 'ONLINE', '2026-12-19', '12:00:00', 'Online', NULL, 'https://twitch.tv/speedrunretrocl', 'retro.svg', 380, FALSE);

INSERT INTO evento_organizador (evento_id, orden, nombre) VALUES
(1, 0, 'Liga Andina eSports'), (1, 1, 'Productora Nivel 99'),
(2, 0, 'Club Puerto Byte'), (2, 1, 'Universidad Técnica del Pacífico'),
(3, 0, 'GamerFest Producciones'), (3, 1, 'Asociación Chilena de Videojuegos'),
(4, 0, 'Colectivo Pixel Sur'),
(5, 0, 'Comunidad Devs del Norte'), (5, 1, 'Incubadora Atacama Tech'),
(6, 0, 'Liga Sur Gaming'),
(7, 0, 'Smash Coquimbo'),
(8, 0, 'Asociación Chilena de Videojuegos'), (8, 1, 'Corporación Cultura Digital'),
(9, 0, 'Comunidad Rocket Chile'),
(10, 0, 'Speedrun Chile');

INSERT INTO evento_expositor (evento_id, orden, nombre) VALUES
(1, 0, 'Equipo Cóndor Gaming'), (1, 1, 'Caster: Francisca "Fran" Vidal'), (1, 2, 'Coach: Matías Soto'),
(2, 0, 'Ingeniero de redes Pablo Araya'), (2, 1, 'Streamer: LaZorraGamer'),
(3, 0, 'Estudio Tilt Games'), (3, 1, 'Cosplayer invitada: Aurora Kawaii'), (3, 2, 'Desarrollador: Ignacio Pérez'),
(4, 0, 'Coleccionista Rodrigo "Mr. Arcade" Fuentes'),
(5, 0, 'Mentora: Javiera Castillo (game design)'), (5, 1, 'Estudio Desierto Digital'),
(6, 0, 'Caster: Tomás "Toto" Herrera'), (6, 1, 'Árbitro oficial: Valentina Leiva'),
(7, 0, 'Jugador invitado: Felipe "Kirbo" Díaz'),
(8, 0, 'Estudio Tilt Games'), (8, 1, 'Estudio Desierto Digital'), (8, 2, 'Publisher Andes Interactive'),
(9, 0, 'Caster: Josefa "Jojo" Pinto'),
(10, 0, 'Runner invitado: Benjamín "Benji" Torres');

INSERT INTO evento_requisito (evento_id, orden, descripcion) VALUES
(1, 0, 'Entrada general o credencial de prensa'), (1, 1, 'Menores de 14 años acompañados por un adulto'),
(2, 0, 'Traer PC o notebook propio y cable de red'), (2, 1, 'Inscripción previa con cupo limitado'), (2, 2, 'Mayores de 16 años'),
(3, 0, 'Entrada por día o pase de fin de semana'), (3, 1, 'Cosplay sin armas reales ni objetos punzantes'),
(4, 0, 'Mayores de 18 años'), (4, 1, 'Inscripción al torneo hasta una hora antes'),
(5, 0, 'Notebook propio con motor de juego instalado'), (5, 1, 'Inscripción individual o por equipo de hasta 4 personas'),
(6, 0, 'Equipo de 5 jugadores más 1 suplente'), (6, 1, 'Cuentas nivel 30 o superior en el servidor LAS'),
(7, 0, 'Inscripción previa en el formulario del evento'), (7, 1, 'Traer control propio'),
(8, 0, 'Registro gratuito en el sitio del evento'),
(9, 0, 'Pareja de jugadores con cuentas en servidor SAM'), (9, 1, 'Conexión estable y Discord para la coordinación'),
(10, 0, 'Para participar como runner: postulación previa'), (10, 1, 'Para ver la transmisión: sin requisitos');

INSERT INTO evento_servicio (evento_id, servicio) VALUES
(1, 'ESTACIONAMIENTO'), (1, 'LOCOMOCION'), (1, 'COMIDA'),
(2, 'COMIDA'), (2, 'ALOJAMIENTO'), (2, 'LOCOMOCION'),
(3, 'ESTACIONAMIENTO'), (3, 'LOCOMOCION'), (3, 'COMIDA'), (3, 'ALOJAMIENTO'),
(4, 'COMIDA'), (4, 'LOCOMOCION'),
(5, 'COMIDA'), (5, 'ALOJAMIENTO'), (5, 'ESTACIONAMIENTO'),
(7, 'LOCOMOCION'), (7, 'COMIDA'),
(8, 'LOCOMOCION'), (8, 'COMIDA');

INSERT INTO agenda_item (evento_id, hora_inicio, hora_fin, actividad) VALUES
(1, '14:00:00', '15:00:00', 'Apertura de puertas y zona de sponsors'),
(1, '15:00:00', '18:00:00', 'Final de la llave superior'),
(1, '18:30:00', '21:00:00', 'Gran final y premiación'),
(2, '10:00:00', '12:00:00', 'Acreditación e instalación de equipos'),
(2, '12:00:00', '20:00:00', 'Torneo de Counter-Strike 2'),
(2, '20:00:00', '23:59:00', 'Juego libre y torneo de Minecraft'),
(3, '11:00:00', '13:00:00', 'Inauguración y recorrido por pabellones'),
(3, '15:00:00', '17:00:00', 'Charlas de la industria'),
(3, '18:00:00', '20:00:00', 'Concurso de cosplay'),
(4, '19:30:00', '21:00:00', 'Arcades en modo libre'),
(4, '21:00:00', '23:30:00', 'Torneo de Street Fighter'),
(5, '09:00:00', '10:00:00', 'Presentación de la temática y formación de equipos'),
(5, '10:00:00', '23:00:00', 'Desarrollo de prototipos'),
(6, '16:00:00', '18:00:00', 'Semifinales online'),
(6, '18:30:00', '20:30:00', 'Final transmitida'),
(7, '12:00:00', '16:00:00', 'Fase de grupos'),
(7, '16:30:00', '19:00:00', 'Llave final'),
(8, '10:00:00', '13:00:00', 'Muestra de juegos'),
(8, '15:00:00', '18:00:00', 'Ronda de negocios'),
(9, '18:00:00', '20:00:00', 'Fase suiza'),
(9, '20:00:00', '22:00:00', 'Semifinales y final'),
(10, '12:00:00', '23:59:00', 'Bloque 1 de speedruns');
