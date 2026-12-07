-- UC4 & UC15: Store each user's availability intervals on their account row.
--
-- Apply once in the Supabase SQL Editor after PR review.

begin;

alter table public.users
    add column if not exists availability jsonb not null default '[]'::jsonb;

drop policy if exists "update users" on public.users;
create policy "update users" on public.users for update using (true) with check (true);

commit;
