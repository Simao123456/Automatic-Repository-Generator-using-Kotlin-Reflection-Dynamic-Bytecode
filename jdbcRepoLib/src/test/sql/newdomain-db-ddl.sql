-- ENUM Types
CREATE TYPE Type AS ENUM ('APARTMENT', 'HOUSE', 'STUDIO', 'LAND');
CREATE TYPE status AS ENUM ('FOR_SALE', 'SOLD', 'RENTED');
CREATE TYPE company AS ENUM ('Selfemployed', 'Remax', 'Century21', 'ERA');

-- Tabela de Clientes
CREATE TABLE clients (
    client_id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20),
    age INTEGER CHECK (age >= 18) -- Adicionando restrição de idade mínima
);

-- Tabela de Brokers
CREATE TABLE brokers (
    broker_id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    company company_name, Default 'Selfemployed'
);

-- Tabela de Propriedades
CREATE TABLE properties (
   property_id SERIAL PRIMARY KEY,
   title VARCHAR(150) NOT NULL,
   description TEXT,
   price DECIMAL(12,2) NOT NULL,
   location VARCHAR(100),
   type property_type NOT NULL,
   status property_status DEFAULT 'FOR_SALE',
   broker_id INTEGER REFERENCES brokers(broker_id) ON DELETE SET NULL
);

-- Tabela de Interesses
CREATE TABLE interests (
   client_id INTEGER REFERENCES clients(client_id) ON DELETE CASCADE,
   property_id INTEGER REFERENCES properties(property_id) ON DELETE CASCADE,
   interest_date DATE DEFAULT CURRENT_DATE,
   PRIMARY KEY (client_id, property_id)
);
