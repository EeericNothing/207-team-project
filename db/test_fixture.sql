-- Disposable CI database only. Forces a failure AFTER an event has been inserted.
create function public.reject_fixture_attendee() returns trigger
language plpgsql as $$
begin
    if exists(select 1 from public.users where id = new.user_id and username = 'reject-attendee') then
        raise exception 'Intentional fixture attendance failure';
    end if;
    return new;
end;
$$;
create trigger reject_fixture_attendee before insert on public.event_attendees
    for each row execute function public.reject_fixture_attendee();
