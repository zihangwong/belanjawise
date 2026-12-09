-- BelanjaWise: the table the web app keeps its data files in (see web/README.md, "Keep the data in Supabase").
-- Run this once in Supabase: SQL Editor > New query > paste > Run.

create table if not exists public.belanjawise_files (
  name       text primary key,             -- e.g. users.txt, transactions.txt
  content    text not null default '',     -- the whole file
  updated_at timestamptz not null default now()
);

create or replace function public.belanjawise_touch() returns trigger
language plpgsql set search_path = '' as $$
begin
  new.updated_at = now();
  return new;
end $$;

drop trigger if exists belanjawise_files_touch on public.belanjawise_files;
create trigger belanjawise_files_touch before update on public.belanjawise_files
  for each row execute function public.belanjawise_touch();

-- Row Level Security on with no policies: the public (anon / publishable) key can't read or write it.
-- Only the server's secret key, which bypasses RLS, can.
alter table public.belanjawise_files enable row level security;
revoke all on public.belanjawise_files from anon, authenticated;
grant select, insert, update on public.belanjawise_files to service_role;

-- Make the REST API see the new table straight away.
notify pgrst, 'reload schema';
