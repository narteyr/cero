alter table public.groups
    add column currency text not null default 'USD' check (currency ~ '^[A-Z]{3}$');

alter table public.expenses
    add column original_currency text not null default 'USD' check (original_currency ~ '^[A-Z]{3}$'),
    add column original_amount_cents bigint,
    add column exchange_rate double precision not null default 1 check (exchange_rate > 0);

update public.expenses set original_amount_cents = amount_cents where original_amount_cents is null;

alter table public.expenses
    alter column original_amount_cents set not null,
    add constraint expenses_original_amount_positive check (original_amount_cents > 0);

update public.expenses e
set original_currency = g.currency
from public.groups g
where g.id = e.group_id;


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
    new.currency = old.currency;
    return new;
end;
$$;


grant insert (currency) on public.groups to authenticated;
grant update (currency) on public.groups to authenticated;

grant insert (original_currency, original_amount_cents, exchange_rate) on public.expenses to authenticated;
grant update (original_currency, original_amount_cents, exchange_rate) on public.expenses to authenticated;
