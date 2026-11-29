-- PostgreSQL initialization for LWflow database cluster
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

ALTER DATABASE lwflow SET timezone TO 'UTC';
