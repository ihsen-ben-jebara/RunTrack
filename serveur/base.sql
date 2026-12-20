-- Base MySQL de RunTrack : à importer dans phpMyAdmin (onglet Importer)
CREATE DATABASE IF NOT EXISTS runtrack CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE runtrack;

CREATE TABLE IF NOT EXISTS users (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    nom      VARCHAR(100) NOT NULL,
    email    VARCHAR(150) NOT NULL UNIQUE,
    mdp      CHAR(64)     NOT NULL,               -- empreinte SHA-256
    role     VARCHAR(20)  NOT NULL DEFAULT 'coureur',
    objectif INT          NOT NULL DEFAULT 10     -- km par semaine
);

CREATE TABLE IF NOT EXISTS defis (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    uuid       VARCHAR(36)  NOT NULL UNIQUE,
    nom        VARCHAR(100) NOT NULL,
    distance_m INT          NOT NULL,
    duree_min  INT          NOT NULL
);

CREATE TABLE IF NOT EXISTS courses (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    uuid       VARCHAR(36)  NOT NULL UNIQUE,
    email      VARCHAR(150) NOT NULL,
    defi_uuid  VARCHAR(36)  NOT NULL,
    distance_m INT          NOT NULL,
    duree_s    INT          NOT NULL,
    reussie    TINYINT      NOT NULL,
    lat        DOUBLE       NULL,                 -- point de départ GPS
    lng        DOUBLE       NULL,
    date_ms    BIGINT       NOT NULL              -- millisecondes (Java)
);

-- Mêmes données de départ que DatabaseHelper.onCreate() côté Android
-- Coach : coach@runtrack.tn / admin123
INSERT IGNORE INTO users (nom, email, mdp, role, objectif) VALUES
    ('Coach', 'coach@runtrack.tn',
     '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'admin', 20);

INSERT IGNORE INTO defis (uuid, nom, distance_m, duree_min) VALUES
    ('defi-demo', 'Sprint démo', 200, 3),
    ('defi-2km', 'Footing 2 km', 2000, 20),
    ('defi-5km', '5 km', 5000, 40);
