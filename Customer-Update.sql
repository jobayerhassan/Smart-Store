-- Smart Store 2.3.2: CUSTOMER HOME / ECO WALLET UPDATE
-- For your EXISTING Smart Store Supabase project only.
-- Requires the established 001 schema and the installed Admin.sql / 010 module.
-- This combines missing admin helper repair + real Eco ledger + new-order catalog guard.
-- Does not seed products, invent balances, clear verification flags or replace checkout RPCs.
-- Review, then run this entire file once in Supabase SQL Editor. It is safe to reapply.
-- All sections commit together; an error rolls back this update.

begin;

-- SECTION: Admin-Repair.sql
-- Smart Store 2.3.1: repair three missing private helper dependencies.
-- For an existing installation where store_admin_query/store_admin_mutate exist.
-- Review and run this entire file as the database owner in Supabase SQL Editor.
-- This file does not apply itself. It changes no product, order, account or role data.
-- Existing helper bodies and customer/admin RPCs are preserved. Safe to run again.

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

-- SECTION: Eco-Wallet.sql
-- Smart Store: server-verified reusable-container deposits and return credits.
-- Apply manually after the existing Smart Store base schema. No sample rows are inserted.
-- Existing customer/admin functions and checkout/payment totals are not replaced.

do $$ begin
 if to_regnamespace('store_private') is null
    or to_regprocedure('public.is_store_admin()') is null
    or to_regclass('store_private.orders') is null then
  raise exception 'Install the existing Smart Store base schema before Eco-Wallet.sql.';
 end if;
end $$;

create table if not exists store_private.eco_containers (
 id bigint generated always as identity primary key,
 customer_id uuid not null references auth.users(id),
 order_id bigint not null references store_private.orders(id),
 label text not null check(char_length(label) between 1 and 120),
 deposit numeric(12,2) not null check(deposit>0 and deposit<=100000),
 deposit_reference text not null check(char_length(deposit_reference) between 1 and 120),
 status text not null default 'ISSUED' check(status in('ISSUED','RETURN_REQUESTED','CREDITED')),
 issued_by uuid not null references auth.users(id),
 issued_at timestamptz not null default now(),
 requested_at timestamptz,
 verified_by uuid references auth.users(id),
 verified_at timestamptz,
 return_note text not null default '' check(char_length(return_note)<=500),
 check((status='CREDITED')=(verified_at is not null)),
 check((status='CREDITED')=(verified_by is not null))
);
create index if not exists eco_containers_customer_idx on store_private.eco_containers(customer_id,id desc);
create index if not exists eco_containers_status_idx on store_private.eco_containers(status,id desc);

create table if not exists store_private.eco_ledger (
 id bigint generated always as identity primary key,
 customer_id uuid not null references auth.users(id),
 container_id bigint references store_private.eco_containers(id),
 kind text not null check(kind in('RETURN_CREDIT','PAYOUT')),
 amount numeric(12,2) not null check(amount>0 and amount<=100000),
 method text not null default '' check(method in('','CASH','BKASH','NAGAD','BANK','OTHER')),
 reference text not null default '' check(char_length(reference)<=120),
 note text not null default '' check(char_length(note)<=500),
 actor_id uuid not null references auth.users(id),
 created_at timestamptz not null default now(),
 check((kind='RETURN_CREDIT' and container_id is not null and method='')
    or (kind='PAYOUT' and container_id is null and method<>'' and char_length(reference)>0))
);
create unique index if not exists eco_one_credit_per_container on store_private.eco_ledger(container_id) where kind='RETURN_CREDIT';
create unique index if not exists eco_unique_payout_receipt on store_private.eco_ledger(customer_id,method,lower(reference)) where kind='PAYOUT';
create index if not exists eco_ledger_customer_idx on store_private.eco_ledger(customer_id,id desc);

create table if not exists store_private.eco_requests (
 actor_id uuid not null references auth.users(id),
 request_id uuid not null,
 action text not null,
 payload jsonb not null,
 result jsonb not null,
 created_at timestamptz not null default now(),
 primary key(actor_id,request_id)
);
alter table store_private.eco_containers enable row level security;
alter table store_private.eco_ledger enable row level security;
alter table store_private.eco_requests enable row level security;
revoke all on store_private.eco_containers,store_private.eco_ledger,store_private.eco_requests from public,anon,authenticated;
revoke all on sequence store_private.eco_containers_id_seq,store_private.eco_ledger_id_seq from public,anon,authenticated;

