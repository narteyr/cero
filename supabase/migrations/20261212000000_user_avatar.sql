alter table public.users
    add column avatar text check (avatar is null or avatar ~ '^[A-Za-z]{1,32}$');

grant select (avatar), update (avatar) on public.users to authenticated;


create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.users (id, auth_id, user_name, avatar, updated_at)
    values (
        (new.raw_user_meta_data ->> 'app_user_id')::uuid,
        new.id,
        trim(new.raw_user_meta_data ->> 'user_name'),
        nullif(trim(new.raw_user_meta_data ->> 'avatar'), ''),
        (extract(epoch from now()) * 1000)::bigint
    );
    return new;
end;
$$;

revoke execute on function public.handle_new_user() from public, anon, authenticated;


drop function if exists public.find_user_by_username(text);

create function public.find_user_by_username(name text)
returns table (id uuid, user_name text, avatar text, updated_at bigint, is_deleted boolean)
language sql
stable
security definer
set search_path = ''
as $$
    select u.id, u.user_name, u.avatar, u.updated_at, u.is_deleted
    from public.users u
    where lower(u.user_name) = lower(trim(name))
      and not u.is_deleted
    limit 1;
$$;

revoke execute on function public.find_user_by_username(text) from public, anon;
grant execute on function public.find_user_by_username(text) to authenticated;


drop function if exists public.get_my_user();

create function public.get_my_user()
returns table (id uuid, user_name text, avatar text, updated_at bigint, is_deleted boolean)
language sql
stable
security definer
set search_path = ''
as $$
    select u.id, u.user_name, u.avatar, u.updated_at, u.is_deleted
    from public.users u
    where u.auth_id = (select auth.uid());
$$;

revoke execute on function public.get_my_user() from public, anon;
grant execute on function public.get_my_user() to authenticated;
