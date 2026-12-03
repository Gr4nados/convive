-- Datos ficticios de Sprint 2 (solo perfil "demo").
-- El propietario tiene tambien la unidad 1-102, que no tiene cuotas: sirve para reservar sin mora.
INSERT INTO vinculo (unidad_id, usuario_id, tipo, desde)
SELECT u.id, p.id, 'PROPIETARIO', CURRENT_DATE FROM unidad u, usuario p
 WHERE u.torre = '1' AND u.numero = '102' AND p.correo = 'propietario@convive.test';

-- Cuota del mes pasado de la 1-101 (ya vencida): presupuesto 10.000.000 x 1,25 % = 125.000
INSERT INTO generacion_cuotas (periodo, presupuesto, generada_por, generada_en)
VALUES (date_trunc('month', CURRENT_DATE - INTERVAL '1 month')::date, 10000000.00, 'contador@convive.test', now());

INSERT INTO cuota (generacion_id, unidad_id, periodo, valor, saldo, vence)
SELECT g.id, u.id, g.periodo, 125000.00, 75000.00, g.periodo + 9
  FROM generacion_cuotas g, unidad u WHERE u.torre = '1' AND u.numero = '101';

-- Pago parcial de 50.000 con su recibo
INSERT INTO pago (unidad_id, valor, fecha, registrado_por, recibo_numero)
SELECT u.id, 50000.00, now(), 'contador@convive.test', nextval('recibo_seq')
  FROM unidad u WHERE u.torre = '1' AND u.numero = '101';

INSERT INTO aplicacion_pago (pago_id, cuota_id, valor)
SELECT p.id, c.id, 50000.00 FROM pago p, cuota c WHERE c.saldo = 75000.00 AND p.valor = 50000.00;

-- Una reserva confirmada de la 1-102 dentro de diez dias
INSERT INTO reserva (codigo, zona_id, unidad_id, reservada_por, fecha, hora_inicio, hora_fin, tarifa, estado, creada_en)
SELECT 'RV-' || lpad(nextval('reserva_seq')::text, 6, '0'), z.id, u.id, 'propietario@convive.test',
       CURRENT_DATE + 10, '15:00', '18:00', z.tarifa, 'CONFIRMADA', now()
  FROM zona_comun z, unidad u WHERE z.nombre = 'Zona BBQ' AND u.torre = '1' AND u.numero = '102';
