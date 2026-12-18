-- Executar no banco ebac_microsservicos_modulo59 como postgres.
-- Pré-requisitos: banco e quatro usuários já criados.
-- Preparação inicial: os quatro schemas ainda não devem existir.
-- Não executar novamente em um ambiente já preparado.


SELECT datname, pg_get_userbyid(datdba) AS proprietario
FROM pg_database
WHERE datname = 'ebac_microsservicos_modulo59';

SELECT rolname, rolcanlogin, rolsuper, rolcreatedb, rolcreaterole
FROM pg_roles
WHERE rolname IN (
    'ebac59_clientes_app',
    'ebac59_produtos_app',
    'ebac59_fretes_app',
    'ebac59_orcamentos_app'
)
ORDER BY rolname;

SELECT current_database(), current_user;

BEGIN;

-- Somente os usuários autorizados poderão conectar ao banco.
REVOKE ALL ON DATABASE ebac_microsservicos_modulo59 FROM PUBLIC;

GRANT CONNECT ON DATABASE ebac_microsservicos_modulo59
TO ebac59_clientes_app,
   ebac59_produtos_app,
   ebac59_fretes_app,
   ebac59_orcamentos_app;

-- Os serviços utilizarão seus próprios schemas.
REVOKE ALL ON SCHEMA public FROM PUBLIC;

CREATE SCHEMA clientes
    AUTHORIZATION ebac59_clientes_app;

CREATE SCHEMA produtos
    AUTHORIZATION ebac59_produtos_app;

CREATE SCHEMA fretes
    AUTHORIZATION ebac59_fretes_app;

CREATE SCHEMA orcamentos
    AUTHORIZATION ebac59_orcamentos_app;

-- Remove permissões gerais nos schemas dos serviços.
REVOKE ALL ON SCHEMA clientes, produtos, fretes, orcamentos
FROM PUBLIC;

-- Define o schema padrão de cada usuário neste banco.
ALTER ROLE ebac59_clientes_app
    IN DATABASE ebac_microsservicos_modulo59
    SET search_path TO clientes;

ALTER ROLE ebac59_produtos_app
    IN DATABASE ebac_microsservicos_modulo59
    SET search_path TO produtos;

ALTER ROLE ebac59_fretes_app
    IN DATABASE ebac_microsservicos_modulo59
    SET search_path TO fretes;

ALTER ROLE ebac59_orcamentos_app
    IN DATABASE ebac_microsservicos_modulo59
    SET search_path TO orcamentos;

COMMIT;

SELECT
    nspname AS schema,
    pg_get_userbyid(nspowner) AS proprietario
FROM pg_namespace
WHERE nspname IN ('clientes', 'produtos', 'fretes', 'orcamentos')
ORDER BY nspname;

SELECT
    r.rolname AS usuario,
    n.nspname AS schema,
    has_schema_privilege(r.oid, n.oid, 'USAGE') AS pode_acessar,
    has_schema_privilege(r.oid, n.oid, 'CREATE') AS pode_criar
FROM pg_roles r
CROSS JOIN pg_namespace n
WHERE r.rolname IN (
    'ebac59_clientes_app',
    'ebac59_produtos_app',
    'ebac59_fretes_app',
    'ebac59_orcamentos_app'
)
AND n.nspname IN (
    'clientes',
    'produtos',
    'fretes',
    'orcamentos'
)
ORDER BY r.rolname, n.nspname;