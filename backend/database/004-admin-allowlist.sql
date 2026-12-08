-- Smart Store staff bootstrap for this deployment.
-- This file contains an email address, not a password or privileged API key.
-- It is safe to run before the Google/email account exists; first successful login links the UUID.
begin;

insert into store_private.staff_allowlist(email, role, active)
values ('jobayerhassan788@gmail.com', 'ADMIN', true)
on conflict(email) do nothing;

-- If the account already exists and is confirmed, link it now. Otherwise store_role() links it
-- automatically on the first successful sign-in.
update store_private.staff_allowlist a
set user_id=u.id
from auth.users u
where a.email=lower(u.email)
  and a.email='jobayerhassan788@gmail.com'
  and a.active
  and u.email_confirmed_at is not null
  and (a.user_id is null or a.user_id=u.id);

commit;
