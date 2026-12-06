-- Fix: deleting an asset from the Equipment screen failed with
--
--   permission denied for table Equipment
--   Code: 42501
--
-- The app now lets the user delete an asset. PostgREST deletes run as the
-- `anon` / `authenticated` roles, which had SELECT / INSERT / UPDATE but no
-- DELETE privilege on the table. Granting DELETE lets the app remove a row.
--
-- Safe to run more than once.

begin;

grant delete on table public."Equipment" to anon, authenticated, service_role;

-- The table has row level security enabled. Without a DELETE policy the
-- request returns 200 with an empty body and removes nothing, so the app
-- would report success while the row stays in the register.
drop policy if exists "equipment_delete" on public."Equipment";
create policy "equipment_delete" on public."Equipment"
    for delete
    to anon, authenticated
    using (true);

-- Let PostgREST pick up the change immediately.
notify pgrst, 'reload schema';

commit;
