-- Upgrade an existing Overlap database after db/leave_shared_calendar.sql.
-- Every event mutation below is one transaction and returns its confirmed state.
-- The course app uses its own account IDs, not Supabase Auth; checks here enforce
-- the same trusted-client membership/author rules as the Java use cases.
begin;

create or replace function public.overlap_event_snapshot(p_event_id integer)
returns jsonb language sql stable security invoker set search_path = ''
as $$
    select jsonb_build_object(
        'id', event.id, 'name', event.name, 'description', event.description,
        'starts_at', event.starts_at, 'ends_at', event.ends_at, 'author_id', event.author_id,
        'event_attendees', coalesce((
            select jsonb_agg(jsonb_build_object('user_id', attendee.user_id) order by attendee.user_id)
            from public.event_attendees attendee where attendee.event_id = event.id
        ), '[]'::jsonb))
    from public.events event where event.id = p_event_id;
$$;

-- All event operations take this calendar-level shared advisory lock before
-- locking an event. Leaving the calendar takes the matching exclusive lock.
-- This avoids requiring a calendar UPDATE policy just to lock a calendar row.
create or replace function public.overlap_lock_event(p_event_id integer)
returns public.events language plpgsql security invoker set search_path = ''
as $$
declare
    calendar_ref integer;
    locked_event public.events;
begin
    select calendar_id into calendar_ref from public.events where id = p_event_id;
    if not found then raise exception 'Event no longer exists'; end if;
    perform pg_catalog.pg_advisory_xact_lock_shared(207, calendar_ref);
    select * into locked_event from public.events where id = p_event_id for update;
    if not found or locked_event.calendar_id <> calendar_ref then
        raise exception 'Event no longer exists on this calendar';
    end if;
    return locked_event;
end;
$$;

create or replace function public.create_calendar_event(
    p_calendar_id integer, p_author_id bigint, p_name text, p_description text,
    p_starts_at timestamptz, p_ends_at timestamptz, p_attendee_ids bigint[])
returns table(event_data jsonb) language plpgsql security invoker set search_path = ''
as $$
declare
    new_id integer;
begin
    perform pg_catalog.pg_advisory_xact_lock_shared(207, p_calendar_id);
    if not exists(select 1 from public.calendar_memberships
                  where calendar_id = p_calendar_id and user_id = p_author_id) then
        raise exception 'The author must belong to the calendar';
    end if;
    if p_name is null or btrim(p_name) = '' then raise exception 'Event name is required'; end if;
    if p_attendee_ids is null or not (p_author_id = any(p_attendee_ids)) then
        raise exception 'The author must attend a new event';
    end if;
    if exists(select 1 from unnest(p_attendee_ids) as person(user_id)
              where not exists(select 1 from public.calendar_memberships member
                               where member.calendar_id = p_calendar_id and member.user_id = person.user_id)) then
        raise exception 'Every attendee must belong to the calendar';
    end if;
    insert into public.events(calendar_id, author_id, name, description, starts_at, ends_at)
    values(p_calendar_id, p_author_id, btrim(p_name), coalesce(p_description, ''), p_starts_at, p_ends_at)
    returning id into new_id;
    insert into public.event_attendees(event_id, user_id)
    select new_id, unnest(p_attendee_ids) on conflict do nothing;
    return query select public.overlap_event_snapshot(new_id);
end;
$$;

create or replace function public.update_calendar_event(
    p_event_id integer, p_actor_id bigint, p_name text, p_description text,
    p_starts_at timestamptz, p_ends_at timestamptz)
returns table(event_data jsonb) language plpgsql security invoker set search_path = ''
as $$
declare
    locked_event public.events;
begin
    locked_event := public.overlap_lock_event(p_event_id);
    if locked_event.author_id <> p_actor_id or not exists(
        select 1 from public.calendar_memberships where calendar_id = locked_event.calendar_id and user_id = p_actor_id
    ) then raise exception 'Only the author can edit this event'; end if;
    if p_name is null or btrim(p_name) = '' then raise exception 'Event name is required'; end if;
    update public.events set name = btrim(p_name), description = coalesce(p_description, ''),
                             starts_at = p_starts_at, ends_at = p_ends_at
    where id = p_event_id;
    if not found then raise exception 'Event update was not permitted'; end if;
    return query select public.overlap_event_snapshot(p_event_id);
