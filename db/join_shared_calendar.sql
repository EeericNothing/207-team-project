begin;

-- Keep calendar credentials inside the database and route membership inserts through the RPCs.
revoke select on table public.shared_calendars from anon, authenticated;
grant select (id, name) on table public.shared_calendars to anon, authenticated;
revoke insert, update on table public.calendar_memberships from anon, authenticated;
drop policy if exists "join calendars" on public.calendar_memberships;

-- Creation still inserts the creator's membership in the same transaction.
alter function public.create_shared_calendar(text, text, bigint) security definer;
alter function public.create_shared_calendar(text, text, bigint) set search_path = '';

create or replace function public.join_shared_calendar(
    p_calendar_id integer,
    p_password text,
    p_user_id bigint)
returns table (joined boolean)
language sql
security definer
set search_path = ''
as $$
    with matching_calendar as (
        select calendar.id
        from public.shared_calendars as calendar
        where calendar.id = p_calendar_id
          and calendar.password = p_password
        for share
    ),
    added_membership as (
        insert into public.calendar_memberships (calendar_id, user_id)
        select id, p_user_id
        from matching_calendar
        on conflict (calendar_id, user_id) do nothing
    )
    select exists (select 1 from matching_calendar);
$$;

revoke execute on function public.join_shared_calendar(integer, text, bigint) from public;
grant execute on function public.join_shared_calendar(integer, text, bigint) to anon, authenticated;

commit;
