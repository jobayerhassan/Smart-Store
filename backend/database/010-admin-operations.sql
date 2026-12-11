-- Smart Store admin operations v1. Manual, additive migration after 001-schema.sql.
-- Does not apply itself, replace customer RPCs, or invent historical costs/delivery dates.
-- Run as the database owner in Supabase SQL Editor. The whole script is transactional.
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

create table if not exists store_private.admin_product_meta (
 product_id bigint primary key references store_private.catalog(id),
 cost_price numeric(12,2) check(cost_price>=0 and cost_price<=10000000),
 reorder_level integer not null default 5 check(reorder_level between 0 and 1000000),
 expiry_date date,
 version bigint not null default 1 check(version>0),
 updated_at timestamptz not null default now()
);

create table if not exists store_private.admin_suppliers (
 id bigint generated always as identity primary key,
 name text not null check(length(name) between 1 and 150),
 phone text not null default '', email text not null default '', address text not null default '',
 active boolean not null default true, version bigint not null default 1,
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create table if not exists store_private.admin_purchases (
 id bigint generated always as identity primary key,
 supplier_id bigint not null references store_private.admin_suppliers(id),
 invoice_no text not null check(length(invoice_no) between 1 and 100),
 purchase_date date not null, items jsonb not null,
 total numeric(16,2) not null check(total>0), notes text not null default '',
 actor_id uuid, created_at timestamptz not null default now()
);
create unique index if not exists admin_purchase_invoice_unique
 on store_private.admin_purchases(supplier_id,lower(invoice_no));
create table if not exists store_private.admin_purchase_payments (
 id bigint generated always as identity primary key,
 purchase_id bigint not null references store_private.admin_purchases(id),
 amount numeric(16,2) not null check(amount>0), method text not null,
 reference text not null default '', note text not null default '', actor_id uuid,
 created_at timestamptz not null default now()
);
create index if not exists admin_purchase_payment_parent on store_private.admin_purchase_payments(purchase_id);
create table if not exists store_private.admin_expenses (
 id bigint generated always as identity primary key,
 category text not null check(length(category) between 1 and 80),
 amount numeric(14,2) not null check(amount>0), expense_date date not null,
 note text not null default '', voided boolean not null default false,
 void_reason text not null default '', actor_id uuid, voided_by uuid, voided_at timestamptz,
 created_at timestamptz not null default now()
);
create table if not exists store_private.admin_order_payments (
 id bigint generated always as identity primary key,
 order_id bigint not null references store_private.orders(id),
 amount numeric(14,2) not null check(amount>0), method text not null,
 reference text not null default '', note text not null default '', actor_id uuid,
 created_at timestamptz not null default now()
);
create index if not exists admin_order_payment_parent on store_private.admin_order_payments(order_id);
create table if not exists store_private.admin_refunds (
 id bigint generated always as identity primary key,
 order_id bigint not null references store_private.orders(id),
 amount numeric(14,2) not null check(amount>0), items jsonb not null default '[]',
 restock boolean not null default false, sale_return boolean not null,
 reason text not null, method text not null, reference text not null default '', actor_id uuid,
 created_at timestamptz not null default now()
);
create index if not exists admin_refund_parent on store_private.admin_refunds(order_id);
-- Private historical costs: never append costs to the customer-visible orders.items JSON.
create table if not exists store_private.admin_order_costs (
 order_id bigint not null references store_private.orders(id),
 product_id bigint not null references store_private.catalog(id),
 quantity integer not null check(quantity>0), unit_cost numeric(12,2),
 primary key(order_id,product_id)
);
create table if not exists store_private.admin_order_times (
 order_id bigint primary key references store_private.orders(id),
 delivered_at timestamptz, last_status_at timestamptz
);
create table if not exists store_private.admin_stock_movements (
 id bigint generated always as identity primary key,
 product_id bigint not null references store_private.catalog(id),
 delta integer not null check(delta<>0), balance integer not null check(balance>=0),
 reason text not null, actor_id uuid, created_at timestamptz not null default now()
);
create index if not exists admin_stock_product_time on store_private.admin_stock_movements(product_id,created_at desc);
create table if not exists store_private.admin_audit (
 id bigint generated always as identity primary key,
 action text not null, entity_id text not null default '', summary text not null default '',
 actor_id uuid, created_at timestamptz not null default now()
);
create table if not exists store_private.admin_receipts (
 actor_id uuid not null, request_id uuid not null,
 action text not null, payload_hash bytea not null, result jsonb not null,
 created_at timestamptz not null default now(), primary key(actor_id,request_id)
);

alter table store_private.admin_product_meta enable row level security;
alter table store_private.admin_suppliers enable row level security;
alter table store_private.admin_purchases enable row level security;
alter table store_private.admin_purchase_payments enable row level security;
alter table store_private.admin_expenses enable row level security;
alter table store_private.admin_order_payments enable row level security;
alter table store_private.admin_refunds enable row level security;
alter table store_private.admin_order_costs enable row level security;
alter table store_private.admin_order_times enable row level security;
alter table store_private.admin_stock_movements enable row level security;
alter table store_private.admin_audit enable row level security;
alter table store_private.admin_receipts enable row level security;
revoke all on schema store_private from public,anon,authenticated;
revoke all on all tables in schema store_private from public,anon,authenticated;
revoke all on all sequences in schema store_private from public,anon,authenticated;

create or replace function store_private.admin_require() returns uuid
 language plpgsql security definer set search_path='' as $$
declare uid uuid:=auth.uid();
begin
 if uid is null or not exists(select 1 from auth.users where id=uid) then
  raise exception 'Please sign in again.' using errcode='42501';
 end if;
 if not public.is_store_admin() then raise exception 'Admin access required.' using errcode='42501';end if;
 return uid;
end $$;

create or replace function store_private.admin_int(value text,label text,minimum bigint,maximum bigint)
 returns bigint language plpgsql immutable set search_path='' as $$
declare n bigint;
begin
 if value is null or value !~ '^-?[0-9]{1,18}$' then raise exception '% must be a whole number.',label;end if;
 n:=value::bigint;
 if n<minimum or n>maximum then raise exception '% is outside the allowed range.',label;end if;
 return n;
end $$;
create or replace function store_private.admin_money(value text,label text,minimum numeric,maximum numeric)
 returns numeric language plpgsql immutable set search_path='' as $$
declare n numeric;
begin
 if value is null or length(value)>40 or value !~ '^[0-9]+([.][0-9]+)?([eE][+-]?[0-9]{1,3})?$' then
  raise exception '% must be a valid amount.',label;
 end if;
 n:=value::numeric;
 if n<minimum or n>maximum or n<>round(n,2) then raise exception '% must use at most two decimal places and an allowed amount.',label;end if;
 return n;
end $$;
create or replace function store_private.admin_text(value text,label text,minimum integer,maximum integer)
 returns text language plpgsql immutable set search_path='' as $$
declare s text:=trim(coalesce(value,''));
begin
 if length(s)<minimum or length(s)>maximum then raise exception '% must contain % to % characters.',label,minimum,maximum;end if;
 return s;
end $$;
create or replace function store_private.admin_date(value text,label text)
 returns date language plpgsql stable set search_path='' as $$
begin
 if not store_private.valid_iso_date(value) then raise exception '% must be YYYY-MM-DD.',label;end if;
 if value::date<date '2000-01-01' or value::date>(now() at time zone 'Asia/Dhaka')::date then
  raise exception '% must be between 2000-01-01 and today.',label;
 end if;
 return value::date;
end $$;
create or replace function store_private.admin_method(value text) returns text
 language plpgsql immutable set search_path='' as $$
declare v text:=upper(coalesce(nullif(value,''),'CASH'));
begin
 if v not in('CASH','BKASH','NAGAD','BANK','CARD','OTHER') then raise exception 'Choose a valid payment method.';end if;
 return v;
end $$;
create or replace function store_private.admin_bool(value jsonb,default_value boolean)
 returns boolean language plpgsql immutable set search_path='' as $$
begin
 if value is null or value='null'::jsonb then return default_value;end if;
 if jsonb_typeof(value)<>'boolean' then raise exception 'A true/false value is required.';end if;
 return value::text::boolean;
end $$;

-- Capture all stock changes, including orders placed/cancelled through the unchanged customer RPC.
create or replace function store_private.admin_catalog_changed() returns trigger
 language plpgsql security definer set search_path='' as $$
declare change_amount integer; description text;
begin
 if TG_OP='INSERT' then
  insert into store_private.admin_product_meta(product_id) values(new.id) on conflict(product_id) do nothing;
  change_amount:=new.stock;
 else
  insert into store_private.admin_product_meta(product_id) values(new.id)
   on conflict(product_id) do update set version=store_private.admin_product_meta.version+1,updated_at=now();
  change_amount:=new.stock-old.stock;
 end if;
 if change_amount<>0 then
  description:=nullif(current_setting('smartstore.admin_reason',true),'');
  if description is null then
   if TG_OP='INSERT' then description:='Opening stock';
   elsif new.sales>old.sales and change_amount<0 then description:='Order reservation';
   elsif new.sales<old.sales and change_amount>0 then description:='Order cancellation';
   else description:='Catalog stock change';end if;
  end if;
  insert into store_private.admin_stock_movements(product_id,delta,balance,reason,actor_id)
   values(new.id,change_amount,new.stock,left(description,300),auth.uid());
 end if;
 return new;
end $$;
drop trigger if exists admin_catalog_changed on store_private.catalog;
create trigger admin_catalog_changed after insert or update on store_private.catalog
 for each row execute function store_private.admin_catalog_changed();
-- Seed metadata after installing the trigger/lock, covering concurrent older clients too.
insert into store_private.admin_product_meta(product_id)
 select id from store_private.catalog on conflict(product_id) do nothing;

create or replace function store_private.admin_order_changed() returns trigger
 language plpgsql security definer set search_path='' as $$
declare line jsonb; c store_private.catalog%rowtype; m store_private.admin_product_meta%rowtype;
 restored_qty integer; frozen_cost numeric; blended_cost numeric;
begin
 if TG_OP='INSERT' then
  for line in select value from jsonb_array_elements(new.items) loop
   insert into store_private.admin_order_costs(order_id,product_id,quantity,unit_cost)
    select new.id,(line->>'product_id')::bigint,(line->>'quantity')::integer,meta.cost_price
    from store_private.admin_product_meta meta where meta.product_id=(line->>'product_id')::bigint
    on conflict(order_id,product_id) do nothing;
  end loop;
  update store_private.admin_stock_movements set reason='Order #'||new.id||' reservation'
   where created_at=now() and actor_id is not distinct from auth.uid() and reason='Order reservation'
    and product_id in(select (x->>'product_id')::bigint from jsonb_array_elements(new.items) x);
  insert into store_private.admin_order_times(order_id,delivered_at,last_status_at)
   values(new.id,case when new.status='DELIVERED' then now() end,now()) on conflict(order_id) do nothing;
 elsif new.status is distinct from old.status then
  if new.status='CANCELLED' then
   -- The legacy order transaction restores quantity before updating status. Blend the
   -- reserved units' frozen historical cost back into the remaining available inventory.
   -- Reading the current catalog price/cost as the old reservation cost would overstate
   -- inventory after purchases made while this order was pending.
   for line in select value from jsonb_array_elements(new.items) order by (value->>'product_id')::bigint loop
    restored_qty:=(line->>'quantity')::integer;
    select * into c from store_private.catalog where id=(line->>'product_id')::bigint for update;
    if not found or c.stock<restored_qty then raise exception 'Cancellation stock restoration is incomplete.';end if;
    select * into m from store_private.admin_product_meta where product_id=c.id for update;
    select unit_cost into frozen_cost from store_private.admin_order_costs where order_id=new.id and product_id=c.id;
    if c.stock=restored_qty then blended_cost:=frozen_cost;
    elsif m.cost_price is null or frozen_cost is null then blended_cost:=null;
    else blended_cost:=round(((c.stock-restored_qty)*m.cost_price+restored_qty*frozen_cost)/c.stock,2);end if;
    update store_private.admin_product_meta set cost_price=blended_cost,version=version+1,updated_at=now() where product_id=c.id;
   end loop;
   update store_private.admin_stock_movements set reason='Order #'||new.id||' cancellation'
    where created_at=now() and actor_id is not distinct from auth.uid() and reason='Order cancellation'
     and product_id in(select (x->>'product_id')::bigint from jsonb_array_elements(new.items) x);
  end if;
  insert into store_private.admin_order_times(order_id,delivered_at,last_status_at)
   values(new.id,case when new.status='DELIVERED' then now() end,now())
   on conflict(order_id) do update set delivered_at=coalesce(store_private.admin_order_times.delivered_at,excluded.delivered_at),last_status_at=now();
  insert into store_private.admin_audit(action,entity_id,summary,actor_id)
   values('order.status',new.id::text,old.status||' → '||new.status,auth.uid());
 end if;
 return new;
end $$;
drop trigger if exists admin_order_changed on store_private.orders;
create trigger admin_order_changed after insert or update of status on store_private.orders
 for each row execute function store_private.admin_order_changed();

-- Private row serializer keeps order financial details out of store_snapshot().
create or replace function store_private.admin_order_json(order_key bigint) returns jsonb
 language sql stable security definer set search_path='' as $$
 select jsonb_build_object('id',o.id,'customer_id',o.user_id,'customer',coalesce(a.data->>'name','Customer'),
 'phone',coalesce(o.address->>'phone',a.data->>'phone',''),'status',o.status,'total',o.total,
 'address',o.address,'created_at',o.created_at,'delivered_at',t.delivered_at,
 'paid_total',pay.total,'refunded_total',ref.total,
 'balance_due',case when o.status='CANCELLED' then 0 else greatest(0,o.total-pay.total) end,
 'refund_due',case when o.status='CANCELLED' then greatest(0,pay.total-ref.total) else 0 end,
 'items',(select coalesce(jsonb_agg(x||jsonb_build_object('returned_quantity',coalesce((
   select sum((ri->>'quantity')::integer) from store_private.admin_refunds r,jsonb_array_elements(r.items) ri
   where r.order_id=o.id and ri->>'product_id'=x->>'product_id'),0))),'[]') from jsonb_array_elements(o.items) x),
 'payments',(select coalesce(jsonb_agg(jsonb_build_object('id',p.id,'amount',p.amount,'method',p.method,'reference',p.reference,'note',p.note,'created_at',p.created_at) order by p.id desc),'[]') from store_private.admin_order_payments p where p.order_id=o.id),
 'refunds',(select coalesce(jsonb_agg(jsonb_build_object('id',r.id,'amount',r.amount,'reason',r.reason,'restock',r.restock,'method',r.method,'created_at',r.created_at) order by r.id desc),'[]') from store_private.admin_refunds r where r.order_id=o.id))
 from store_private.orders o left join store_private.accounts a on a.id=o.user_id
 left join store_private.admin_order_times t on t.order_id=o.id
 cross join lateral(select coalesce(sum(amount),0) total from store_private.admin_order_payments where order_id=o.id) pay
 cross join lateral(select coalesce(sum(amount),0) total from store_private.admin_refunds where order_id=o.id) ref
 where o.id=order_key;
$$;

create or replace function public.store_admin_query(section text,filters jsonb default '{}'::jsonb)
 returns jsonb language plpgsql security definer set search_path='' as $$
declare
 uid uuid:=store_private.admin_require(); rows_json jsonb:='[]'; count_rows bigint:=0;
 lim integer; off integer; q text; mode text; cat text; supplier_key bigint; product_key bigint;
 customer_key uuid; status_key text; date_from date; date_to date; start_at timestamptz; end_at timestamptz;
 today date:=(now() at time zone 'Asia/Dhaka')::date; active_only boolean; include_voided boolean;
 metrics jsonb; statuses jsonb; daily jsonb; top_products jsonb; low_stock jsonb;
 sales_amount numeric:=0; purchases_amount numeric:=0; expense_amount numeric:=0; refunds_amount numeric:=0;
 received_amount numeric:=0; refunded_cash numeric:=0; known_cost numeric:=0; reversed_cost numeric:=0;
 unknown_cost bigint:=0; unknown_returns bigint:=0; legacy_dates bigint:=0; supplier_balance numeric:=0;
begin
 if filters is null or jsonb_typeof(filters)<>'object' or octet_length(filters::text)>5000 then raise exception 'Invalid filters.';end if;
 lim:=store_private.admin_int(coalesce(filters->>'limit','30'),'Page size',1,100);
 off:=store_private.admin_int(coalesce(filters->>'offset','0'),'Page offset',0,100000);
 q:=store_private.admin_text(filters->>'q','Search',0,150);
 if nullif(filters->>'from','') is not null then date_from:=store_private.admin_date(filters->>'from','From date');end if;
 if nullif(filters->>'to','') is not null then date_to:=store_private.admin_date(filters->>'to','To date');end if;
 if date_from is not null and date_to is not null and date_from>date_to then raise exception 'From date must not be after To date.';end if;
 start_at:=date_from::timestamp at time zone 'Asia/Dhaka';
 end_at:=(date_to+1)::timestamp at time zone 'Asia/Dhaka';

 if section='products' then
  mode:=coalesce(nullif(filters->>'filter',''),'all');cat:=coalesce(filters->>'category','');
  if mode not in('all','active','hidden','low_stock','out_of_stock','expiring','missing_photo') then raise exception 'Invalid product filter.';end if;
  with matching as (
   select c.data||jsonb_build_object('id',c.id,'price',c.price,'stock',c.stock,'active',c.active,'sales',c.sales,
    'cost_price',m.cost_price,'reorder_level',coalesce(m.reorder_level,5),'expiry_date',m.expiry_date,'version',coalesce(m.version,1)) item,c.id
   from store_private.catalog c left join store_private.admin_product_meta m on m.product_id=c.id
   where (q='' or concat_ws(' ',c.data->>'name',c.data->>'nameBn',c.data->>'sku',c.data->>'barcode',c.data->>'brand',c.id::text) ilike '%'||q||'%')
   and (cat='' or c.data->>'category'=cat or c.data->>'subcategory'=cat)
   and (mode='all' or (mode='active' and c.active) or (mode='hidden' and not c.active)
    or (mode='low_stock' and c.active and c.stock<=coalesce(m.reorder_level,5))
    or (mode='out_of_stock' and c.active and c.stock=0)
    or (mode='expiring' and c.active and c.stock>0 and m.expiry_date<=today+7)
    or (mode='missing_photo' and trim(coalesce(c.data->>'image_url',''))=''))
  ) select (select count(*) from matching),coalesce((select jsonb_agg(item order by id desc) from (select * from matching order by id desc limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='suppliers' then
  if filters ? 'active' then active_only:=store_private.admin_bool(filters->'active',true);end if;
  with matching as (
   select s.* from store_private.admin_suppliers s where (q='' or concat_ws(' ',s.name,s.phone,s.email) ilike '%'||q||'%')
    and (active_only is null or s.active=active_only)
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by name,id) from (select * from matching order by name,id limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='purchases' then
  if nullif(filters->>'supplier_id','') is not null then supplier_key:=store_private.admin_int(filters->>'supplier_id','Supplier ID',1,9223372036854775807);end if;
  with matching as (
   select p.*,s.name supplier,coalesce(pay.total,0) paid_total,greatest(0,p.total-coalesce(pay.total,0)) balance_due,
    (select coalesce(jsonb_agg(to_jsonb(history) order by id desc),'[]') from (
     select pp.id,pp.amount,pp.method,pp.reference,pp.note,pp.created_at from store_private.admin_purchase_payments pp
     where pp.purchase_id=p.id order by pp.id desc limit 100) history) payments
   from store_private.admin_purchases p join store_private.admin_suppliers s on s.id=p.supplier_id
   left join lateral(select sum(amount) total from store_private.admin_purchase_payments where purchase_id=p.id) pay on true
   where (supplier_key is null or p.supplier_id=supplier_key) and (date_from is null or p.purchase_date>=date_from) and (date_to is null or p.purchase_date<=date_to)
    and (q='' or concat_ws(' ',p.invoice_no,s.name,p.id::text) ilike '%'||q||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by id desc) from (select * from matching order by id desc limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='expenses' then
  include_voided:=store_private.admin_bool(filters->'include_voided',false);
  with matching as (
   select e.* from store_private.admin_expenses e where (include_voided or not e.voided)
    and (date_from is null or e.expense_date>=date_from) and (date_to is null or e.expense_date<=date_to)
    and (q='' or concat_ws(' ',e.category,e.note,e.id::text) ilike '%'||q||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by id desc) from (select * from matching order by id desc limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='orders' then
  status_key:=coalesce(filters->>'status','');
  if status_key not in('','ALL','NEW','CONFIRMED','PACKING','OUT_FOR_DELIVERY','DELIVERED','CANCELLED') then raise exception 'Invalid order status.';end if;
  if nullif(filters->>'customer_id','') is not null then customer_key:=(filters->>'customer_id')::uuid;end if;
  with matching as (
   select o.id from store_private.orders o left join store_private.accounts a on a.id=o.user_id
   where (status_key in('','ALL') or o.status=status_key) and (customer_key is null or o.user_id=customer_key)
    and (start_at is null or o.created_at>=start_at) and (end_at is null or o.created_at<end_at)
    and (q='' or concat_ws(' ',o.id::text,a.data->>'name',o.address->>'name',o.address->>'phone') ilike '%'||q||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(store_private.admin_order_json(id) order by id desc) from (select id from matching order by id desc limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='customers' then
  with matching as (
   select a.id,coalesce(a.data->>'name','Customer') name,u.email,coalesce(a.data->>'phone','') phone,
    (select count(*) from store_private.orders where user_id=a.id) orders_count,
    (select coalesce(sum(total),0) from store_private.orders where user_id=a.id and status='DELIVERED') delivered_total,
    (select max(created_at) from store_private.orders where user_id=a.id) last_order_at
   from store_private.accounts a join auth.users u on u.id=a.id
   where not exists(select 1 from store_private.owner w where w.user_id=a.id)
    and not exists(select 1 from store_private.staff_allowlist s where s.active and s.user_id=a.id)
    and (q='' or concat_ws(' ',a.data->>'name',a.data->>'phone',u.email) ilike '%'||q||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by name,id) from (select * from matching order by name,id limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='stock_movements' then
  if nullif(filters->>'product_id','') is not null then product_key:=store_private.admin_int(filters->>'product_id','Product ID',1,9223372036854775807);end if;
  with matching as (
   select m.id,m.product_id,c.data->>'name' product,m.delta,m.balance,m.reason,coalesce(a.data->>'name','System') actor,m.created_at
   from store_private.admin_stock_movements m join store_private.catalog c on c.id=m.product_id left join store_private.accounts a on a.id=m.actor_id
   where (product_key is null or m.product_id=product_key) and (start_at is null or m.created_at>=start_at) and (end_at is null or m.created_at<end_at)
    and (q='' or concat_ws(' ',c.data->>'name',m.reason) ilike '%'||q||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by id desc) from (select * from matching order by id desc limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section='audit' then
  with matching as (
   select au.id,au.action,au.entity_id,au.summary,coalesce(a.data->>'name','System') actor,au.created_at
   from store_private.admin_audit au left join store_private.accounts a on a.id=au.actor_id
   where (start_at is null or au.created_at>=start_at) and (end_at is null or au.created_at<end_at)
    and (q='' or concat_ws(' ',au.action,au.summary,au.entity_id) ilike '%'||q||'%')
  ) select (select count(*) from matching),coalesce((select jsonb_agg(to_jsonb(page) order by id desc) from (select * from matching order by id desc limit lim offset off) page),'[]') into count_rows,rows_json;
 elsif section in('dashboard','reports') then
  date_from:=coalesce(date_from,today-29);date_to:=coalesce(date_to,today);
  if date_from>date_to or date_to-date_from>365 then raise exception 'Choose a report period of 1–366 days.';end if;
  start_at:=date_from::timestamp at time zone 'Asia/Dhaka';end_at:=(date_to+1)::timestamp at time zone 'Asia/Dhaka';
  select coalesce(sum(o.total),0),count(*) filter(where t.delivered_at is null) into sales_amount,legacy_dates
   from store_private.orders o left join store_private.admin_order_times t on t.order_id=o.id
   where o.status='DELIVERED' and coalesce(t.delivered_at,o.created_at)>=start_at and coalesce(t.delivered_at,o.created_at)<end_at;
  select coalesce(sum(p.total),0) into purchases_amount from store_private.admin_purchases p where p.purchase_date between date_from and date_to;
  select coalesce(sum(e.amount),0) into expense_amount from store_private.admin_expenses e where not e.voided and e.expense_date between date_from and date_to;
  select coalesce(sum(r.amount) filter(where r.sale_return),0),coalesce(sum(r.amount),0) into refunds_amount,refunded_cash
   from store_private.admin_refunds r where r.created_at>=start_at and r.created_at<end_at;
  select coalesce(sum(p.amount),0) into received_amount from store_private.admin_order_payments p where p.created_at>=start_at and p.created_at<end_at;
  select coalesce(sum((line->>'quantity')::integer*c.unit_cost),0),count(*) filter(where c.unit_cost is null) into known_cost,unknown_cost
   from store_private.orders o left join store_private.admin_order_times t on t.order_id=o.id
   cross join lateral jsonb_array_elements(o.items) line
   left join store_private.admin_order_costs c on c.order_id=o.id and c.product_id=(line->>'product_id')::bigint
   where o.status='DELIVERED' and coalesce(t.delivered_at,o.created_at)>=start_at and coalesce(t.delivered_at,o.created_at)<end_at;
  select coalesce(sum((line->>'quantity')::integer*(line->>'unit_cost')::numeric),0),count(*) filter(where line->>'unit_cost' is null)
   into reversed_cost,unknown_returns from store_private.admin_refunds r cross join lateral jsonb_array_elements(r.items) line
   where r.sale_return and r.restock and r.created_at>=start_at and r.created_at<end_at;
  known_cost:=known_cost-reversed_cost;unknown_cost:=unknown_cost+unknown_returns;
  select coalesce(sum(greatest(0,p.total-coalesce(x.paid,0))),0) into supplier_balance
   from store_private.admin_purchases p left join lateral(select sum(amount) paid from store_private.admin_purchase_payments where purchase_id=p.id) x on true;
  metrics:=jsonb_build_object(
   'sales_total',sales_amount,'purchases_total',purchases_amount,'expenses_total',expense_amount,'refunds_total',refunds_amount,
   'cash_received',received_amount,'cash_refunded',refunded_cash,'supplier_due',supplier_balance,
   'known_cogs',known_cost,'unknown_cost_lines',unknown_cost,'legacy_delivery_dates',legacy_dates,
   'gross_profit',case when unknown_cost=0 then sales_amount-refunds_amount-known_cost end,
   'net_result',case when unknown_cost=0 then sales_amount-refunds_amount-known_cost-expense_amount end,
   'orders_total',(select count(*) from store_private.orders where created_at>=start_at and created_at<end_at),
   'delivered_orders',(select count(*) from store_private.orders o left join store_private.admin_order_times t on t.order_id=o.id where o.status='DELIVERED' and coalesce(t.delivered_at,o.created_at)>=start_at and coalesce(t.delivered_at,o.created_at)<end_at),
   'cancelled_orders',(select count(*) from store_private.orders where status='CANCELLED' and created_at>=start_at and created_at<end_at),
   'pending_orders',(select count(*) from store_private.orders where status in('NEW','CONFIRMED','PACKING','OUT_FOR_DELIVERY')),
   'products_total',(select count(*) from store_private.catalog),'active_products',(select count(*) from store_private.catalog where active),
   'low_stock_count',(select count(*) from store_private.catalog c left join store_private.admin_product_meta m on m.product_id=c.id where c.active and c.stock<=coalesce(m.reorder_level,5)),
   'out_of_stock_count',(select count(*) from store_private.catalog where active and stock=0),
   'customers_total',(select count(*) from store_private.accounts a where not exists(select 1 from store_private.owner w where w.user_id=a.id) and not exists(select 1 from store_private.staff_allowlist s where s.active and s.user_id=a.id)),
   'stock_value',(select coalesce(sum(c.stock*m.cost_price),0) from store_private.catalog c join store_private.admin_product_meta m on m.product_id=c.id),
   'unknown_stock_cost_count',(select count(*) from store_private.catalog c left join store_private.admin_product_meta m on m.product_id=c.id where c.stock>0 and m.cost_price is null));
  select coalesce(jsonb_agg(jsonb_build_object('status',status,'count',n) order by status),'[]') into statuses
   from (select status,count(*) n from store_private.orders where created_at>=start_at and created_at<end_at group by status) x;
  with totals as (
   select (coalesce(t.delivered_at,o.created_at) at time zone 'Asia/Dhaka')::date as sales_day,sum(o.total) sales,count(*) orders
   from store_private.orders o left join store_private.admin_order_times t on t.order_id=o.id
   where o.status='DELIVERED' and coalesce(t.delivered_at,o.created_at)>=start_at and coalesce(t.delivered_at,o.created_at)<end_at group by 1
  ) select coalesce(jsonb_agg(jsonb_build_object('date',g.day_value::date,'sales',coalesce(t.sales,0),'orders',coalesce(t.orders,0)) order by g.day_value),'[]') into daily
   from generate_series(date_from::timestamp,date_to::timestamp,interval '1 day') g(day_value) left join totals t on t.sales_day=g.day_value::date;
  select coalesce(jsonb_agg(to_jsonb(x) order by revenue desc),'[]') into top_products from (
   select (line->>'product_id')::bigint product_id,max(line->>'name') name,sum((line->>'quantity')::integer) quantity,
    sum((line->>'quantity')::integer*(line->>'price')::numeric) revenue
   from store_private.orders o left join store_private.admin_order_times t on t.order_id=o.id cross join lateral jsonb_array_elements(o.items) line
   where o.status='DELIVERED' and coalesce(t.delivered_at,o.created_at)>=start_at and coalesce(t.delivered_at,o.created_at)<end_at
   group by 1 order by revenue desc limit 10) x;
  select coalesce(jsonb_agg(to_jsonb(x) order by stock,id),'[]') into low_stock from (
   select c.id,c.data->>'name' name,c.stock,coalesce(m.reorder_level,5) reorder_level
   from store_private.catalog c left join store_private.admin_product_meta m on m.product_id=c.id
   where c.active and c.stock<=coalesce(m.reorder_level,5) order by c.stock,c.id limit 20) x;
  return jsonb_build_object('schema_version',1,'from',date_from,'to',date_to,'currency','BDT','metrics',metrics,'statuses',statuses,
   'daily',daily,'top_products',top_products,'low_stock',low_stock,
   'notes',jsonb_build_array('Cash figures are manual receipt/refund records; no payment gateway is contacted.',
    'Sales use captured delivery dates; older delivered orders with no captured delivery date use order creation dates.',
    'Profit is unavailable when sold or restocked returned items have unknown historical cost. Stock value covers known-cost available catalog units only; reserved order units are excluded.',
    'Inventory, customers, pending orders and supplier due are current balances; other figures use the selected period.',
    'Damage and manual stock adjustments do not automatically create write-off expenses; net result includes only captured sales costs and recorded operating expenses.',
    'Expiry dates are manually maintained per product; this is not a lot-level or tax accounting system.'));
 else raise exception 'Unknown admin section.';
 end if;
 return jsonb_build_object('schema_version',1,'items',rows_json,'total',count_rows,'offset',off,'limit',lim);
end $$;

create or replace function public.store_admin_mutate(action text,payload jsonb)
 returns jsonb language plpgsql security definer set search_path='' as $$
<<admin_mutation>>
declare
 uid uuid:=store_private.admin_require(); req uuid; digest bytea; previous store_private.admin_receipts%rowtype;
 result jsonb; entity text:=''; summary text:=''; pid bigint; key_id bigint; supplier_key bigint; expected bigint;
 c store_private.catalog%rowtype; m store_private.admin_product_meta%rowtype; s store_private.admin_suppliers%rowtype;
 purchase store_private.admin_purchases%rowtype; expense store_private.admin_expenses%rowtype; ord store_private.orders%rowtype;
 data_json jsonb; items_json jsonb; line jsonb; original_line jsonb; next_json jsonb;
 qty integer; current_qty integer; delta integer; reorder integer; price numeric; old_price numeric; cost numeric;
 amount numeric:=0; total numeric:=0; paid numeric:=0; refunded numeric:=0; returned_qty bigint; original_cost numeric;
 name_text text; cat text; sub text; sku text; barcode text; image_url text; reason text; method text; reference text;
 invoice text; note text; phone text; email text; date_value date; expiry date; active boolean; restock boolean;
begin
 if payload is null or jsonb_typeof(payload)<>'object' or octet_length(payload::text)>60000 then raise exception 'Invalid admin request.';end if;
 if action is null or length(action)>60 then raise exception 'Invalid admin action.';end if;
 req:=(payload->>'request_id')::uuid;
 if req is null then raise exception 'A stable request ID is required.';end if;
 digest:=sha256(convert_to(action||':'||(payload-'request_id')::text,'UTF8'));
 -- Serialise retries of one request without locking every unrelated admin operation.
 perform pg_advisory_xact_lock(hashtextextended(uid::text||':'||req::text,0));
 select * into previous from store_private.admin_receipts where actor_id=uid and request_id=req;
 if found then
  if previous.action<>action or previous.payload_hash<>digest then raise exception 'This request ID was used for different details. Refresh and start a new form.';end if;
  return previous.result;
 end if;
 perform store_private.ensure_account(uid);

 if action='product.save' then
  perform pg_advisory_xact_lock(hashtextextended('smartstore.catalog.metadata',0));
  pid:=store_private.admin_int(coalesce(payload->>'id','0'),'Product ID',0,9223372036854775807);
  name_text:=store_private.admin_text(payload->>'name','Product name',1,150);
  cat:=store_private.admin_text(payload->>'category','Category',1,80);
  sub:=store_private.admin_text(payload->>'subcategory','Subcategory',0,80);
  price:=store_private.admin_money(payload->>'price','Selling price',0.01,10000000);
  old_price:=store_private.admin_money(coalesce(payload->>'old_price','0'),'Original price',0,10000000);
  if old_price>0 and old_price<price then raise exception 'Original price cannot be below selling price.';end if;
  if not exists(select 1 from store_private.content,jsonb_array_elements(data) x where key='categories' and x->>'id'=cat and coalesce(x->>'parent_id','')='') then raise exception 'Choose a valid main category.';end if;
  if sub<>'' and not exists(select 1 from store_private.content,jsonb_array_elements(data) x where key='categories' and x->>'id'=sub and x->>'parent_id'=cat) then raise exception 'Choose a subcategory of the selected category.';end if;
  sku:=store_private.admin_text(payload->>'sku','SKU',0,80);barcode:=store_private.admin_text(payload->>'barcode','Barcode',0,80);
  if sku<>'' and exists(select 1 from store_private.catalog where id<>pid and lower(data->>'sku')=lower(sku)) then raise exception 'This SKU belongs to another product.';end if;
  if barcode<>'' and exists(select 1 from store_private.catalog where id<>pid and data->>'barcode'=barcode) then raise exception 'This barcode belongs to another product.';end if;
  image_url:=store_private.admin_text(payload->>'image_url','Image URL',0,2048);
  if image_url<>'' and image_url !~ '^https://[^[:space:]]+$' then raise exception 'Use a secure HTTPS image URL.';end if;
  active:=store_private.admin_bool(payload->'active',true);
  reorder:=store_private.admin_int(coalesce(payload->>'reorder_level','5'),'Reorder level',0,1000000);
  if nullif(payload->>'expiry_date','') is not null then
   if not store_private.valid_iso_date(payload->>'expiry_date') then raise exception 'Best-before date must be YYYY-MM-DD.';end if;
   expiry:=(payload->>'expiry_date')::date;
   if expiry<date '2000-01-01' or expiry>date '2200-01-01' then raise exception 'Choose a realistic best-before date.';end if;
  end if;
  if nullif(payload->>'cost_price','') is not null then cost:=store_private.admin_money(payload->>'cost_price','Buying cost',0,10000000);end if;
  if pid>0 then
   select * into c from store_private.catalog where id=pid for update;
   if not found then raise exception 'Product not found.';end if;
   select * into m from store_private.admin_product_meta where product_id=pid for update;
   expected:=store_private.admin_int(payload->>'version','Product version',1,9223372036854775807);
   if m.version<>expected then raise exception 'This product changed. Refresh before saving.';end if;
   data_json:=c.data;
   -- Attribution describes one specific asset. Do not retain old credits for a replacement URL.
   if coalesce(c.data->>'image_url','')<>image_url then data_json:=data_json-'image_credit'-'image_source'-'image_license'-'image_note';end if;
  else
   data_json:='{}';
   qty:=store_private.admin_int(coalesce(payload->>'initial_stock','0'),'Opening stock',0,1000000);
  end if;
  data_json:=data_json||jsonb_build_object('name',name_text,'nameBn',store_private.admin_text(payload->>'nameBn','Bangla name',0,150),
   'description',store_private.admin_text(payload->>'description','Description',0,3000),'sku',sku,'barcode',barcode,
   'category',cat,'subcategory',sub,'brand',store_private.admin_text(payload->>'brand','Brand',0,80),
   'unit',store_private.admin_text(payload->>'unit','Pack/unit',1,40),'old_price',old_price,'image_url',image_url,
   'icon',store_private.admin_text(coalesce(payload->>'icon',data_json->>'icon','basket'),'Icon',1,80));
  if store_private.admin_bool(payload->'verify_price',false) then data_json:=data_json||jsonb_build_object('sample_price',false);end if;
  if store_private.admin_bool(payload->'verify_stock',false) then data_json:=data_json||jsonb_build_object('sample_stock',false);end if;
  if store_private.admin_bool(payload->'verify_photo',false) then data_json:=data_json||jsonb_build_object('reference_photo',false);end if;
  perform set_config('smartstore.admin_reason','Opening stock: product creation',true);
  if pid=0 then
   insert into store_private.catalog(data,price,stock,active) values(data_json,price,qty,active) returning id into pid;
  else
   -- Do not overwrite stock from an old product edit form.
   update store_private.catalog set data=data_json,price=admin_mutation.price,active=admin_mutation.active where id=pid;
  end if;
  update store_private.admin_product_meta set cost_price=cost,reorder_level=reorder,expiry_date=expiry,version=version+1,updated_at=now() where product_id=pid;
  entity:=pid::text;summary:=name_text;result:=jsonb_build_object('ok',true,'id',pid,'product_id',pid);
 elsif action='stock.adjust' then
  pid:=store_private.admin_int(payload->>'product_id','Product ID',1,9223372036854775807);
  delta:=store_private.admin_int(payload->>'delta','Stock adjustment',-1000000,1000000);
  if delta=0 then raise exception 'Enter a nonzero stock change.';end if;
  expected:=store_private.admin_int(payload->>'expected_stock','Expected stock',0,1000000);
  reason:=store_private.admin_text(payload->>'reason','Adjustment reason',3,300);
  select * into c from store_private.catalog where id=pid for update;
  if not found then raise exception 'Product not found.';end if;
  if c.stock<>expected then raise exception 'Stock changed. Refresh and review the adjustment.';end if;
  if c.stock+delta not between 0 and 1000000 then raise exception 'Adjustment would create invalid stock.';end if;
  perform set_config('smartstore.admin_reason','Manual adjustment: '||reason,true);
  update store_private.catalog set stock=stock+delta where id=pid;
  entity:=pid::text;summary:=delta::text||' packs: '||reason;result:=jsonb_build_object('ok',true,'id',pid,'product_id',pid,'stock',c.stock+delta);
 elsif action='supplier.save' then
  key_id:=store_private.admin_int(coalesce(payload->>'id','0'),'Supplier ID',0,9223372036854775807);
  name_text:=store_private.admin_text(payload->>'name','Supplier name',1,150);
  phone:=store_private.normal_phone(payload->>'phone');
  if phone<>'' and phone !~ '^[+]?[0-9]{7,15}$' then raise exception 'Enter a valid supplier phone.';end if;
  email:=store_private.admin_text(payload->>'email','Supplier email',0,200);
  if email<>'' and email !~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$' then raise exception 'Enter a valid supplier email.';end if;
  note:=store_private.admin_text(payload->>'address','Supplier address',0,500);active:=store_private.admin_bool(payload->'active',true);
  if key_id=0 then
   insert into store_private.admin_suppliers(name,phone,email,address,active) values(name_text,phone,email,note,active) returning id into key_id;
  else
   select * into s from store_private.admin_suppliers where id=key_id for update;
   if not found then raise exception 'Supplier not found.';end if;
   expected:=store_private.admin_int(payload->>'version','Supplier version',1,9223372036854775807);
   if s.version<>expected then raise exception 'Supplier changed. Refresh before saving.';end if;
   update store_private.admin_suppliers set name=name_text,phone=admin_mutation.phone,email=admin_mutation.email,address=note,active=admin_mutation.active,version=version+1,updated_at=now() where id=key_id;
  end if;
  entity:=key_id::text;summary:=name_text;result:=jsonb_build_object('ok',true,'id',key_id);
 elsif action='purchase.receive' then
  supplier_key:=store_private.admin_int(payload->>'supplier_id','Supplier ID',1,9223372036854775807);
  select * into s from store_private.admin_suppliers where id=supplier_key for update;
  if not found or not s.active then raise exception 'Choose an active supplier.';end if;
  invoice:=store_private.admin_text(payload->>'invoice_no','Invoice number',1,100);
  if exists(select 1 from store_private.admin_purchases where supplier_id=supplier_key and lower(invoice_no)=lower(invoice)) then raise exception 'This supplier invoice is already recorded.';end if;
  date_value:=store_private.admin_date(payload->>'purchase_date','Purchase date');
  note:=store_private.admin_text(payload->>'notes','Purchase notes',0,500);
  paid:=store_private.admin_money(coalesce(payload->>'paid_amount','0'),'Amount paid',0,1000000000000);
  method:=store_private.admin_method(payload->>'method');reference:=store_private.admin_text(payload->>'reference','Payment reference',0,200);
  items_json:=payload->'items';
  if items_json is null or jsonb_typeof(items_json)<>'array' or jsonb_array_length(items_json) not between 1 and 50 then raise exception 'Add 1–50 purchase items.';end if;
  if (select count(*) from jsonb_array_elements(items_json))<>(select count(distinct store_private.admin_int(value->>'product_id','Product ID',1,9223372036854775807)) from jsonb_array_elements(items_json)) then raise exception 'Combine duplicate products in the purchase.';end if;
  next_json:='[]';total:=0;
  for line in select value from jsonb_array_elements(items_json) order by store_private.admin_int(value->>'product_id','Product ID',1,9223372036854775807) loop
   if jsonb_typeof(line)<>'object' then raise exception 'Invalid purchase item.';end if;
   pid:=store_private.admin_int(line->>'product_id','Product ID',1,9223372036854775807);
   qty:=store_private.admin_int(line->>'quantity','Purchase quantity',1,1000000);
   cost:=store_private.admin_money(line->>'unit_cost','Purchase unit cost',0.01,10000000);
   select * into c from store_private.catalog where id=pid for update;
   if not found then raise exception 'Purchase product not found.';end if;
   if c.stock+qty>1000000 then raise exception 'Stock limit exceeded for %.',c.data->>'name';end if;
   select * into m from store_private.admin_product_meta where product_id=pid for update;
   -- Unknown opening stock cost stays unknown; a purchase cannot invent the cost of old units.
   if c.stock=0 then original_cost:=cost;
   elsif m.cost_price is null then original_cost:=null;
   else original_cost:=round((c.stock*m.cost_price+qty*cost)/(c.stock+qty),2);end if;
   update store_private.admin_product_meta set cost_price=original_cost,version=version+1,updated_at=now() where product_id=pid;
   perform set_config('smartstore.admin_reason','Purchase invoice '||invoice,true);
   update store_private.catalog set stock=stock+qty where id=pid;
   total:=total+qty*cost;
   if total>1000000000000 then raise exception 'Purchase total exceeds the supported limit.';end if;
   next_json:=next_json||jsonb_build_array(jsonb_build_object('product_id',pid,'name',c.data->>'name','unit',c.data->>'unit','quantity',qty,'unit_cost',cost));
  end loop;
  if paid>total then raise exception 'Paid amount cannot exceed the purchase total.';end if;
  insert into store_private.admin_purchases(supplier_id,invoice_no,purchase_date,items,total,notes,actor_id)
   values(supplier_key,invoice,date_value,next_json,total,note,uid) returning id into key_id;
  if paid>0 then insert into store_private.admin_purchase_payments(purchase_id,amount,method,reference,note,actor_id) values(key_id,paid,method,reference,'Payment at receipt',uid);end if;
  entity:=key_id::text;summary:='Received invoice '||invoice;result:=jsonb_build_object('ok',true,'id',key_id,'total',total);
 elsif action='purchase.payment' then
  key_id:=store_private.admin_int(payload->>'purchase_id','Purchase ID',1,9223372036854775807);
  amount:=store_private.admin_money(payload->>'amount','Payment amount',0.01,1000000000000);
  method:=store_private.admin_method(payload->>'method');reference:=store_private.admin_text(payload->>'reference','Payment reference',0,200);
  note:=store_private.admin_text(payload->>'note','Payment note',0,500);
  select * into purchase from store_private.admin_purchases where id=key_id for update;
  if not found then raise exception 'Purchase not found.';end if;
  select coalesce(sum(p.amount),0) into paid from store_private.admin_purchase_payments p where p.purchase_id=key_id;
  if amount>purchase.total-paid then raise exception 'Payment exceeds the supplier balance due.';end if;
  insert into store_private.admin_purchase_payments(purchase_id,amount,method,reference,note,actor_id) values(key_id,amount,method,reference,note,uid);
  entity:=key_id::text;summary:='Supplier payment '||amount;result:=jsonb_build_object('ok',true,'id',key_id,'amount',amount);
 elsif action='expense.save' then
  name_text:=store_private.admin_text(payload->>'category','Expense category',1,80);
  amount:=store_private.admin_money(payload->>'amount','Expense amount',0.01,100000000);
  date_value:=store_private.admin_date(payload->>'expense_date','Expense date');note:=store_private.admin_text(payload->>'note','Expense note',0,500);
  insert into store_private.admin_expenses(category,amount,expense_date,note,actor_id) values(name_text,amount,date_value,note,uid) returning id into key_id;
  entity:=key_id::text;summary:=name_text||' '||amount;result:=jsonb_build_object('ok',true,'id',key_id);
 elsif action='expense.void' then
  key_id:=store_private.admin_int(payload->>'id','Expense ID',1,9223372036854775807);reason:=store_private.admin_text(payload->>'reason','Void reason',3,500);
  select * into expense from store_private.admin_expenses where id=key_id for update;
  if not found or expense.voided then raise exception 'Expense is missing or already voided.';end if;
  update store_private.admin_expenses set voided=true,void_reason=reason,voided_by=uid,voided_at=now() where id=key_id;
  entity:=key_id::text;summary:='Voided: '||reason;result:=jsonb_build_object('ok',true,'id',key_id);
 elsif action='order.payment' then
  key_id:=store_private.admin_int(payload->>'order_id','Order ID',1,9223372036854775807);
  amount:=store_private.admin_money(payload->>'amount','Received amount',0.01,10000000000);
  method:=store_private.admin_method(payload->>'method');reference:=store_private.admin_text(payload->>'reference','Payment reference',0,200);
  note:=store_private.admin_text(payload->>'note','Payment note',0,500);
  select * into ord from store_private.orders where id=key_id for update;
  if not found or ord.status='CANCELLED' then raise exception 'Choose an order that has not been cancelled.';end if;
  select coalesce(sum(p.amount),0) into paid from store_private.admin_order_payments p where p.order_id=key_id;
  if amount>ord.total-paid then raise exception 'Received amount exceeds the unpaid order balance.';end if;
  insert into store_private.admin_order_payments(order_id,amount,method,reference,note,actor_id) values(key_id,amount,method,reference,note,uid);
  entity:=key_id::text;summary:='Customer payment '||amount;result:=jsonb_build_object('ok',true,'id',key_id,'order_id',key_id,'amount',amount);
 elsif action='order.refund' then
  key_id:=store_private.admin_int(payload->>'order_id','Order ID',1,9223372036854775807);
  reason:=store_private.admin_text(payload->>'reason','Refund reason',3,500);
  method:=store_private.admin_method(payload->>'method');reference:=store_private.admin_text(payload->>'reference','Refund reference',0,200);
  restock:=store_private.admin_bool(payload->'restock',false);
  select * into ord from store_private.orders where id=key_id for update;
  if not found or ord.status not in('DELIVERED','CANCELLED') then raise exception 'Only delivered or cancelled orders can be refunded.';end if;
  select coalesce(sum(p.amount),0) into paid from store_private.admin_order_payments p where p.order_id=key_id;
  select coalesce(sum(r.amount),0) into refunded from store_private.admin_refunds r where r.order_id=key_id;
  if paid<=refunded then raise exception 'No recorded customer payment remains to refund.';end if;
  next_json:='[]';total:=0;
  if ord.status='CANCELLED' then
   if restock then raise exception 'Cancelled order stock was already restored. Do not restock it again.';end if;
   if coalesce(jsonb_typeof(payload->'items'),'array')<>'array' or coalesce(jsonb_array_length(payload->'items'),0)>0 then raise exception 'For a cancelled order, refund the recorded payment without item returns.';end if;
   total:=paid-refunded;
  else
   items_json:=payload->'items';
   if items_json is null or jsonb_typeof(items_json)<>'array' or jsonb_array_length(items_json) not between 1 and 100 then raise exception 'Choose 1–100 returned order items.';end if;
   if (select count(*) from jsonb_array_elements(items_json))<>(select count(distinct store_private.admin_int(value->>'product_id','Product ID',1,9223372036854775807)) from jsonb_array_elements(items_json)) then raise exception 'Combine duplicate returned products.';end if;
   for line in select value from jsonb_array_elements(items_json) order by store_private.admin_int(value->>'product_id','Product ID',1,9223372036854775807) loop
    pid:=store_private.admin_int(line->>'product_id','Product ID',1,9223372036854775807);
    qty:=store_private.admin_int(line->>'quantity','Returned quantity',1,1000000);
    select x into original_line from jsonb_array_elements(ord.items) x where (x->>'product_id')::bigint=pid;
    if original_line is null then raise exception 'Product was not part of this order.';end if;
    select coalesce(sum((x->>'quantity')::integer),0) into returned_qty from store_private.admin_refunds r,jsonb_array_elements(r.items) x where r.order_id=key_id and (x->>'product_id')::bigint=pid;
    if qty>(original_line->>'quantity')::integer-returned_qty then raise exception 'Returned quantity exceeds the unreturned purchased quantity.';end if;
    select unit_cost into original_cost from store_private.admin_order_costs where order_id=key_id and product_id=pid;
    if restock then
     select * into c from store_private.catalog where id=pid for update;
     if not found or c.stock+qty>1000000 then raise exception 'Returned product cannot be restocked.';end if;
     select * into m from store_private.admin_product_meta where product_id=pid for update;
     if c.stock=0 then cost:=original_cost;
     elsif original_cost is null or m.cost_price is null then cost:=null;
     else cost:=round((c.stock*m.cost_price+qty*original_cost)/(c.stock+qty),2);end if;
     update store_private.admin_product_meta set cost_price=cost,version=version+1,updated_at=now() where product_id=pid;
     perform set_config('smartstore.admin_reason','Return from order #'||key_id||': '||reason,true);
     update store_private.catalog set stock=stock+qty where id=pid;
    end if;
    total:=total+qty*(original_line->>'price')::numeric;
    next_json:=next_json||jsonb_build_array(jsonb_build_object('product_id',pid,'quantity',qty,'price',(original_line->>'price')::numeric,'unit_cost',original_cost));
   end loop;
   if total<=0 or total>paid-refunded then raise exception 'Refund exceeds the remaining recorded payment. Record the actual payment first.';end if;
  end if;
  insert into store_private.admin_refunds(order_id,amount,items,restock,sale_return,reason,method,reference,actor_id)
   values(key_id,total,next_json,restock,ord.status='DELIVERED',reason,method,reference,uid) returning id into pid;
  entity:=key_id::text;summary:='Refund '||total||': '||reason;result:=jsonb_build_object('ok',true,'id',pid,'order_id',key_id,'amount',total);
 elsif action='order.status' then
  key_id:=store_private.admin_int(payload->>'id','Order ID',1,9223372036854775807);
  reason:=store_private.admin_text(payload->>'reason','Status note',0,300);
  perform set_config('smartstore.admin_reason','Order #'||key_id||' '||coalesce(payload->>'status','')||case when reason<>'' then ': '||reason else '' end,true);
  result:=public.store_mutate('admin.order.status',jsonb_build_object('id',key_id,'status',payload->>'status'));
  entity:=key_id::text;summary:=coalesce(payload->>'status','')||' '||reason;result:=result||jsonb_build_object('id',key_id,'order_id',key_id);
 elsif action in('category.save','category.delete') then
  perform pg_advisory_xact_lock(hashtextextended('smartstore.catalog.metadata',0));
  insert into store_private.content(key,data) values('categories','[]') on conflict(key) do nothing;
  select data into items_json from store_private.content where key='categories' for update;
  cat:=store_private.admin_text(payload->>'id','Category ID',0,80);
  if cat='' and action='category.save' then cat:='category-'||substr(replace(gen_random_uuid()::text,'-',''),1,12);end if;
  if cat !~ '^[a-z0-9][a-z0-9_-]{0,79}$' then raise exception 'Category ID must be a lowercase slug.';end if;
  select x into original_line from jsonb_array_elements(items_json) x where x->>'id'=cat;
  if action='category.delete' then
   if original_line is null then raise exception 'Category not found.';end if;
   if exists(select 1 from store_private.catalog where data->>'category'=cat or data->>'subcategory'=cat)
    or exists(select 1 from jsonb_array_elements(items_json) x where x->>'parent_id'=cat) then raise exception 'Move assigned products and subcategories before deleting this category.';end if;
   select coalesce(jsonb_agg(x order by pos),'[]') into next_json from jsonb_array_elements(items_json) with ordinality e(x,pos) where x->>'id'<>cat;
   summary:='Deleted unused category '||coalesce(original_line->>'name',cat);
  else
   name_text:=store_private.admin_text(payload->>'name','Category name',1,100);sub:=store_private.admin_text(payload->>'parent_id','Parent category',0,80);
   if sub=cat or (sub<>'' and not exists(select 1 from jsonb_array_elements(items_json) x where x->>'id'=sub and coalesce(x->>'parent_id','')='')) then raise exception 'Choose a different main category as the parent.';end if;
   if original_line is not null and coalesce(original_line->>'parent_id','')<>sub and (
    exists(select 1 from store_private.catalog where data->>'category'=cat or data->>'subcategory'=cat)
    or exists(select 1 from jsonb_array_elements(items_json) x where x->>'parent_id'=cat)) then raise exception 'An assigned category cannot change parent.';end if;
   select coalesce(jsonb_agg(x order by pos),'[]') into next_json from jsonb_array_elements(items_json) with ordinality e(x,pos) where x->>'id'<>cat;
   if jsonb_array_length(next_json)>=500 then raise exception 'Category limit reached.';end if;
   next_json:=next_json||jsonb_build_array(coalesce(original_line,'{}')||jsonb_build_object('id',cat,'name',name_text,'parent_id',sub,'icon',store_private.admin_text(coalesce(payload->>'icon','shop'),'Category icon',1,80)));
   summary:=name_text;
  end if;
  update store_private.content set data=next_json where key='categories';
  entity:=cat;result:=jsonb_build_object('ok',true,'id',cat);
 elsif action='settings.save' then
  name_text:=store_private.admin_text(payload->>'shop_name','Store name',1,80);
  phone:=store_private.normal_phone(payload->>'support_phone');
  if phone<>'' and phone !~ '^[+]?[0-9]{7,15}$' then raise exception 'Enter a valid support phone.';end if;
  email:=store_private.admin_text(payload->>'support_email','Support email',0,200);
  if email<>'' and email !~ '^[^[:space:]@]+@[^[:space:]@]+[.][^[:space:]@]+$' then raise exception 'Enter a valid support email.';end if;
  insert into store_private.content(key,data) values('settings','{}') on conflict(key) do nothing;
  select data into data_json from store_private.content where key='settings' for update;
  data_json:=data_json||jsonb_build_object('shop_name',name_text,'support_phone',phone,'support_email',email,
   'address',store_private.admin_text(payload->>'address','Store address',0,500),
   'opening_hours',store_private.admin_text(payload->>'opening_hours','Opening hours',0,200),
   'delivery_note',store_private.admin_text(payload->>'delivery_note','Delivery note',0,500));
  update store_private.content set data=data_json where key='settings';
  entity:='settings';summary:=name_text;result:=jsonb_build_object('ok',true,'id','settings');
 elsif action in('banner.save','banner.delete') then
  insert into store_private.content(key,data) values('banners','[]') on conflict(key) do nothing;
  result:=public.store_mutate('admin.'||action,payload-'request_id');
  entity:=coalesce(payload->>'id','');summary:=left(coalesce(payload->>'title','Banner'),150);
 else raise exception 'Unknown admin action.';
 end if;

 result:=coalesce(result,jsonb_build_object('ok',true))||jsonb_build_object('action',action);
 if not coalesce((result->>'ok')::boolean,false) then raise exception 'Admin action was not confirmed.';end if;
 insert into store_private.admin_audit(action,entity_id,summary,actor_id) values(action,entity,left(summary,500),uid);
 insert into store_private.admin_receipts(actor_id,request_id,action,payload_hash,result) values(uid,req,action,digest,result);
 return result;
end $$;

-- Authenticated does not mean authorised: each exposed function also checks the server-side admin role.
revoke all on function public.store_admin_query(text,jsonb),public.store_admin_mutate(text,jsonb) from public,anon,authenticated;
grant execute on function public.store_admin_query(text,jsonb),public.store_admin_mutate(text,jsonb) to authenticated;
revoke all on all functions in schema store_private from public,anon,authenticated;
notify pgrst,'reload schema';
commit;
