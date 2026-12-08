-- Use Cases 4 & 15: persist each user's availability intervals on public.users.
-- Run once in the Supabase SQL Editor after team review.

begin;

alter table public.users
    add column if not exists availability jsonb not null default '[]'::jsonb;

drop policy if exists "update users" on public.users;
create policy "update users" on public.users for update using (true) with check (true);

-- Only availability can be patched by the app role. Do not open password/email updates.
revoke update on public.users from anon, authenticated;
grant update (availability) on public.users to anon, authenticated;
notify pgrst, 'reload schema';
commit;
