-- Administrador inicial con datos ficticios. Correo: admin@convive.test · Contrasena: Admin1234
INSERT INTO usuario (nombre, correo, contrasena_hash, rol)
VALUES ('Administrador', 'admin@convive.test',
        '$2a$10$clN8f8OqfMz9Hn.HEl1yE./fGhLG7UkpZ8XEnM0qLd8TkiWHV8L/W', 'ADMINISTRADOR');
