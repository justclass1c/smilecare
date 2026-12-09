-- Fix: creating an Inventory / Equipment row failed with
--
--   permission denied for sequence inventory_id_seq
--   Code: 42501
--
-- The `InventoryID` / `EquipmentID` column defaults call nextval(), but the
-- PostgREST roles (`anon`, `authenticated`) had no privilege on the sequences.
-- Granting USAGE lets those roles call nextval().
--
-- Safe to run more than once.

begin;

grant usage, select, update on sequence public.inventory_id_seq
    to anon, authenticated, service_role;

grant usage, select, update on sequence public.equipment_id_seq
    to anon, authenticated, service_role;

-- Let PostgREST pick up the change immediately.
notify pgrst, 'reload schema';

commit;