create or replace function public.store_eco_query(filters jsonb default '{}'::jsonb)
returns jsonb language plpgsql security definer set search_path='' as $$
declare
 uid uuid:=auth.uid(); target uuid; admin_mode boolean; view_name text; search_text text; lim integer; off integer;
 containers jsonb:='[]'; entries jsonb:='[]'; total_count bigint:=0;
 balance numeric:=0; earned numeric:=0; paid numeric:=0; pending numeric:=0; issued bigint:=0;
begin
 if uid is null or not exists(select 1 from auth.users where id=uid) then
  raise exception 'Please sign in again.' using errcode='42501';
 end if;
 if filters is null or jsonb_typeof(filters)<>'object' or octet_length(filters::text)>4000 then raise exception 'Invalid wallet filters.';end if;
 admin_mode:=coalesce(filters->>'scope','own')='admin';
 if coalesce(filters->>'scope','own') not in('own','admin') then raise exception 'Invalid wallet scope.';end if;
 if admin_mode and not coalesce(public.is_store_admin(),false) then raise exception 'Administrator access is required.' using errcode='42501';end if;
 target:=case when admin_mode then nullif(filters->>'customer_id','')::uuid else uid end;
 view_name:=coalesce(filters->>'view','containers');
 if view_name not in('containers','ledger') then raise exception 'Invalid wallet view.';end if;
 if view_name='ledger' and target is null then raise exception 'Choose a customer wallet.';end if;
 if coalesce(filters->>'limit','25') !~ '^[0-9]{1,2}$' or coalesce(filters->>'offset','0') !~ '^[0-9]{1,7}$' then raise exception 'Invalid wallet page.';end if;
 lim:=coalesce(filters->>'limit','25')::integer;off:=coalesce(filters->>'offset','0')::integer;
 if lim not between 1 and 50 or off>1000000 then raise exception 'Invalid wallet page.';end if;
 search_text:=trim(coalesce(filters->>'q',''));
 if char_length(search_text)>120 then raise exception 'Search is too long.';end if;
 if target is not null then
  select coalesce(sum(amount) filter(where kind='RETURN_CREDIT'),0),coalesce(sum(amount) filter(where kind='PAYOUT'),0)
   into earned,paid from store_private.eco_ledger where customer_id=target;
  balance:=earned-paid;
  select coalesce(sum(deposit) filter(where status<>'CREDITED'),0),count(*) filter(where status<>'CREDITED')
   into pending,issued from store_private.eco_containers where customer_id=target;
 end if;
 if view_name='ledger' then
  select count(*) into total_count from store_private.eco_ledger where customer_id=target;
  select coalesce(jsonb_agg(to_jsonb(page) order by id desc),'[]') into entries from (
   select id,container_id,kind,amount,method,reference,note,created_at from store_private.eco_ledger
   where customer_id=target order by id desc limit lim offset off
  ) page;
 else
  with matching as (
   select e.*,coalesce(a.data->>'name','Customer') customer_name
   from store_private.eco_containers e left join store_private.accounts a on a.id=e.customer_id
   where (target is null or e.customer_id=target)
    and (not admin_mode or search_text='' or concat_ws(' ',e.id::text,e.order_id::text,e.label,a.data->>'name',a.data->>'phone') ilike '%'||search_text||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by id desc) from (
   select id,order_id,customer_id,customer_name,label,deposit,deposit_reference,status,issued_at,requested_at,verified_at,return_note
   from matching order by id desc limit lim offset off) page),'[]') into total_count,containers;
 end if;
 return jsonb_build_object('schema_version',1,'currency','BDT','balance',balance,'credited_total',earned,'paid_total',paid,
  'pending_deposit',pending,'outstanding_containers',issued,'containers',containers,'entries',entries,
  'total',total_count,'offset',off,'limit',lim,'view',view_name,'scope',case when admin_mode then 'admin' else 'own' end);
end $$;

create or replace function public.store_eco_mutate(action text,payload jsonb)
returns jsonb language plpgsql security definer set search_path='' as $$
declare
 uid uuid:=auth.uid(); req uuid; prior store_private.eco_requests%rowtype; e store_private.eco_containers%rowtype;
 ord store_private.orders%rowtype; key_id bigint; target uuid; label_text text; ref_text text; note_text text;
 amount_value numeric; balance_value numeric; method_text text; result jsonb; is_admin boolean;