end;
$$;

create or replace function public.set_calendar_event_attendance(
    p_event_id integer, p_user_id bigint, p_attending boolean)
returns table(event_data jsonb) language plpgsql security invoker set search_path = ''
as $$
declare
    locked_event public.events;
begin
    locked_event := public.overlap_lock_event(p_event_id);
    if not exists(select 1 from public.calendar_memberships
                  where calendar_id = locked_event.calendar_id and user_id = p_user_id) then
        raise exception 'Only calendar members can attend';
    end if;
    if p_attending is null then raise exception 'Attendance is required'; end if;
    if p_attending then
        insert into public.event_attendees(event_id, user_id) values(p_event_id, p_user_id) on conflict do nothing;
    else
        if locked_event.author_id = p_user_id then raise exception 'An owner must cancel the event'; end if;
        delete from public.event_attendees where event_id = p_event_id and user_id = p_user_id;
    end if;
    if exists(select 1 from public.event_attendees where event_id = p_event_id and user_id = p_user_id)
       is distinct from p_attending then raise exception 'Attendance change was not permitted'; end if;
    return query select public.overlap_event_snapshot(p_event_id);
end;
$$;

create or replace function public.cancel_calendar_event(p_event_id integer, p_actor_id bigint)
returns table(event_data jsonb) language plpgsql security invoker set search_path = ''
as $$
declare
    locked_event public.events;
begin
    locked_event := public.overlap_lock_event(p_event_id);
    if locked_event.author_id <> p_actor_id or not exists(
        select 1 from public.calendar_memberships where calendar_id = locked_event.calendar_id and user_id = p_actor_id
    ) then raise exception 'Only the author can cancel this event'; end if;
    -- Capture the committed attendee set while the event lock excludes joins/leaves.
    return query select public.overlap_event_snapshot(p_event_id);
    delete from public.events where id = p_event_id;
    if not found then raise exception 'Event cancellation was not permitted'; end if;
end;
$$;

create or replace function public.leave_calendar_with_events(p_calendar_id integer, p_user_id bigint)
returns table(event_data jsonb) language plpgsql security invoker set search_path = ''
as $$
begin
    perform pg_catalog.pg_advisory_xact_lock(207, p_calendar_id);
    if not exists(select 1 from public.calendar_memberships
                  where calendar_id = p_calendar_id and user_id = p_user_id) then return; end if;
    return query select public.overlap_event_snapshot(event.id)
                 from public.events event where event.calendar_id = p_calendar_id and event.author_id = p_user_id;
    perform public.leave_shared_calendar(p_calendar_id, p_user_id);
    if exists(select 1 from public.calendar_memberships
              where calendar_id = p_calendar_id and user_id = p_user_id) then
        raise exception 'Calendar departure was not confirmed';
    end if;
end;
$$;

revoke all on function public.overlap_event_snapshot(integer) from public;
revoke all on function public.overlap_lock_event(integer) from public;
revoke all on function public.create_calendar_event(integer,bigint,text,text,timestamptz,timestamptz,bigint[]) from public;
revoke all on function public.update_calendar_event(integer,bigint,text,text,timestamptz,timestamptz) from public;
revoke all on function public.set_calendar_event_attendance(integer,bigint,boolean) from public;
revoke all on function public.cancel_calendar_event(integer,bigint) from public;
revoke all on function public.leave_calendar_with_events(integer,bigint) from public;
grant execute on function public.overlap_event_snapshot(integer) to anon, authenticated;
grant execute on function public.overlap_lock_event(integer) to anon, authenticated;
grant execute on function public.create_calendar_event(integer,bigint,text,text,timestamptz,timestamptz,bigint[])
    to anon, authenticated;
grant execute on function public.update_calendar_event(integer,bigint,text,text,timestamptz,timestamptz)
    to anon, authenticated;
grant execute on function public.set_calendar_event_attendance(integer,bigint,boolean) to anon, authenticated;
grant execute on function public.cancel_calendar_event(integer,bigint) to anon, authenticated;
grant execute on function public.leave_calendar_with_events(integer,bigint) to anon, authenticated;

notify pgrst, 'reload schema';
commit;
