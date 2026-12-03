-- The Equipment table no longer has a Location column, so the maintenance
-- date needs its own column. Existing rows start a month from today.

begin;

alter table "Equipment"
    add column if not exists "MaintenanceDate" date;

update "Equipment"
set "MaintenanceDate" = (current_date + interval '1 month')::date
where "MaintenanceDate" is null;

alter table "Equipment"
    alter column "MaintenanceDate"
    set default ((current_date + interval '1 month')::date);

alter table "Equipment"
    alter column "MaintenanceDate" set not null;

notify pgrst, 'reload schema';

commit;
