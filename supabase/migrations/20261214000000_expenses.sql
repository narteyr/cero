create table public.expenses (
    id uuid primary key,
    group_id uuid not null references public.groups (id) on delete cascade,
    description text not null check (length(trim(description)) > 0),
    amount_cents bigint not null check (amount_cents > 0),
    paid_by uuid not null references public.users (id),
    is_settlement boolean not null default false,
    created_by uuid not null default public.current_user_id() references public.users (id),
    created_at bigint not null,
    updated_at bigint not null,
    is_deleted boolean not null default false,
    server_updated_at timestamptz not null default now()
);

create index expenses_group_id_idx on public.expenses (group_id);
create index expenses_server_updated_at_idx on public.expenses (server_updated_at);


create table public.expense_shares (
    expense_id uuid not null references public.expenses (id) on delete cascade,
    user_id uuid not null references public.users (id),
    amount_cents bigint not null check (amount_cents >= 0),
    updated_at bigint not null,
    is_deleted boolean not null default false,
    server_updated_at timestamptz not null default now(),
    primary key (expense_id, user_id)
);

create index expense_shares_user_id_idx on public.expense_shares (user_id);
create index expense_shares_server_updated_at_idx on public.expense_shares (server_updated_at);


create trigger expenses_touch_server_updated_at
before insert or update on public.expenses
for each row execute function public.touch_server_updated_at();

create trigger expense_shares_touch_server_updated_at
before insert or update on public.expense_shares
for each row execute function public.touch_server_updated_at();


create or replace function public.guard_expense_update()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.updated_at < old.updated_at then
        return old;
    end if;
    new.id = old.id;
    new.group_id = old.group_id;
    new.created_by = old.created_by;
    new.created_at = old.created_at;
    return new;
end;
$$;

create trigger expenses_guard_update
before update on public.expenses
for each row execute function public.guard_expense_update();


create or replace function public.guard_expense_share_update()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.updated_at < old.updated_at then
        return old;
    end if;
    new.expense_id = old.expense_id;
    new.user_id = old.user_id;
    return new;
end;
$$;

create trigger expense_shares_guard_update
before update on public.expense_shares
for each row execute function public.guard_expense_share_update();


create or replace function public.is_user_in_group(target_group uuid, target_user uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1 from public.group_members
        where group_id = target_group
          and user_id = target_user
          and not is_deleted
    );
$$;

create or replace function public.expense_group_id(target_expense uuid)
returns uuid
language sql
stable
security definer
set search_path = ''
as $$
    select group_id from public.expenses where id = target_expense;
$$;

revoke execute on function public.is_user_in_group(uuid, uuid) from public, anon;
revoke execute on function public.expense_group_id(uuid) from public, anon;
grant execute on function public.is_user_in_group(uuid, uuid) to authenticated;
grant execute on function public.expense_group_id(uuid) to authenticated;


alter table public.expenses enable row level security;
alter table public.expense_shares enable row level security;

revoke all on public.expenses from anon, authenticated;
revoke all on public.expense_shares from anon, authenticated;

grant select on public.expenses to authenticated;
grant insert (id, group_id, description, amount_cents, paid_by, is_settlement, created_at, updated_at, is_deleted) on public.expenses to authenticated;
grant update (id, group_id, description, amount_cents, paid_by, is_settlement, created_at, updated_at, is_deleted) on public.expenses to authenticated;

grant select on public.expense_shares to authenticated;
grant insert (expense_id, user_id, amount_cents, updated_at, is_deleted) on public.expense_shares to authenticated;
grant update (expense_id, user_id, amount_cents, updated_at, is_deleted) on public.expense_shares to authenticated;


create policy "members can read expenses of their groups"
on public.expenses for select
to authenticated
using (public.is_group_member(group_id));

create policy "members can add expenses paid by a member"
on public.expenses for insert
to authenticated
with check (
    created_by = public.current_user_id()
    and public.is_group_member(group_id)
    and public.is_user_in_group(group_id, paid_by)
);

create policy "members can update expenses of their groups"
on public.expenses for update
to authenticated
using (public.is_group_member(group_id))
with check (public.is_group_member(group_id) and public.is_user_in_group(group_id, paid_by));


create policy "members can read shares of their groups"
on public.expense_shares for select
to authenticated
using (public.is_group_member(public.expense_group_id(expense_id)));

create policy "members can add shares for members"
on public.expense_shares for insert
to authenticated
with check (
    public.is_group_member(public.expense_group_id(expense_id))
    and public.is_user_in_group(public.expense_group_id(expense_id), user_id)
);

create policy "members can update shares of their groups"
on public.expense_shares for update
to authenticated
using (public.is_group_member(public.expense_group_id(expense_id)))
with check (
    public.is_group_member(public.expense_group_id(expense_id))
    and public.is_user_in_group(public.expense_group_id(expense_id), user_id)
);
