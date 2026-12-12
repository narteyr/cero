create table public.payment_handles (
    user_id uuid not null references public.users (id) on delete cascade,
    method_id text not null check (method_id in ('venmo', 'paypal', 'cashapp', 'revolut', 'wise', 'monzo', 'bunq')),
    handle text not null check (length(trim(handle)) between 1 and 64),
    updated_at bigint not null,
    is_deleted boolean not null default false,
    server_updated_at timestamptz not null default now(),
    primary key (user_id, method_id)
);

create trigger payment_handles_touch_server_updated_at
before insert or update on public.payment_handles
for each row execute function public.touch_server_updated_at();


create or replace function public.guard_payment_handle_update()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.updated_at < old.updated_at then
        return old;
    end if;
    new.user_id = old.user_id;
    new.method_id = old.method_id;
    return new;
end;
$$;

create trigger payment_handles_guard_update
before update on public.payment_handles
for each row execute function public.guard_payment_handle_update();


create or replace function public.shares_group_with(target_user uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1
        from public.group_members mine
        join public.group_members theirs on theirs.group_id = mine.group_id
        where mine.user_id = public.current_user_id()
          and theirs.user_id = target_user
          and not mine.is_deleted
          and not theirs.is_deleted
    );
$$;

revoke execute on function public.shares_group_with(uuid) from public, anon;
grant execute on function public.shares_group_with(uuid) to authenticated;


alter table public.payment_handles enable row level security;

revoke all on public.payment_handles from anon, authenticated;

grant select (user_id, method_id, handle, updated_at, is_deleted, server_updated_at) on public.payment_handles to authenticated;
grant insert (user_id, method_id, handle, updated_at, is_deleted) on public.payment_handles to authenticated;
grant update (user_id, method_id, handle, updated_at, is_deleted) on public.payment_handles to authenticated;

create policy "people read their own handles and those of group mates"
on public.payment_handles for select
to authenticated
using (user_id = public.current_user_id() or public.shares_group_with(user_id));

create policy "people add their own handles"
on public.payment_handles for insert
to authenticated
with check (user_id = public.current_user_id());

create policy "people update their own handles"
on public.payment_handles for update
to authenticated
using (user_id = public.current_user_id())
with check (user_id = public.current_user_id());
