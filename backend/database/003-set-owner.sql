-- LEGACY single-owner bootstrap. New deployments should normally use 004-admin-allowlist.sql.
-- If you prefer the legacy mechanism, first create and confirm this account, then run this file.
-- Passwords are managed only by Supabase Auth.
do $$
declare owner_email text := 'jobayerhassan788@gmail.com'; selected_user uuid;
begin
 select id into selected_user from auth.users where lower(email)=lower(owner_email) and email_confirmed_at is not null;
 if selected_user is null then raise exception 'Create and confirm this account first.';end if;
 insert into store_private.owner(singleton,user_id) values(true,selected_user)
 on conflict(singleton) do update set user_id=excluded.user_id;
end $$;
