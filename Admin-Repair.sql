-- Smart Store 2.3.1: repair three missing private helper dependencies.
-- For an existing installation where store_admin_query/store_admin_mutate exist.
-- Review and run this entire file as the database owner in Supabase SQL Editor.
-- This file does not apply itself. It changes no product, order, account or role data.
-- Existing helper bodies and customer/admin RPCs are preserved. Safe to run again.
begin;

-- BEGIN PRIVATE HELPER COMPATIBILITY (also included in 010-admin-operations.sql).
do $compatibility$
begin
 if pg_catalog.to_regnamespace('store_private') is null
    or pg_catalog.to_regprocedure('auth.uid()') is null then
  raise exception 'Smart Store base schema is missing. Install 001-schema.sql before the admin migration.';
 end if;

 if pg_catalog.to_regprocedure('store_private.valid_iso_date(text)') is null then
  execute $create$
   create function store_private.valid_iso_date(value text)
   returns boolean language plpgsql immutable security invoker set search_path=''
   as $function$
   begin
    if value is null or value !~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' then return false;end if;
    perform value::date;
    return true;
   exception when data_exception then return false;
   end
   $function$
  $create$;
 end if;

 if pg_catalog.to_regprocedure('store_private.normal_phone(text)') is null then
  execute $create$
   create function store_private.normal_phone(value text)
   returns text language sql immutable security invoker set search_path=''
   as $function$
    select regexp_replace(translate(coalesce(value,''),'০১২৩৪৫৬৭৮৯','0123456789'),'[[:space:]()-]','','g');
   $function$
  $create$;
 end if;

 if pg_catalog.to_regprocedure('store_private.ensure_account(uuid)') is null then
  -- Check the small, established account schema before creating this helper.
  if exists (
   select 1
   from (values
    ('store_private.accounts','id','uuid'),
    ('store_private.accounts','data','jsonb'),
    ('auth.users','id','uuid'),
    ('auth.users','raw_user_meta_data','jsonb')
   ) as required(relation_name,column_name,type_name)
   where not exists (
    select 1 from pg_catalog.pg_attribute a
    where a.attrelid=pg_catalog.to_regclass(required.relation_name)
      and a.attname=required.column_name
      and a.atttypid=pg_catalog.to_regtype(required.type_name)
      and a.attnum>0 and not a.attisdropped
   )
  ) then
   raise exception 'Smart Store account schema does not match this repair. Expected accounts(id uuid,data jsonb) and auth.users(id uuid,raw_user_meta_data jsonb).';
  end if;
  execute $create$
   create function store_private.ensure_account(uid uuid)
   returns void language plpgsql security invoker set search_path=''
   as $function$
   begin
    -- Called only by authenticated RPCs for their current user's account.
    if uid is null or uid is distinct from auth.uid() then
     raise exception 'Please sign in again.' using errcode='42501';
    end if;
    if exists(select 1 from store_private.accounts where id=uid) then return;end if;
    insert into store_private.accounts(id,data)
    select u.id,jsonb_build_object(
     'name',left(coalesce(u.raw_user_meta_data->>'name','Customer'),100),
     'phone',left(coalesce(u.raw_user_meta_data->>'phone',''),30),
     'addresses','[]'::jsonb,'cart','[]'::jsonb,'wishlist','[]'::jsonb,'pantry','[]'::jsonb)
    from auth.users u where u.id=uid on conflict(id) do nothing;
    if not exists(select 1 from store_private.accounts where id=uid) then
     raise exception 'Please sign in again.' using errcode='42501';
    end if;
   end
   $function$
  $create$;
 end if;
end
$compatibility$;

-- New functions otherwise receive EXECUTE for PUBLIC by default.
-- Existing SECURITY DEFINER RPCs call these as their owner; clients get no grant.
revoke all on function store_private.valid_iso_date(text),
 store_private.normal_phone(text),store_private.ensure_account(uuid)
 from public,anon,authenticated;
-- END PRIVATE HELPER COMPATIBILITY.

notify pgrst,'reload schema';
commit;
