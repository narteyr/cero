alter table public.users alter column auth_id drop not null;

alter table public.users drop constraint users_auth_id_fkey;

alter table public.users
    add constraint users_auth_id_fkey
    foreign key (auth_id) references auth.users (id) on delete set null;


create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    me uuid := public.current_user_id();
    now_ms bigint := (extract(epoch from now()) * 1000)::bigint;
begin
    if me is null then
        raise exception 'not_signed_in' using errcode = '28000';
    end if;

    if exists (
        select 1
        from (
            select e.group_id, s.amount_cents as cents
            from public.expense_shares s
            join public.expenses e on e.id = s.expense_id
            where e.paid_by = me and s.user_id <> me
              and not e.is_deleted and not s.is_deleted
            union all
            select e.group_id, -s.amount_cents
            from public.expense_shares s
            join public.expenses e on e.id = s.expense_id
            where s.user_id = me and e.paid_by <> me
              and not e.is_deleted and not s.is_deleted
        ) balances
        group by group_id
        having sum(cents) <> 0
    ) then
        raise exception 'unsettled_balances' using errcode = 'P0001';
    end if;

    delete from public.payment_handles where user_id = me;

    update public.group_members
    set is_deleted = true, updated_at = now_ms
    where user_id = me and not is_deleted;

    update public.users
    set user_name = 'Deleted user ' || left(replace(id::text, '-', ''), 8),
        avatar = null,
        is_deleted = true,
        updated_at = now_ms
    where id = me;

    delete from auth.users where id = (select auth.uid());
end;
$$;

revoke execute on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
