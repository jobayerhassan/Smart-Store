-- Smart Store: block NEW checkout orders that still use unverified catalog values.
-- Review and run manually in the existing store project; no catalog values are changed.
-- Existing orders, cancellations, fulfilment and customer/admin RPCs are preserved.
begin;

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

commit;
