-- Add stable business ids to the existing Inventory and Equipment tables.
--
-- Existing rows are numbered in physical (insertion) order so they line up with
-- the ids the app was already showing. New rows are numbered automatically by
-- the database, so the app never has to send an id.
--
-- Run this in the Supabase SQL Editor (or as a migration). It is idempotent and
-- safe to run more than once.

begin;

-- Prevent concurrent writes while rows are being numbered.
lock table "Inventory" in share row exclusive mode;
lock table "Equipment" in share row exclusive mode;

-- ------------------------------------------------------------------ Inventory
alter table "Inventory"
    add column if not exists "InventoryID" text;

create sequence if not exists inventory_id_seq;

-- Number rows that do not have an id yet, continuing after the highest
-- existing IVT number.
with existing as (
    select coalesce(
        max(nullif(regexp_replace("InventoryID", '\D', '', 'g'), '')::int),
        0
    ) as max_id
    from "Inventory"
    where "InventoryID" ~ '^IVT[0-9]+$'
),
numbered as (
    select ctid, row_number() over (order by ctid) as rn
    from "Inventory"
    where "InventoryID" is null or btrim("InventoryID") = ''
)
update "Inventory" as inv
set "InventoryID" = 'IVT' || to_char(existing.max_id + numbered.rn, 'FM00000')
from numbered, existing
where inv.ctid = numbered.ctid;

-- Continue the sequence after the highest existing id.
select setval(
    'inventory_id_seq',
    greatest(
        coalesce(
            max(nullif(regexp_replace("InventoryID", '\D', '', 'g'), '')::int),
            0
        ),
        1
    ),
    coalesce(
        max(nullif(regexp_replace("InventoryID", '\D', '', 'g'), '')::int),
        0
    ) > 0
)
from "Inventory";

alter table "Inventory"
    alter column "InventoryID"
    set default ('IVT' || to_char(nextval('inventory_id_seq'), 'FM00000'));

alter table "Inventory"
    alter column "InventoryID" set not null;

create unique index if not exists inventory_inventoryid_key
    on "Inventory" ("InventoryID");

-- ------------------------------------------------------------------ Equipment
alter table "Equipment"
    add column if not exists "EquipmentID" text;

create sequence if not exists equipment_id_seq;

with existing as (
    select coalesce(
        max(nullif(regexp_replace("EquipmentID", '\D', '', 'g'), '')::int),
        0
    ) as max_id
    from "Equipment"
    where "EquipmentID" ~ '^E[0-9]+$'
),
numbered as (
    select ctid, row_number() over (order by ctid) as rn
    from "Equipment"
    where "EquipmentID" is null or btrim("EquipmentID") = ''
)
update "Equipment" as eq
set "EquipmentID" = 'E' || to_char(existing.max_id + numbered.rn, 'FM00000')
from numbered, existing
where eq.ctid = numbered.ctid;

select setval(
    'equipment_id_seq',
    greatest(
        coalesce(
            max(nullif(regexp_replace("EquipmentID", '\D', '', 'g'), '')::int),
            0
        ),
        1
    ),
    coalesce(
        max(nullif(regexp_replace("EquipmentID", '\D', '', 'g'), '')::int),
        0
    ) > 0
)
from "Equipment";

alter table "Equipment"
    alter column "EquipmentID"
    set default ('E' || to_char(nextval('equipment_id_seq'), 'FM00000'));

alter table "Equipment"
    alter column "EquipmentID" set not null;

create unique index if not exists equipment_equipmentid_key
    on "Equipment" ("EquipmentID");

-- The app talks to PostgREST as `anon` / `authenticated`. Those roles need
-- USAGE on the id sequences for the column defaults (nextval) to work.
-- Without this, inserting a row fails with:
--   permission denied for sequence inventory_id_seq / equipment_id_seq
grant usage, select, update on sequence inventory_id_seq
    to anon, authenticated, service_role;
grant usage, select, update on sequence equipment_id_seq
    to anon, authenticated, service_role;

-- Let PostgREST pick up the new columns immediately.
notify pgrst, 'reload schema';

commit;
