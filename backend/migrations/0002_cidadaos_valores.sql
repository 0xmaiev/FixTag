-- Version of 06/12: citizens report problems in public spaces, and public entities (a
-- municipality, for example) handle them. Only the new enum values are added here: Postgres
-- can't use a value added by ALTER TYPE in the same transaction, and each migration runs in
-- one, so 0003 is the one that uses them.
ALTER TYPE org_kind  ADD VALUE 'entidade_publica';
ALTER TYPE user_role ADD VALUE 'cidadao';
