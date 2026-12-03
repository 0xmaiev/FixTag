-- Version of 06/12, uses the values added by 0002.
--
-- Citizens have accounts without an organization. Public entities are a third kind of
-- organization: they have support staff, technicians and a gestor like a manufacturer, an area
-- (a centre and a radius) where the problems citizens report are theirs, and they can own
-- equipment made by a manufacturer, like a client. An incident is public when the organization
-- that owns it is a public entity: either a problem in a public space (no machine, the entity
-- owns and handles it) or a problem with the entity's equipment (handled by its manufacturer).

CREATE TYPE incident_category AS ENUM
    ('iluminacao', 'pavimento', 'mobiliario_urbano', 'limpeza', 'sinalizacao', 'outro');

-- The area of a public entity, used to pick which one a report in a public space goes to.
ALTER TABLE organizations
    ADD COLUMN area_latitude  double precision,
    ADD COLUMN area_longitude double precision,
    ADD COLUMN area_radius_km real,
    ADD CONSTRAINT organizations_area_only_public_entities CHECK (
        (kind = 'entidade_publica') = (area_latitude IS NOT NULL)
        AND (area_latitude IS NULL) = (area_longitude IS NULL)
        AND (area_latitude IS NULL) = (area_radius_km IS NULL)),
    ADD CONSTRAINT organizations_area_valid CHECK (
        area_latitude BETWEEN -90 AND 90
        AND area_longitude BETWEEN -180 AND 180
        AND area_radius_km > 0);

-- A public entity can buy equipment from a manufacturer, like a client.
ALTER TABLE client_manufacturers
    DROP CONSTRAINT client_manufacturers_client_kind_check,
    ADD CONSTRAINT client_manufacturers_client_kind_check
        CHECK (client_kind IN ('cliente', 'entidade_publica'));

-- Citizens are the only accounts without an organization. COALESCE turns the NULL a CASE gives
-- when nothing matches into a failure, a CHECK would let NULL through.
ALTER TABLE users
    ALTER COLUMN organization_id DROP NOT NULL,
    ALTER COLUMN organization_kind DROP NOT NULL,
    DROP CONSTRAINT users_role_matches_organization,
    ADD CONSTRAINT users_role_matches_organization CHECK (COALESCE(CASE
        WHEN role = 'cidadao' THEN organization_id IS NULL AND organization_kind IS NULL
        WHEN organization_id IS NULL OR organization_kind IS NULL THEN false
        WHEN organization_kind = 'cliente' THEN role IN ('operador', 'gestor')
        -- a manufacturer and a public entity have the same staff
        ELSE role IN ('assistencia', 'tecnico', 'gestor')
    END, false));

-- Where a machine is, so the incidents reported on it without GPS can still go on the map.
ALTER TABLE machines
    ADD COLUMN latitude  double precision,
    ADD COLUMN longitude double precision,
    ADD CONSTRAINT machines_location_complete CHECK ((latitude IS NULL) = (longitude IS NULL)),
    ADD CONSTRAINT machines_location_valid CHECK (
        latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180);

-- A problem in a public space has no machine: it has a category and a location instead, and the
-- public entity both owns and handles it. place_kind only exists so the foreign key can check
-- that the owner really is a public entity, and is NULL (not checked) for machine incidents.
-- Severity stays empty until support staff triage a citizen's report.
ALTER TABLE incidents
    ALTER COLUMN machine_id DROP NOT NULL,
    ALTER COLUMN severity DROP NOT NULL,
    ADD COLUMN category incident_category,
    ADD COLUMN address  text,
    ADD COLUMN place_kind org_kind GENERATED ALWAYS AS (
        CASE WHEN machine_id IS NULL THEN 'entidade_publica'::org_kind END) STORED,
    ADD FOREIGN KEY (organization_id) REFERENCES organizations (id),
    ADD FOREIGN KEY (handled_by) REFERENCES organizations (id),
    ADD CONSTRAINT incidents_public_space_owner
        FOREIGN KEY (organization_id, place_kind) REFERENCES organizations (id, kind),
    ADD CONSTRAINT incidents_machine_or_public_space CHECK (CASE
        WHEN machine_id IS NOT NULL THEN category IS NULL
        ELSE category IS NOT NULL AND latitude IS NOT NULL AND organization_id = handled_by
    END);
-- a citizen's sync covers every public incident, not one organization's
CREATE INDEX incidents_sync_idx ON incidents (updated_at, id);

-- Triage sets the severity through the history, like the status and the technician.
ALTER TABLE incident_updates
    ADD COLUMN new_severity incident_severity,
    DROP CONSTRAINT incident_updates_check,
    ADD CONSTRAINT incident_updates_not_empty CHECK (message IS NOT NULL
        OR new_status IS NOT NULL OR assigned_to IS NOT NULL OR new_severity IS NOT NULL);

CREATE OR REPLACE FUNCTION incident_updates_apply() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    UPDATE incidents
       SET status      = COALESCE(NEW.new_status, status),
           assigned_to = COALESCE(NEW.assigned_to, assigned_to),
           severity    = COALESCE(NEW.new_severity, severity)
     WHERE id = NEW.incident_id;
    RETURN NULL;
END $$;

-- «Também me afeta»: a citizen backs an incident that's already been reported instead of
-- reporting it again. One per citizen and incident.
CREATE TABLE incident_supports (
    incident_id uuid NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    user_id     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at  timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (incident_id, user_id)
);
CREATE INDEX incident_supports_user_idx ON incident_supports (user_id);

-- A new or withdrawn support changes the count every device shows, so it bumps updated_at.
CREATE FUNCTION incident_supports_touch_incident() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    UPDATE incidents SET updated_at = now()
     WHERE id = COALESCE(NEW.incident_id, OLD.incident_id);
    RETURN NULL;
END $$;

CREATE TRIGGER incident_supports_after_change
    AFTER INSERT OR DELETE ON incident_supports
    FOR EACH ROW EXECUTE FUNCTION incident_supports_touch_incident();

-- Attachment contents for the postgres storage option, for a host without a permanent disk.
-- With the default filesystem storage this table stays empty.
CREATE TABLE attachment_blobs (
    storage_key text PRIMARY KEY,
    data        bytea NOT NULL
);
