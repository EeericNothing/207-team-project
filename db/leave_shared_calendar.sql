begin;

create or replace function public.leave_shared_calendar(
    p_calendar_id integer,
    p_user_id bigint)
returns void
language plpgsql
-- The app role has no calendar UPDATE policy, so it cannot lock this row itself.
security definer
set search_path = ''
as $$
begin
    perform pg_catalog.pg_advisory_xact_lock(207, p_calendar_id);
    -- Serialize departures with each other and with join_shared_calendar's FOR SHARE lock.
    perform id
    from public.shared_calendars
    where id = p_calendar_id
    for update;

    if not found or not exists (
        select 1
        from public.calendar_memberships
        where calendar_id = p_calendar_id and user_id = p_user_id
    ) then
        return;
    end if;

    -- UC11 deletes events authored by the departing member. Attendance cascades.
    delete from public.events
    where calendar_id = p_calendar_id and author_id = p_user_id;

    delete from public.event_attendees as attendee
    using public.events as event
    where attendee.event_id = event.id
      and event.calendar_id = p_calendar_id
      and attendee.user_id = p_user_id;

    delete from public.calendar_memberships
    where calendar_id = p_calendar_id and user_id = p_user_id;

    if not exists (
        select 1 from public.calendar_memberships where calendar_id = p_calendar_id
    ) then
        delete from public.shared_calendars where id = p_calendar_id;
    end if;
end;
$$;

revoke execute on function public.leave_shared_calendar(integer, bigint) from public;
grant execute on function public.leave_shared_calendar(integer, bigint) to anon, authenticated;

commit;