begin
 if uid is null or not exists(select 1 from auth.users where id=uid) then raise exception 'Please sign in again.' using errcode='42501';end if;
 if payload is null or jsonb_typeof(payload)<>'object' or octet_length(payload::text)>5000 then raise exception 'Invalid wallet request.';end if;
 if action is null or action not in('container.issue','container.request_return','container.verify','wallet.payout') then raise exception 'Unknown wallet action.';end if;
 req:=(payload->>'request_id')::uuid;
 if req is null then raise exception 'Request reference is required.';end if;
 perform pg_advisory_xact_lock(hashtextextended(uid::text||':'||req::text,0));
 select * into prior from store_private.eco_requests where actor_id=uid and request_id=req;
 if found then
  if prior.action<>action or prior.payload<>payload then raise exception 'This request reference was already used for a different change.';end if;
  return prior.result;
 end if;
 is_admin:=coalesce(public.is_store_admin(),false);
 if action<>'container.request_return' and not is_admin then raise exception 'Administrator access is required.' using errcode='42501';end if;
 note_text:=trim(coalesce(payload->>'note',''));
 if char_length(note_text)>500 then raise exception 'Note can contain at most 500 characters.';end if;

 if action='container.issue' then
  if coalesce(payload->>'order_id','') !~ '^[1-9][0-9]{0,17}$' then raise exception 'A valid delivered order number is required.';end if;
  select * into ord from store_private.orders where id=(payload->>'order_id')::bigint for share;
  if not found or ord.status<>'DELIVERED' then raise exception 'Containers can be issued only against a delivered customer order.';end if;
  label_text:=trim(coalesce(payload->>'label',''));ref_text:=trim(coalesce(payload->>'reference',''));
  if char_length(label_text) not between 1 and 120 or char_length(ref_text) not between 1 and 120 then raise exception 'Container label and deposit receipt reference are required (up to 120 characters).';end if;
  if payload->'deposit_received' is distinct from 'true'::jsonb then raise exception 'Confirm the container deposit was actually received.';end if;
  if coalesce(payload->>'amount','') !~ '^[0-9]{1,6}([.][0-9]{1,2})?$' then raise exception 'Enter the actual deposit amount with up to two decimals.';end if;
  amount_value:=(payload->>'amount')::numeric;
  if amount_value<=0 or amount_value>100000 then raise exception 'Deposit must be greater than zero and no more than 100,000 BDT.';end if;
  insert into store_private.eco_containers(customer_id,order_id,label,deposit,deposit_reference,issued_by)
   values(ord.user_id,ord.id,label_text,amount_value,ref_text,uid) returning id into key_id;
  result:=jsonb_build_object('ok',true,'container_id',key_id,'status','ISSUED');
 elsif action in('container.request_return','container.verify') then
  if coalesce(payload->>'container_id','') !~ '^[1-9][0-9]{0,17}$' then raise exception 'Invalid container number.';end if;
  select * into e from store_private.eco_containers where id=(payload->>'container_id')::bigint for update;
  if not found then raise exception 'Container was not found.';end if;
  if action='container.request_return' then
   if e.customer_id<>uid then raise exception 'This container does not belong to your account.' using errcode='42501';end if;
   if e.status='CREDITED' then raise exception 'This container return was already credited.';end if;
   if e.status='ISSUED' then
    update store_private.eco_containers set status='RETURN_REQUESTED',requested_at=now(),return_note=note_text where id=e.id;
   end if;
   result:=jsonb_build_object('ok',true,'container_id',e.id,'status','RETURN_REQUESTED');
  else
   if payload->'physically_received' is distinct from 'true'::jsonb then raise exception 'Confirm the store physically received and accepted this container.';end if;
   if e.status='CREDITED' then raise exception 'This container has already been credited; it cannot earn twice.';end if;
   perform pg_advisory_xact_lock(hashtextextended('eco:'||e.customer_id::text,0));
   insert into store_private.eco_ledger(customer_id,container_id,kind,amount,note,actor_id)
    values(e.customer_id,e.id,'RETURN_CREDIT',e.deposit,note_text,uid);
   update store_private.eco_containers set status='CREDITED',verified_by=uid,verified_at=now(),return_note=note_text where id=e.id;
   result:=jsonb_build_object('ok',true,'container_id',e.id,'credited',e.deposit,'status','CREDITED');
  end if;
 else
  target:=(payload->>'customer_id')::uuid;
  if target is null or not exists(select 1 from auth.users where id=target) then raise exception 'Choose a valid customer wallet.';end if;
  if payload->'already_paid' is distinct from 'true'::jsonb then raise exception 'Confirm the refund was actually paid to this customer.';end if;
  if coalesce(payload->>'amount','') !~ '^[0-9]{1,6}([.][0-9]{1,2})?$' then raise exception 'Enter the actual paid amount with up to two decimals.';end if;
  amount_value:=(payload->>'amount')::numeric;
  if amount_value<=0 or amount_value>100000 then raise exception 'Payout must be greater than zero and no more than 100,000 BDT.';end if;
  method_text:=upper(trim(coalesce(payload->>'method','')));ref_text:=trim(coalesce(payload->>'reference',''));
  if method_text not in('CASH','BKASH','NAGAD','BANK','OTHER') or char_length(ref_text) not between 1 and 120 then raise exception 'Payment method and receipt or transaction reference are required.';end if;
  perform pg_advisory_xact_lock(hashtextextended('eco:'||target::text,0));
  select coalesce(sum(case when kind='RETURN_CREDIT' then amount else -amount end),0)
   into balance_value from store_private.eco_ledger where customer_id=target;
  if amount_value>balance_value then raise exception 'Payout exceeds the customer return-credit balance.';end if;
  if exists(select 1 from store_private.eco_ledger where customer_id=target and kind='PAYOUT' and method=method_text and lower(reference)=lower(ref_text)) then raise exception 'This payment reference is already recorded for this customer.';end if;
  insert into store_private.eco_ledger(customer_id,kind,amount,method,reference,note,actor_id)
   values(target,'PAYOUT',amount_value,method_text,ref_text,note_text,uid) returning id into key_id;
  result:=jsonb_build_object('ok',true,'entry_id',key_id,'balance',balance_value-amount_value);
 end if;
 insert into store_private.eco_requests(actor_id,request_id,action,payload,result) values(uid,req,action,payload,result);
 return result;
