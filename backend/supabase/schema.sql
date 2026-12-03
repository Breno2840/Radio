-- Radio: private station catalogue
-- Run this in the Supabase SQL Editor.
-- The Cloudflare Worker uses the service-role key server-side only.

create table if not exists public.stations (
    id text primary key,
    name text not null,
    description text,
    cover_url text,
    stream_url text not null,
    category text not null default 'Geral',
    sort_order integer not null default 0,
    enabled boolean not null default true,
    updated_at timestamptz not null default now(),
    constraint stations_stream_https check (stream_url like 'https://%')
);

alter table public.stations enable row level security;

-- No direct reads/writes from anon or authenticated app clients.
revoke all on table public.stations from anon, authenticated;
grant all on table public.stations to service_role;

create index if not exists stations_enabled_sort_idx
    on public.stations (enabled, sort_order);

-- Add the initial ten test stations manually in the Supabase dashboard.
-- Keep stream_url values private in the database; the Worker returns them
-- only to app clients that call the API. They are still extractable from
-- the device/network because direct playback requires the app to receive them.
