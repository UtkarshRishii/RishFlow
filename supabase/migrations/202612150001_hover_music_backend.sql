-- =============================================================================
-- Hover Music (com.ogrishi.hovermusic) — Complete Supabase Backend Schema
-- Project Ref: sdawgpshvjneofodcwxn
--
-- Includes:
--   1. Core releases, download telemetry, billing, & admin audit tables
--   2. Clerk-linked User Profiles & Android Device registry
--   3. Supabase Storage bucket (`avatars`) for user profile pictures
--   4. Real-time Listen Together room chat (`listen_together_messages`)
--   5. Live In-App Admin Broadcasting (`app_broadcasts` + `broadcast_dismissals`)
--   6. Safe SECURITY DEFINER RPCs & Realtime publication bindings
-- =============================================================================

create extension if not exists pgcrypto;

-- -----------------------------------------------------------------------------
-- 1. App Releases, Download Events, Subscriptions, Billing, Admin Audit
-- -----------------------------------------------------------------------------
create table if not exists public.app_releases (
  id uuid primary key default gen_random_uuid(),
  status text not null default 'draft' check (status in ('draft', 'published', 'retired')),
  channel text not null default 'stable' check (channel in ('stable', 'beta')),
  package_name text not null default 'com.ogrishi.hovermusic' check (package_name = 'com.ogrishi.hovermusic'),
  version_name text not null,
  version_code integer not null check (version_code > 0),
  minimum_sdk integer not null default 26 check (minimum_sdk >= 26),
  file_size_bytes bigint not null check (file_size_bytes > 0),
  sha256 text not null check (sha256 ~ '^[a-f0-9]{64}$'),
  asset_path text not null,
  changelog jsonb not null default '[]'::jsonb check (jsonb_typeof(changelog) = 'array'),
  created_at timestamptz not null default now(),
  published_at timestamptz,
  unique (channel, version_code)
);
create index if not exists app_releases_published_idx
  on public.app_releases (channel, version_code desc)
  where status = 'published';

create table if not exists public.download_events (
  id bigint generated always as identity primary key,
  release_id uuid not null references public.app_releases(id) on delete restrict,
  channel text not null check (channel in ('stable', 'beta')),
  source text not null check (source in ('website_or_app')),
  device_id text,
  user_id text,
  created_at timestamptz not null default now()
);
-- Idempotent column upgrades if download_events was already created from the starter schema:
alter table public.download_events add column if not exists device_id text;
alter table public.download_events add column if not exists user_id text;

create index if not exists download_events_created_idx on public.download_events (created_at desc);
create index if not exists download_events_release_idx on public.download_events (release_id, created_at desc);
create unique index if not exists download_events_unique_device_release_idx
  on public.download_events (release_id, device_id)
  where device_id is not null;

-- Clerk user IDs are the stable identity key.
create table if not exists public.user_subscriptions (
  user_id text primary key,
  plan text not null default 'free' check (plan in ('free', 'premium')),
  status text not null default 'inactive' check (status in ('inactive', 'trialing', 'active', 'past_due', 'canceled', 'expired')),
  source text not null default 'none' check (source in ('none', 'google_play', 'manual')),
  current_period_end timestamptz,
  updated_at timestamptz not null default now()
);

create table if not exists public.billing_events (
  id bigint generated always as identity primary key,
  provider text not null check (provider in ('google_play')),
  provider_event_id text not null,
  payload_sha256 text not null check (payload_sha256 ~ '^[a-f0-9]{64}$'),
  processed_at timestamptz,
  created_at timestamptz not null default now(),
  unique (provider, provider_event_id)
);

