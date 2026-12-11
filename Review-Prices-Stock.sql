-- Admin worksheet. By default it only lists the queue and approves nothing.
-- After checking the price and counting the physical packs, replace the empty JSON array with your
-- checked rows, for example [{"id":123,"price":80,"stock":12}].
-- A mismatch rolls back the whole batch. Correct values in Admin first.
begin;
create temporary table checked_packs(
  id bigint primary key, price numeric not null check(price>0 and price=round(price,2)),
  stock integer not null check(stock>=0)
) on commit drop;
insert into checked_packs
select * from jsonb_to_recordset($checked$[]$checked$::jsonb)
  as r(id bigint,price numeric,stock integer);
do $review$
begin
 perform 1 from store_private.catalog c join checked_packs p on c.id=p.id for update of c;
 if exists(select 1 from checked_packs p left join store_private.catalog c on c.id=p.id
           where c.id is null or c.price<>p.price or c.stock<>p.stock) then
   raise exception 'Price or stock differs. Refresh and check the products again.';
 end if;
 update store_private.catalog c set data=c.data||jsonb_build_object('sample_price',false,'sample_stock',false)
 from checked_packs p where c.id=p.id and
   (c.data->>'sample_price'='true' or c.data->>'sample_stock'='true');
end $review$;
commit;
select id,data->>'name' as product,data->>'unit' as pack,price,stock
from store_private.catalog
where data->>'sample_price'='true' or data->>'sample_stock'='true'
order by id;
