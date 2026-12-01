-- Catálogo de marcas y modelos de vehículos para los selectores del formulario.
CREATE TABLE marcas_vehiculo (
  id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  nombre VARCHAR(60) NOT NULL,
  activo BOOLEAN     NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX ux_marcas_vehiculo_nombre ON marcas_vehiculo (lower(nombre));

CREATE TABLE modelos_vehiculo (
  id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  marca_id BIGINT      NOT NULL REFERENCES marcas_vehiculo(id),
  nombre   VARCHAR(60) NOT NULL,
  activo   BOOLEAN     NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX ux_modelos_vehiculo_marca_nombre ON modelos_vehiculo (marca_id, lower(nombre));

-- Datos iniciales: una fila por marca con sus modelos separados por coma.
CREATE TEMP TABLE tmp_marcas_modelos (marca VARCHAR(60), modelos TEXT) ON COMMIT DROP;
INSERT INTO tmp_marcas_modelos (marca, modelos) VALUES
('Toyota', 'Yaris, Corolla, Corolla Cross, Hilux, RAV4, Land Cruiser, Prado, Fortuner, Rush, Avanza, Camry, C-HR, 4Runner, Etios, Innova'),
('Nissan', 'Versa, Sentra, March, Kicks, Qashqai, X-Trail, Frontier, NP300, Navara, Murano, Note, Juke, Tiida, V16'),
('Chevrolet', 'Sail, Spark, Aveo, Onix, Cruze, Tracker, Captiva, Groove, Equinox, Silverado, S10, D-Max, Colorado, Trailblazer, Joy, Prisma, Montana'),
('Hyundai', 'Accent, Elantra, i10, i20, Tucson, Santa Fe, Creta, Kona, Venue, Grand i10, H-1, Porter, Palisade, Ioniq'),
('Kia', 'Morning, Rio, Cerato, Soluto, Sportage, Sorento, Seltos, Sonet, Carens, Stonic, Niro, Picanto, Carnival, Frontier'),
('Ford', 'Fiesta, Focus, Escape, Explorer, Ranger, F-150, EcoSport, Territory, Edge, Bronco, Maverick, Transit, Mustang, Kuga'),
('Volkswagen', 'Gol, Polo, Virtus, Jetta, Golf, Tiguan, T-Cross, Taos, Amarok, Saveiro, Passat, Touareg, Nivus, Voyage, Caddy'),
('Mazda', 'Mazda 2, Mazda 3, Mazda 6, CX-3, CX-30, CX-5, CX-9, BT-50, MX-5'),
('Mitsubishi', 'Mirage, Lancer, ASX, Outlander, L200, Montero, Montero Sport, Eclipse Cross, Space Star, Colt'),
('Suzuki', 'Alto, Celerio, Swift, Baleno, Ciaz, Dzire, Ertiga, Vitara, Grand Vitara, S-Cross, Jimny, Fronx, APV'),
('Honda', 'Fit, City, Civic, Accord, HR-V, CR-V, WR-V, BR-V, Pilot, Odyssey, Jazz'),
('Renault', 'Kwid, Clio, Symbol, Logan, Sandero, Stepway, Duster, Captur, Koleos, Oroch, Kangoo, Megane, Fluence, Master'),
('Peugeot', '208, 2008, 301, 308, 3008, 5008, 408, 508, Partner, Rifter, Expert, Boxer, Landtrek'),
('Citroën', 'C3, C4, C5 Aircross, Berlingo, C-Elysée, C3 Aircross, Jumpy, Jumper, C4 Cactus'),
('Subaru', 'Impreza, Legacy, Forester, XV, Outback, WRX, Crosstrek, BRZ'),
('Mercedes-Benz', 'Clase A, Clase B, Clase C, Clase E, Clase S, CLA, GLA, GLB, GLC, GLE, GLS, Sprinter, Vito, Clase G'),
('BMW', 'Serie 1, Serie 2, Serie 3, Serie 4, Serie 5, Serie 7, X1, X2, X3, X4, X5, X6, X7, Z4, i3'),
('Audi', 'A1, A3, A4, A5, A6, Q2, Q3, Q5, Q7, Q8, TT, e-tron'),
('Chery', 'Tiggo 2, Tiggo 3, Tiggo 4, Tiggo 7, Tiggo 8, Arrizo 5, QQ, Arrizo 6, Omoda 5, Tiggo 2 Pro'),
('MG', 'MG 3, MG 5, MG 6, ZS, HS, RX5, GT, MG 4, ZX, One'),
('Great Wall', 'Wingle 5, Wingle 6, Poer, Haval H6, Haval Jolion, Haval H2, Voleex C30, Steed'),
('JAC', 'JS2, JS3, JS4, JS6, T6, T8, T9, J7, Refine, Sunray, S2, S3, E-JS1'),
('Maxus', 'T60, T70, T90, D60, D90, G10, V80, V90, Deliver 9, EV30'),
('Changan', 'CS15, CS35, CS55, CS75, Hunter, Alsvin, Uni-T, Uni-K, Van, Star'),
('JMC', 'Vigus, Grand Avenue, Carrying, Teshun, Conquer, Vigus Pro, Touring'),
('SsangYong / KGM', 'Actyon, Korando, Tivoli, Rexton, Musso, Torres, Rodius, Kyron, Grand Musso'),
('Volvo', 'S60, S90, XC40, XC60, XC90, V40, V60, V90, C40'),
('Dodge', 'Journey, Durango, RAM 1500, RAM 2500, Challenger, Charger, Neon, Dart, Caliber'),
('Jeep', 'Renegade, Compass, Cherokee, Grand Cherokee, Wrangler, Gladiator, Commander, Patriot'),
('Fiat', 'Uno, Argo, Cronos, Pulse, Fastback, Mobi, Strada, Toro, Fiorino, Ducato, Palio, Siena, 500, Doblo');

INSERT INTO marcas_vehiculo (nombre)
SELECT marca FROM tmp_marcas_modelos ORDER BY marca;

INSERT INTO modelos_vehiculo (marca_id, nombre)
SELECT DISTINCT ON (m.id, lower(btrim(x.modelo))) m.id, btrim(x.modelo)
FROM tmp_marcas_modelos t
JOIN marcas_vehiculo m ON m.nombre = t.marca
CROSS JOIN LATERAL regexp_split_to_table(t.modelos, ',') AS x(modelo)
WHERE btrim(x.modelo) <> '';