create table if not exists public.admin_audit_events (
  id bigint generated always as identity primary key,
  actor text not null,
  action text not null,
  subject text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

alter table public.app_releases enable row level security;
alter table public.download_events enable row level security;
alter table public.user_subscriptions enable row level security;
alter table public.billing_events enable row level security;
alter table public.admin_audit_events enable row level security;

revoke all on public.app_releases, public.download_events, public.user_subscriptions, public.billing_events, public.admin_audit_events from anon, authenticated;

-- Seed current Android release row cleanly if absent so first install telemetry links properly
insert into public.app_releases (
  status, channel, package_name, version_name, version_code, minimum_sdk,
  file_size_bytes, sha256, asset_path, changelog, published_at
)
values (
  'published', 'stable', 'com.ogrishi.hovermusic', '1.4.11', 172, 26,
  67108864, repeat('0', 64), 'releases/stable/HoverMusic-1.4.11.apk',
  '["Hover Music branding & Liquid Glass UI", "Clerk Gmail OTP & Google Sign-In", "Supabase Profiles, Chat & Live Broadcasts"]'::jsonb,
  now()
)
on conflict (channel, version_code) do nothing;

-- -----------------------------------------------------------------------------
-- 2. Clerk-Linked User Profiles & Registered Android Devices
-- -----------------------------------------------------------------------------
create table if not exists public.user_profiles (
  user_id text primary key,
  username text not null,
  username_lower text generated always as (lower(username)) stored,
  display_name text not null default '',
  email text not null default '',
  avatar_url text not null default '',
  auth_provider text not null default 'email',
  app_version_name text not null default '',
  app_version_code integer not null default 0,
  last_seen_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists user_profiles_username_lower_idx on public.user_profiles (username_lower);
create index if not exists user_profiles_last_seen_idx on public.user_profiles (last_seen_at desc);

create table if not exists public.user_devices (
  id uuid primary key default gen_random_uuid(),
  user_id text not null references public.user_profiles(user_id) on delete cascade,
  device_id text not null,
  device_name text not null default 'Android Device',
  manufacturer text not null default '',
  brand text not null default '',
  model text not null default '',
  android_version text not null default '',
  sdk_int integer not null default 0,
  app_version_name text not null default '',
  app_version_code integer not null default 0,
  is_active boolean not null default true,
  last_seen_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  unique (user_id, device_id)
);
create index if not exists user_devices_user_last_seen_idx on public.user_devices (user_id, last_seen_at desc);

alter table public.user_profiles enable row level security;
alter table public.user_devices enable row level security;

-- Lock down raw table scans; all client writes/reads go through scoped RPCs below (and service_role on web admin)
revoke all on public.user_profiles, public.user_devices from anon, authenticated;

-- -----------------------------------------------------------------------------
-- 3. Profile Picture Storage (`avatars` bucket)
-- -----------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'avatars',
  'avatars',
  true,
  5242880,
  array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update
  set public = true,
      file_size_limit = 5242880,
      allowed_mime_types = array['image/jpeg', 'image/png', 'image/webp'];

drop policy if exists "Public avatar read" on storage.objects;
create policy "Public avatar read"
  on storage.objects for select
  to anon, authenticated
  using (bucket_id = 'avatars');

drop policy if exists "Hover app avatar upload" on storage.objects;
create policy "Hover app avatar upload"
  on storage.objects for insert
  to anon, authenticated
  with check (bucket_id = 'avatars' and name ~ '^[A-Za-z0-9_-]{4,128}\.(jpg|jpeg|png|webp)$');

drop policy if exists "Hover app avatar update" on storage.objects;
create policy "Hover app avatar update"
  on storage.objects for update
  to anon, authenticated
  using (bucket_id = 'avatars' and name ~ '^[A-Za-z0-9_-]{4,128}\.(jpg|jpeg|png|webp)$')
  with check (bucket_id = 'avatars' and name ~ '^[A-Za-z0-9_-]{4,128}\.(jpg|jpeg|png|webp)$');

-- -----------------------------------------------------------------------------
-- 4. Listen Together Real-Time Chat Messages
-- -----------------------------------------------------------------------------
create table if not exists public.listen_together_messages (
  id uuid primary key default gen_random_uuid(),
  client_msg_id text not null default '',
  room_code text not null check (char_length(room_code) between 2 and 32),
  user_id text not null check (char_length(user_id) between 1 and 128),
  username text not null check (char_length(username) between 1 and 64),
  avatar_url text not null default '',
  message text not null check (char_length(message) between 1 and 1000),
  reply_to_username text,
  reply_to_message text,
  created_at timestamptz not null default now()
);
create index if not exists listen_together_messages_room_idx
  on public.listen_together_messages (room_code, created_at asc);

alter table public.listen_together_messages enable row level security;
alter table public.listen_together_messages replica identity full;

-- Allow active Listen Together participants to receive Realtime INSERT events & fetch room history
drop policy if exists "Room chat select" on public.listen_together_messages;
create policy "Room chat select"
  on public.listen_together_messages for select
  to anon, authenticated
  using (true);

drop policy if exists "Room chat insert" on public.listen_together_messages;
create policy "Room chat insert"
  on public.listen_together_messages for insert
  to anon, authenticated
  with check (
    char_length(trim(room_code)) >= 2
    and char_length(trim(message)) between 1 and 1000
    and char_length(trim(username)) >= 1
  );

grant select, insert on public.listen_together_messages to anon, authenticated;

-- -----------------------------------------------------------------------------
-- 5. Live In-App Admin Broadcasts
-- -----------------------------------------------------------------------------
create table if not exists public.app_broadcasts (
  id uuid primary key default gen_random_uuid(),
  title text not null check (char_length(title) between 1 and 140),
  message text not null check (char_length(message) between 1 and 2000),
  kind text not null default 'announcement' check (kind in ('announcement', 'update', 'feature', 'alert', 'event')),
  action_label text,
  action_url text,
  image_url text,
  is_active boolean not null default true,
  min_version_code integer not null default 0,
  max_version_code integer,
  created_by text not null default 'OG RISHI',
  created_at timestamptz not null default now(),
  expires_at timestamptz
);
create index if not exists app_broadcasts_active_idx
  on public.app_broadcasts (is_active, created_at desc)
  where is_active = true;

create table if not exists public.broadcast_dismissals (
  id bigint generated always as identity primary key,
  broadcast_id uuid not null references public.app_broadcasts(id) on delete cascade,
  device_id text not null,
  user_id text,
  dismissed_at timestamptz not null default now(),
  unique (broadcast_id, device_id)
);

alter table public.app_broadcasts enable row level security;
alter table public.app_broadcasts replica identity full;
alter table public.broadcast_dismissals enable row level security;

-- Only active non-expired broadcasts are readable by clients & Realtime subscribers
drop policy if exists "Active broadcasts read" on public.app_broadcasts;
create policy "Active broadcasts read"
  on public.app_broadcasts for select
  to anon, authenticated
  using (is_active = true and (expires_at is null or expires_at > now()));

grant select on public.app_broadcasts to anon, authenticated;
revoke all on public.broadcast_dismissals from anon, authenticated;

-- Enable Supabase Realtime publications safely (idempotent)
do $$
begin
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime'
      and schemaname = 'public'
      and tablename = 'listen_together_messages'
  ) then
    alter publication supabase_realtime add table public.listen_together_messages;
  end if;

  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime'
      and schemaname = 'public'
      and tablename = 'app_broadcasts'
  ) then
    alter publication supabase_realtime add table public.app_broadcasts;
  end if;
