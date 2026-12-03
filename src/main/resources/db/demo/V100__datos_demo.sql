-- Datos ficticios para probar los 7 roles. Solo se cargan con el perfil "demo".
-- Todos los usuarios de demostracion tienen la contrasena: Demo1234
INSERT INTO usuario (nombre, correo, contrasena_hash, rol) VALUES
 ('Camila Rojas',    'contador@convive.test',   '$2a$10$IAMJdwdH0pC/7LDHP0t27udZ89J4Ft.tpfNV2uO2kcTyfGbklY/US', 'CONTADOR'),
 ('Andres Prieto',   'propietario@convive.test','$2a$10$IAMJdwdH0pC/7LDHP0t27udZ89J4Ft.tpfNV2uO2kcTyfGbklY/US', 'PROPIETARIO'),
 ('Laura Mejia',     'residente@convive.test',  '$2a$10$IAMJdwdH0pC/7LDHP0t27udZ89J4Ft.tpfNV2uO2kcTyfGbklY/US', 'RESIDENTE'),
 ('Hector Duarte',   'vigilante@convive.test',  '$2a$10$IAMJdwdH0pC/7LDHP0t27udZ89J4Ft.tpfNV2uO2kcTyfGbklY/US', 'VIGILANTE'),
 ('Marta Salazar',   'consejo@convive.test',    '$2a$10$IAMJdwdH0pC/7LDHP0t27udZ89J4Ft.tpfNV2uO2kcTyfGbklY/US', 'CONSEJO'),
 ('Ricardo Pinzon',  'revisor@convive.test',    '$2a$10$IAMJdwdH0pC/7LDHP0t27udZ89J4Ft.tpfNV2uO2kcTyfGbklY/US', 'REVISOR_FISCAL');

INSERT INTO unidad (torre, numero, coeficiente) VALUES
 ('1', '101', 1.2500), ('1', '102', 1.2500), ('1', '201', 1.5000), ('2', '101', 1.7500);

INSERT INTO vinculo (unidad_id, usuario_id, tipo, desde)
SELECT u.id, p.id, 'PROPIETARIO', CURRENT_DATE FROM unidad u, usuario p
 WHERE u.torre = '1' AND u.numero = '101' AND p.correo = 'propietario@convive.test';
INSERT INTO vinculo (unidad_id, usuario_id, tipo, desde)
SELECT u.id, r.id, 'RESIDENTE', CURRENT_DATE FROM unidad u, usuario r
 WHERE u.torre = '1' AND u.numero = '101' AND r.correo = 'residente@convive.test';

INSERT INTO zona_comun (nombre, hora_apertura, hora_cierre, aforo, duracion_maxima_min, tarifa) VALUES
 ('Salon social', '08:00', '22:00', 40, 240, 80000.00),
 ('Gimnasio',     '05:00', '21:00', 12,  90, NULL),
 ('Zona BBQ',     '10:00', '20:00', 20, 180, 50000.00);
