-- Executar no banco ebac_microsservicos_modulo59 como postgres.
-- Esperado: cinco tabelas, cada uma pertencente ao seu serviço.
-- Na matriz de acesso, somente as tabelas do próprio serviço
-- devem apresentar pode_consultar = true.
-- A consulta de chaves estrangeiras entre schemas deve retornar zero linhas.

SELECT schemaname, tablename, tableowner
FROM pg_tables
WHERE schemaname IN (
    'clientes',
    'produtos',
    'fretes',
    'orcamentos'
)
ORDER BY schemaname, tablename;


SELECT
    r.rolname AS usuario,
    n.nspname AS schema,
    c.relname AS tabela,
    (
        has_schema_privilege(r.oid, n.oid, 'USAGE')
        AND has_table_privilege(r.oid, c.oid, 'SELECT')
    ) AS pode_consultar
FROM pg_roles r
CROSS JOIN pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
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
AND c.relkind = 'r'
ORDER BY r.rolname, n.nspname, c.relname;


SELECT
    origem_ns.nspname AS schema_origem,
    origem.relname AS tabela_origem,
    destino_ns.nspname AS schema_destino,
    destino.relname AS tabela_destino,
    fk.conname AS restricao
FROM pg_constraint fk
JOIN pg_class origem
    ON origem.oid = fk.conrelid
JOIN pg_namespace origem_ns
    ON origem_ns.oid = origem.relnamespace
JOIN pg_class destino
    ON destino.oid = fk.confrelid
JOIN pg_namespace destino_ns
    ON destino_ns.oid = destino.relnamespace
WHERE fk.contype = 'f'
AND origem_ns.nspname IN (
    'clientes',
    'produtos',
    'fretes',
    'orcamentos'
)
AND origem_ns.nspname <> destino_ns.nspname;


-- TESTE NEGATIVO: executar este bloco separadamente.
-- O SELECT deve falhar com permissão negada.
BEGIN;

SET LOCAL ROLE ebac59_clientes_app;

SELECT * FROM produtos.produtos;

-- Após o erro esperado, selecionar e executar SOMENTE a linha abaixo
-- para encerrar a transação e restaurar o papel anterior.
ROLLBACK;