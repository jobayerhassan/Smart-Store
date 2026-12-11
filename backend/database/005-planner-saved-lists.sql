-- Optional additive Smart Store planner setup. Run AFTER existing database setup.
-- Existing catalog, accounts, orders, pantry and functions are not replaced.
begin;
create table if not exists public.smart_store_saved_plans (
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  id uuid not null,
  plan jsonb not null,
  updated_at timestamptz not null default now(),
  primary key (user_id,id),
  constraint planner_plan_shape check (
    jsonb_typeof(plan)='object' and octet_length(plan::text)<=120000
    and coalesce(jsonb_typeof(plan->'title'),'')='string'
    and length(trim(plan->>'title')) between 1 and 100
    and coalesce(jsonb_typeof(plan->'anchor'),'')='string'
    and coalesce(jsonb_typeof(plan->'budget_cents'),'')='number'
    and case when jsonb_typeof(plan->'needs')='array' then jsonb_array_length(plan->'needs') between 1 and 800 else false end
  )
);
alter table public.smart_store_saved_plans enable row level security;
revoke all on public.smart_store_saved_plans from public,anon,authenticated;
grant select,insert,update,delete on public.smart_store_saved_plans to authenticated;
drop policy if exists planner_owner_select on public.smart_store_saved_plans;
create policy planner_owner_select on public.smart_store_saved_plans for select to authenticated using ((select auth.uid())=user_id);
drop policy if exists planner_owner_insert on public.smart_store_saved_plans;
create policy planner_owner_insert on public.smart_store_saved_plans for insert to authenticated with check ((select auth.uid())=user_id);
drop policy if exists planner_owner_update on public.smart_store_saved_plans;
create policy planner_owner_update on public.smart_store_saved_plans for update to authenticated using ((select auth.uid())=user_id) with check ((select auth.uid())=user_id);
drop policy if exists planner_owner_delete on public.smart_store_saved_plans;
create policy planner_owner_delete on public.smart_store_saved_plans for delete to authenticated using ((select auth.uid())=user_id);

create or replace function public.planner_list() returns jsonb language sql security invoker set search_path='' as $$
  select jsonb_build_object('lists',coalesce(jsonb_agg(jsonb_build_object('id',id,'title',plan->>'title','anchor',plan->>'anchor') order by updated_at desc),'[]'::jsonb))
  from (select * from public.smart_store_saved_plans where user_id=(select auth.uid()) order by updated_at desc limit 50) p;
$$;
create or replace function public.planner_get(p_id uuid) returns jsonb language plpgsql security invoker set search_path='' as $$
declare v jsonb;
begin
  select plan into v from public.smart_store_saved_plans where user_id=(select auth.uid()) and id=p_id;
  if not found then raise exception 'List not found.';end if;
  return jsonb_build_object('plan',v);
end $$;
create or replace function public.planner_save(p_id uuid,p_plan jsonb) returns jsonb language plpgsql security invoker set search_path='' as $$
declare uid uuid:=auth.uid(); v jsonb; a numeric; d numeric; s numeric;
begin
  if uid is null or p_id is null then raise exception 'Sign in to save a list.';end if;
  if p_plan is null or jsonb_typeof(p_plan)<>'object' or octet_length(p_plan::text)>120000
     or coalesce(jsonb_typeof(p_plan->'title'),'')<>'string' or length(trim(p_plan->>'title')) not between 1 and 100
     or coalesce(p_plan->>'anchor','') !~ '^\d{4}-\d{2}-\d{2}$'
     or coalesce(jsonb_typeof(p_plan->'budget_cents'),'')<>'number'
     or coalesce(jsonb_typeof(p_plan->'needs'),'')<>'array' then raise exception 'Invalid list.';end if;
  perform (p_plan->>'anchor')::date;
  a:=(p_plan->>'budget_cents')::numeric;
  if a<0 or a>100000000000 or a<>trunc(a) or jsonb_array_length(p_plan->'needs') not between 1 and 800 then raise exception 'Invalid list size or budget.';end if;
  for v in select value from jsonb_array_elements(p_plan->'needs') loop
    if jsonb_typeof(v)<>'object' or coalesce(jsonb_typeof(v->'name'),'')<>'string' or length(trim(v->>'name')) not between 1 and 100
       or coalesce(v->>'unit','') not in('g','ml','pc') or coalesce(jsonb_typeof(v->'amount'),'')<>'number'
       or coalesce(jsonb_typeof(v->'day'),'')<>'number' or coalesce(jsonb_typeof(v->'span'),'')<>'number' then raise exception 'Invalid list item.';end if;
    a:=(v->>'amount')::numeric; d:=(v->>'day')::numeric; s:=(v->>'span')::numeric;
    if a<=0 or a>1000000 or d<0 or d>60 or d<>trunc(d) or s<1 or s>60 or s<>trunc(s) then raise exception 'Invalid list quantity or date.';end if;
  end loop;
  if not exists(select 1 from public.smart_store_saved_plans where user_id=uid and id=p_id)
     and (select count(*) from public.smart_store_saved_plans where user_id=uid)>=50 then raise exception 'Save up to 50 shopping lists.';end if;
  insert into public.smart_store_saved_plans(user_id,id,plan) values(uid,p_id,p_plan)
    on conflict(user_id,id) do update set plan=excluded.plan,updated_at=now();
  return jsonb_build_object('ok',true,'id',p_id);
end $$;
create or replace function public.planner_delete(p_id uuid) returns jsonb language plpgsql security invoker set search_path='' as $$
begin
  delete from public.smart_store_saved_plans where user_id=(select auth.uid()) and id=p_id;
  return jsonb_build_object('ok',found);
end $$;
revoke all on function public.planner_list(),public.planner_get(uuid),public.planner_save(uuid,jsonb),public.planner_delete(uuid) from public,anon,authenticated;
grant execute on function public.planner_list(),public.planner_get(uuid),public.planner_save(uuid,jsonb),public.planner_delete(uuid) to authenticated;
notify pgrst,'reload schema';
commit;