end $$;

revoke all on function public.store_eco_query(jsonb),public.store_eco_mutate(text,jsonb) from public,anon;
grant execute on function public.store_eco_query(jsonb),public.store_eco_mutate(text,jsonb) to authenticated;
notify pgrst,'reload schema';

-- SECTION: Catalog-Readiness.sql
-- Smart Store: block NEW checkout orders that still use unverified catalog values.
-- Review and run manually in the existing store project; no catalog values are changed.
-- Existing orders, cancellations, fulfilment and customer/admin RPCs are preserved.

do $$
begin
 if to_regclass('store_private.orders') is null
    or to_regclass('store_private.catalog') is null then
  raise exception 'Install the existing Smart Store base schema before Catalog-Readiness.sql.';
 end if;
end $$;

create or replace function store_private.require_ready_order_catalog()
returns trigger language plpgsql security invoker set search_path='' as $$
declare
 line jsonb;
 product_id_value bigint;
 product store_private.catalog%rowtype;
 product_name text;
begin
 if new.items is null or jsonb_typeof(new.items)<>'array' then
  raise exception 'Checkout items are invalid. Refresh your cart and try again.';
 end if;
 if jsonb_array_length(new.items) not between 1 and 100 then
  raise exception 'Choose between 1 and 100 products before placing an order.';
 end if;
 for line in select value from jsonb_array_elements(new.items) loop
  if jsonb_typeof(line)<>'object'
     or coalesce(line->>'product_id','') !~ '^[1-9][0-9]{0,17}$' then
   raise exception 'A checkout product is invalid. Refresh your cart and try again.';
  end if;
  product_id_value:=(line->>'product_id')::bigint;

  -- Existing checkout RPCs already lock catalog rows, in product-ID order, before
  -- reserving stock and inserting an order. Do not acquire a second lock order here.
  select * into product from store_private.catalog where id=product_id_value;
  if not found or not product.active then
   raise exception 'A selected product is no longer available. Refresh your cart.';
  end if;
  product_name:=left(coalesce(nullif(trim(product.data->>'name'),''),'This product'),80);

  if product.price is null or product.price<=0
     or product.price::text in('NaN','Infinity','-Infinity') then
   raise exception '% needs a valid store price before ordering. Please contact the store.', product_name;
  end if;
  -- Accept normal boolean false, its legacy string form, or an absent flag.
  -- Unknown flag values do not silently become merchant verification.
  if coalesce(lower(trim(product.data->>'sample_price')),'false')<>'false' then
   raise exception '% needs price verification before ordering. Please contact the store or remove it from your cart.', product_name;
  end if;
  if coalesce(lower(trim(product.data->>'sample_stock')),'false')<>'false' then
   raise exception '% needs stock verification before ordering. Please contact the store or remove it from your cart.', product_name;
  end if;
  -- Do not check stock > 0 here: a legitimate order can reserve the last unit.
 end loop;
 return new;
end $$;

revoke all on function store_private.require_ready_order_catalog() from public,anon,authenticated;
drop trigger if exists require_ready_order_catalog on store_private.orders;
create trigger require_ready_order_catalog
 before insert on store_private.orders
 for each row execute function store_private.require_ready_order_catalog();

notify pgrst,'reload schema';
commit;
