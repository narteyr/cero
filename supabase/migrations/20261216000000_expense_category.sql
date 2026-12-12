alter table public.expenses
    add column category text check (
        category in ('Food', 'Travel', 'Home', 'Groceries', 'Transport', 'Fun', 'Bills', 'Shopping', 'General')
    );

grant insert (category) on public.expenses to authenticated;
grant update (category) on public.expenses to authenticated;