end $$;

-- -----------------------------------------------------------------------------
-- 6. Safe SECURITY DEFINER RPC Functions for Android App
-- -----------------------------------------------------------------------------

-- Sync authenticated Clerk user profile + current Android device metadata
create or replace function public.upsert_hover_user_and_device(
  p_user_id text,
  p_username text,
  p_display_name text default '',
  p_email text default '',
  p_avatar_url text default '',
  p_auth_provider text default 'email',
  p_device_id text default '',
  p_device_name text default 'Android Device',
  p_manufacturer text default '',
  p_brand text default '',
  p_model text default '',
  p_android_version text default '',
  p_sdk_int integer default 0,
  p_app_version_name text default '',
  p_app_version_code integer default 0
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_saved_avatar text;
begin
  if coalesce(trim(p_user_id), '') = '' or coalesce(trim(p_username), '') = '' then
    raise exception 'user_id and username are required';
  end if;

  insert into public.user_profiles (
    user_id, username, display_name, email, avatar_url, auth_provider,
    app_version_name, app_version_code, last_seen_at, updated_at
  )
  values (
    trim(p_user_id),
    trim(p_username),
    coalesce(nullif(trim(p_display_name), ''), trim(p_username)),
    coalesce(trim(p_email), ''),
    coalesce(trim(p_avatar_url), ''),
    coalesce(nullif(trim(p_auth_provider), ''), 'email'),
    coalesce(trim(p_app_version_name), ''),
    greatest(coalesce(p_app_version_code, 0), 0),
    now(),
    now()
  )
  on conflict (user_id) do update set
    username = excluded.username,
    display_name = excluded.display_name,
    email = case when excluded.email <> '' then excluded.email else public.user_profiles.email end,
    -- Keep custom Supabase-uploaded avatar unless caller sends a custom Supabase Storage URL or existing avatar was blank
    avatar_url = case
      when public.user_profiles.avatar_url like '%/storage/v1/object/public/avatars/%'
           and excluded.avatar_url not like '%/storage/v1/object/public/avatars/%'
        then public.user_profiles.avatar_url
      when excluded.avatar_url <> '' then excluded.avatar_url
      else public.user_profiles.avatar_url
    end,
    auth_provider = excluded.auth_provider,
    app_version_name = excluded.app_version_name,
    app_version_code = excluded.app_version_code,
    last_seen_at = now(),
    updated_at = now()
  returning avatar_url into v_saved_avatar;

  if coalesce(trim(p_device_id), '') <> '' then
    insert into public.user_devices (
      user_id, device_id, device_name, manufacturer, brand, model,
      android_version, sdk_int, app_version_name, app_version_code,
      is_active, last_seen_at
    )
    values (
      trim(p_user_id),
      trim(p_device_id),
      coalesce(nullif(trim(p_device_name), ''), 'Android Device'),
      coalesce(trim(p_manufacturer), ''),
      coalesce(trim(p_brand), ''),
      coalesce(trim(p_model), ''),
      coalesce(trim(p_android_version), ''),
      greatest(coalesce(p_sdk_int, 0), 0),
      coalesce(trim(p_app_version_name), ''),
      greatest(coalesce(p_app_version_code, 0), 0),
      true,
      now()
    )
    on conflict (user_id, device_id) do update set
      device_name = excluded.device_name,
      manufacturer = excluded.manufacturer,
      brand = excluded.brand,
      model = excluded.model,
      android_version = excluded.android_version,
      sdk_int = excluded.sdk_int,
      app_version_name = excluded.app_version_name,
      app_version_code = excluded.app_version_code,
      is_active = true,
      last_seen_at = now();
  end if;

  return jsonb_build_object(
    'user_id', trim(p_user_id),
    'username', trim(p_username),
    'avatar_url', coalesce(v_saved_avatar, '')
  );
end;
$$;

-- Update user avatar URL explicitly after uploading photo to `avatars` storage bucket
create or replace function public.update_hover_avatar_url(
  p_user_id text,
  p_avatar_url text
)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
  v_url text := trim(coalesce(p_avatar_url, ''));
begin
  if coalesce(trim(p_user_id), '') = '' or v_url = '' then
    raise exception 'user_id and avatar_url are required';
  end if;

  update public.user_profiles
     set avatar_url = v_url,
         updated_at = now()
   where user_id = trim(p_user_id);

  return v_url;
end;
$$;

-- Fetch registered devices for a specific user (for ProfileScreen "Connected Devices")
create or replace function public.get_user_devices(p_user_id text)
returns table (
  id uuid,
  device_id text,
  device_name text,
  manufacturer text,
  brand text,
  model text,
  android_version text,
  sdk_int integer,
  app_version_name text,
  app_version_code integer,
  last_seen_at timestamptz
)
language sql
security definer
set search_path = public
as $$
  select
    d.id, d.device_id, d.device_name, d.manufacturer, d.brand, d.model,
    d.android_version, d.sdk_int, d.app_version_name, d.app_version_code,
    d.last_seen_at
  from public.user_devices d
  where d.user_id = trim(p_user_id)
    and d.is_active = true
  order by d.last_seen_at desc
  limit 20;
$$;

-- Record app download / install event once per (release, device_id) and return live public totals
create or replace function public.record_app_download(
  p_channel text default 'stable',
  p_version_code integer default 172,
  p_version_name text default '1.4.11',
  p_device_id text default null,
  p_user_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_channel text := case when p_channel = 'beta' then 'beta' else 'stable' end;
  v_release_id uuid;
  v_total bigint;
  v_users bigint;
begin
  select r.id into v_release_id
  from public.app_releases r
  where r.channel = v_channel and r.version_code = p_version_code
  limit 1;

  if v_release_id is null then
    insert into public.app_releases (
      status, channel, package_name, version_name, version_code, minimum_sdk,
      file_size_bytes, sha256, asset_path, published_at
    )
    values (
      'published', v_channel, 'com.ogrishi.hovermusic',
      coalesce(nullif(trim(p_version_name), ''), '1.4.11'),
      greatest(coalesce(p_version_code, 172), 1),
      26, 67108864, repeat('0', 64),
      'releases/' || v_channel || '/HoverMusic-' || coalesce(nullif(trim(p_version_name), ''), '1.4.11') || '.apk',
      now()
    )
    on conflict (channel, version_code) do update
      set version_name = excluded.version_name
    returning id into v_release_id;
  end if;

  if coalesce(trim(p_device_id), '') <> '' then
    insert into public.download_events (release_id, channel, source, device_id, user_id)
    values (v_release_id, v_channel, 'website_or_app', trim(p_device_id), nullif(trim(p_user_id), ''))
    on conflict (release_id, device_id) where device_id is not null do nothing;
  else
    insert into public.download_events (release_id, channel, source, user_id)
    values (v_release_id, v_channel, 'website_or_app', nullif(trim(p_user_id), ''));
  end if;

  select count(*) into v_total from public.download_events;
  select count(*) into v_users from public.user_profiles;

  return jsonb_build_object(
    'release_id', v_release_id,
    'total_downloads', coalesce(v_total, 0),
    'total_users', coalesce(v_users, 0)
  );
end;
$$;

-- Read public download & community user statistics without exposing PII rows
create or replace function public.get_public_download_stats()
returns jsonb
language sql
security definer
set search_path = public
as $$
  select jsonb_build_object(
    'total_downloads', (select count(*) from public.download_events),
    'stable_downloads', (select count(*) from public.download_events where channel = 'stable'),
    'total_users', (select count(*) from public.user_profiles),
    'active_devices', (select count(*) from public.user_devices where is_active = true),
    'latest_version', (
      select version_name from public.app_releases
      where status = 'published'
      order by version_code desc
      limit 1
    )
  );
$$;

-- Record broadcast dismissal on server for analytics/sync
create or replace function public.dismiss_app_broadcast(
  p_broadcast_id uuid,
  p_device_id text,
  p_user_id text default null
)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  if p_broadcast_id is null or coalesce(trim(p_device_id), '') = '' then
    return;
  end if;

  insert into public.broadcast_dismissals (broadcast_id, device_id, user_id)
  values (p_broadcast_id, trim(p_device_id), nullif(trim(p_user_id), ''))
  on conflict (broadcast_id, device_id) do nothing;
end;
$$;

-- Grant execute rights to mobile client roles
grant execute on function public.upsert_hover_user_and_device(
  text, text, text, text, text, text, text, text, text, text, text, text, integer, text, integer
) to anon, authenticated;
grant execute on function public.update_hover_avatar_url(text, text) to anon, authenticated;
grant execute on function public.get_user_devices(text) to anon, authenticated;
grant execute on function public.record_app_download(text, integer, text, text, text) to anon, authenticated;
grant execute on function public.get_public_download_stats() to anon, authenticated;
grant execute on function public.dismiss_app_broadcast(uuid, text, text) to anon, authenticated;
