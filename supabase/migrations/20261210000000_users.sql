create table public.users (
    id uuid primary key,
    auth_id uuid not null unique references auth.users (id) on delete cascade,
    user_name text not null check (length(trim(user_name)) > 0),
    updated_at bigint not null,
    is_deleted boolean not null default false,
    server_updated_at timestamptz not null default now()
);

create unique index users_user_name_lower_key on public.users (lower(user_name));


create or replace function public.touch_server_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.server_updated_at = now();
    return new;
end;
$$;

create trigger users_touch_server_updated_at
before insert or update on public.users
for each row execute function public.touch_server_updated_at();


create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.users (id, auth_id, user_name, updated_at)
    values (
        (new.raw_user_meta_data ->> 'app_user_id')::uuid,
        new.id,
        trim(new.raw_user_meta_data ->> 'user_name'),
        (extract(epoch from now()) * 1000)::bigint
    );
    return new;
end;
$$;

revoke execute on function public.handle_new_user() from public, anon, authenticated;

create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();


create or replace function public.current_user_id()
returns uuid
language sql
stable
security definer
set search_path = ''
as $$
    select id from public.users where auth_id = (select auth.uid());
$$;


alter table public.users enable row level security;

revoke all on public.users from anon, authenticated;

grant select (id, user_name, updated_at, is_deleted, server_updated_at)
    on public.users to authenticated;

grant update (user_name, updated_at, is_deleted)
    on public.users to authenticated;

create policy "authenticated users can read users"
on public.users for select
to authenticated
using (true);

create policy "users can update their own row"
on public.users for update
to authenticated
using (id = public.current_user_id())
with check (id = public.current_user_id());


create or replace function public.find_user_by_username(name text)
returns table (id uuid, user_name text, updated_at bigint, is_deleted boolean)
language sql
stable
security definer
set search_path = ''
as $$
    select u.id, u.user_name, u.updated_at, u.is_deleted
    from public.users u
    where lower(u.user_name) = lower(trim(name))
      and not u.is_deleted
    limit 1;
$$;

revoke execute on function public.find_user_by_username(text) from public, anon;
grant execute on function public.find_user_by_username(text) to authenticated;


create or replace function public.is_user_name_taken(name text)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1 from public.users where lower(user_name) = lower(trim(name))
    );
$$;

grant execute on function public.is_user_name_taken(text) to anon, authenticated;
