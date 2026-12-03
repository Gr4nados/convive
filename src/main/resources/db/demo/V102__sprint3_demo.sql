-- Datos ficticios de Sprint 3 (solo perfil "demo").
-- Los intereses de mora de la cuota vencida de la 1-101 los crea solo la aplicacion al arrancar (D-20).

-- Un pase para hoy (para probar la porteria) y uno de mañana
INSERT INTO pase_visitante (codigo, unidad_id, visitante, fecha_visita, creado_por, creado_en)
SELECT 'demo-pase-hoy', u.id, 'Carlos Visitante', CURRENT_DATE, 'propietario@convive.test', now()
  FROM unidad u WHERE u.torre = '1' AND u.numero = '101';

INSERT INTO pase_visitante (codigo, unidad_id, visitante, fecha_visita, creado_por, creado_en)
SELECT 'demo-pase-manana', u.id, 'Lucia Invitada', CURRENT_DATE + 1, 'propietario@convive.test', now()
  FROM unidad u WHERE u.torre = '1' AND u.numero = '101';

-- Un paquete sin entregar
INSERT INTO paquete (unidad_id, descripcion, registrado_por, recibido_en)
SELECT u.id, 'Caja mediana de una tienda en linea', 'vigilante@convive.test', now()
  FROM unidad u WHERE u.torre = '1' AND u.numero = '101';

-- Dos PQRS: una radicada y otra ya resuelta
INSERT INTO pqrs (numero, tipo, asunto, descripcion, estado, usuario_id, creada_en)
SELECT nextval('pqrs_seq'), 'QUEJA', 'Ruido en la noche', 'Hay musica alta en el piso de arriba despues de las 11 pm.',
       'RADICADA', p.id, now()
  FROM usuario p WHERE p.correo = 'residente@convive.test';

INSERT INTO pqrs (numero, tipo, asunto, descripcion, estado, usuario_id, creada_en, respuesta, respondida_por, respondida_en)
SELECT nextval('pqrs_seq'), 'SUGERENCIA', 'Mas bicicleteros', 'Seria bueno instalar mas bicicleteros en el parqueadero.',
       'RESUELTA', p.id, now() - INTERVAL '2 days',
       'Gracias, lo llevaremos a la proxima reunion del Consejo.', 'admin@convive.test', now() - INTERVAL '1 day'
  FROM usuario p WHERE p.correo = 'propietario@convive.test';
