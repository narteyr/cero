alter table public.users drop constraint if exists users_avatar_check;

alter table public.users
    add constraint users_avatar_check
    check (avatar is null or avatar ~ '^[A-Za-z]{1,32}(\.[A-Za-z]{1,32})?(\.p[0-9]{1,20})?$');


insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('avatars', 'avatars', false, 1048576, array['image/jpeg'])
on conflict (id) do update
set public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;


create policy "signed in users can view avatars"
on storage.objects for select
to authenticated
using (bucket_id = 'avatars');

create policy "users can upload their own avatar"
on storage.objects for insert
to authenticated
with check (bucket_id = 'avatars' and name = public.current_user_id()::text || '.jpg');

create policy "users can replace their own avatar"
on storage.objects for update
to authenticated
using (bucket_id = 'avatars' and name = public.current_user_id()::text || '.jpg')
with check (bucket_id = 'avatars' and name = public.current_user_id()::text || '.jpg');

create policy "users can remove their own avatar"
on storage.objects for delete
to authenticated
using (bucket_id = 'avatars' and name = public.current_user_id()::text || '.jpg');
