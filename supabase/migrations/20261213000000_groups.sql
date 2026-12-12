create table public.groups (
    id uuid primary key,
    name text not null check (length(trim(name)) > 0),
    is_direct boolean not null default false,
    created_by uuid not null default public.current_user_id() references public.users (id),
    updated_at bigint not null,
    is_deleted boolean not null default false,
    server_updated_at timestamptz not null default now()
);

create index groups_server_updated_at_idx on public.groups (server_updated_at);


create table public.group_members (
    group_id uuid not null references public.groups (id) on delete cascade,
    user_id uuid not null references public.users (id) on delete cascade,
    joined_at bigint not null,
    updated_at bigint not null,
    is_deleted boolean not null default false,
    added_by uuid not null default public.current_user_id() references public.users (id),
    server_updated_at timestamptz not null default now(),
    primary key (group_id, user_id)
);

create index group_members_user_id_idx on public.group_members (user_id);
create index group_members_server_updated_at_idx on public.group_members (server_updated_at);


create trigger groups_touch_server_updated_at
before insert or update on public.groups
for each row execute function public.touch_server_updated_at();

create trigger group_members_touch_server_updated_at
before insert or update on public.group_members
for each row execute function public.touch_server_updated_at();


create or replace function public.guard_group_update()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.updated_at < old.updated_at then
        return old;
    end if;
    new.id = old.id;
    new.is_direct = old.is_direct;
    new.created_by = old.created_by;
    return new;
end;
$$;

create trigger groups_guard_update
before update on public.groups
for each row execute function public.guard_group_update();


create or replace function public.guard_group_member_update()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.updated_at < old.updated_at then
        return old;
    end if;
    new.group_id = old.group_id;
    new.user_id = old.user_id;
    new.joined_at = old.joined_at;
    new.added_by = old.added_by;
    return new;
end;
$$;

create trigger group_members_guard_update
before update on public.group_members
for each row execute function public.guard_group_member_update();


create or replace function public.is_group_member(target_group uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1 from public.group_members
        where group_id = target_group
          and user_id = public.current_user_id()
          and not is_deleted
    );
$$;

create or replace function public.is_group_creator(target_group uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1 from public.groups
        where id = target_group
          and created_by = public.current_user_id()
    );
$$;

revoke execute on function public.is_group_member(uuid) from public, anon;
revoke execute on function public.is_group_creator(uuid) from public, anon;
grant execute on function public.is_group_member(uuid) to authenticated;
grant execute on function public.is_group_creator(uuid) to authenticated;


create or replace function public.limit_direct_group_members()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if exists (select 1 from public.groups where id = new.group_id and is_direct)
       and (select count(*) from public.group_members
            where group_id = new.group_id and user_id <> new.user_id) >= 2 then
        raise exception 'a direct group can only have two members';
    end if;
    return new;
end;
$$;

revoke execute on function public.limit_direct_group_members() from public, anon, authenticated;

create trigger group_members_limit_direct
before insert on public.group_members
for each row execute function public.limit_direct_group_members();


alter table public.groups enable row level security;
alter table public.group_members enable row level security;

revoke all on public.groups from anon, authenticated;
revoke all on public.group_members from anon, authenticated;

grant select on public.groups to authenticated;
grant insert (id, name, is_direct, updated_at, is_deleted) on public.groups to authenticated;
grant update (id, name, is_direct, updated_at, is_deleted) on public.groups to authenticated;

grant select on public.group_members to authenticated;
grant insert (group_id, user_id, joined_at, updated_at, is_deleted) on public.group_members to authenticated;
grant update (group_id, user_id, joined_at, updated_at, is_deleted) on public.group_members to authenticated;


create policy "members and creators can read groups"
on public.groups for select
to authenticated
using (public.is_group_member(id) or created_by = public.current_user_id());

create policy "users can create groups as themselves"
on public.groups for insert
to authenticated
with check (created_by = public.current_user_id());

create policy "members can update their groups"
on public.groups for update
to authenticated
using (public.is_group_member(id))
with check (public.is_group_member(id));


create policy "members can read memberships of their groups"
on public.group_members for select
to authenticated
using (user_id = public.current_user_id() or public.is_group_member(group_id));

create policy "members can add people and creators can add themselves"
on public.group_members for insert
to authenticated
with check (
    added_by = public.current_user_id()
    and (
        public.is_group_member(group_id)
        or (user_id = public.current_user_id() and public.is_group_creator(group_id))
    )
);

create policy "members can update memberships of their groups"
on public.group_members for update
to authenticated
using (public.is_group_member(group_id))
with check (public.is_group_member(group_id) or user_id = public.current_user_id());
