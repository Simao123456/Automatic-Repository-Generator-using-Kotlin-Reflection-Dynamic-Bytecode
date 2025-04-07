-- Inserir brokers
INSERT INTO brokers (name, email,company) VALUES
      ('Ana Marques', 'ana@realbrokers.com','ERA'),
      ('João Silva', 'joao@realbrokers.com', 'Remax');

-- Inserir clients
INSERT INTO clients (name, email, phone,age) VALUES
      ('Carlos Pinto', 'carlos.pinto@gmail.com', '912345678', 44),
      ('Marta Costa', 'marta.costa@gmail.com', '913456789',25);

-- Inserir propriedades
INSERT INTO properties (title, description, price, location, type, status, broker_id) VALUES
    ('Apartamento T2 com vista mar', 'Apartamento moderno a 5 minutos da praia.', 250000.00, 'Porto', 'APARTMENT', 'FOR_SALE', 1),
    ('Moradia V4 com jardim', 'Espaçosa moradia com piscina e jardim.', 450000.00, 'Lisboa', 'HOUSE', 'SOLD', 2),
    ('Estúdio no centro histórico', 'Ideal para investimento ou arrendamento.', 120000.00, 'Coimbra', 'STUDIO', 'FOR_SALE', 1);

-- Inserir interesses
INSERT INTO interests (client_id, property_id) VALUES
    (1, 1),
    (1, 3),
    (2, 2);
