
CREATE TABLE IF NOT EXISTS encargado
(
    id_encargado BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(30) NOT NULL,
    primer_apellido VARCHAR(30) NOT NULL,
    segundo_apellido VARCHAR(30)
    );

CREATE TABLE IF NOT EXISTS proyector
(
    id_proyector BIGINT AUTO_INCREMENT PRIMARY KEY,
    modelo VARCHAR(30) NOT NULL,
    marca VARCHAR(30) NOT NULL
    );

CREATE TABLE IF NOT EXISTS sala
(
    id_sala BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero INT NOT NULL,
    capacidad INT NOT NULL,
    tiene_3d BOOLEAN NOT NULL,
    id_encargado BIGINT NOT NULL UNIQUE,
    id_proyector BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (id_encargado) REFERENCES encargado(id_encargado),
    FOREIGN KEY (id_proyector) REFERENCES proyector(id_proyector)
    );

CREATE TABLE IF NOT EXISTS pelicula
(
    id_pelicula BIGINT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(30) NOT NULL,
    sinopsis VARCHAR(300) NOT NULL,
    fecha_estreno DATE NOT NULL,
    mayor_edad BOOLEAN NOT NULL,
    imagen VARCHAR(100)
    );

CREATE TABLE IF NOT EXISTS actor
(
    id_actor BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(20) NOT NULL,
    primer_apellido VARCHAR(50) NOT NULL,
    segundo_apellido VARCHAR(50),
    fecha_nacimiento DATE NOT NULL,
    nacionalidad VARCHAR(30) NOT NULL
    );

CREATE TABLE IF NOT EXISTS sesion
(
    id_sesion BIGINT AUTO_INCREMENT PRIMARY KEY,
    fecha_sesion DATE NOT NULL,
    hora TIME NOT NULL,
    precio DECIMAL(6,2) NOT NULL,
    sesion_am BOOLEAN NOT NULL,
    id_pelicula BIGINT NOT NULL,
    id_sala BIGINT NOT NULL,
    FOREIGN KEY (id_pelicula) REFERENCES pelicula(id_pelicula),
    FOREIGN KEY (id_sala) REFERENCES sala(id_sala)
    );

CREATE TABLE IF NOT EXISTS pelicula_actor
(
    id_pelicula BIGINT NOT NULL,
    id_actor BIGINT NOT NULL,
    PRIMARY KEY (id_pelicula, id_actor),
    FOREIGN KEY (id_pelicula) REFERENCES pelicula(id_pelicula),
    FOREIGN KEY (id_actor)
    REFERENCES actor(id_actor)
    );


CREATE TABLE IF NOT EXISTS users (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(100)  NULL,
    enabled BOOLEAN NOT NULL,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    image VARCHAR(255),
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_password_change_date TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS roles (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
name VARCHAR(50) UNIQUE NOT NULL
    );

CREATE TABLE IF NOT EXISTS user_roles (
user_id BIGINT NOT NULL,
role_id BIGINT NOT NULL,
PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS user_identities (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    provider VARCHAR(50) NOT NULL,
    provider_user_id VARCHAR(100) NOT NULL,
    provider_username VARCHAR(100),
    email VARCHAR(150),
    avatar_url VARCHAR(500),
    linked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_at TIMESTAMP NULL,
    user_id BIGINT NOT NULL,
    UNIQUE KEY uk_provider_user (provider, provider_user_id),
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
    );
