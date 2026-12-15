-- =============================================================================
-- Hover Music (com.ogrishi.hovermusic) — Shared Cloud Playlists & Daily Limit Guard
-- Project Ref: sdawgpshvjneofodcwxn
-- =============================================================================

-- 1. Cloud Shared Playlists for https://hovermusic.space/playlist?shared=<share_id>
create table if not exists public.hover_shared_playlists (
  share_id text primary key,
  title text not null,
  creator_name text not null default 'Hover Listener',
  creator_user_id text,
  tracks jsonb not null default '[]'::jsonb check (jsonb_typeof(tracks) = 'array'),
  created_at timestamptz not null default now()
);

create index if not exists hover_shared_playlists_created_idx
  on public.hover_shared_playlists (created_at desc);

alter table public.hover_shared_playlists enable row level security;
revoke all on public.hover_shared_playlists from anon, authenticated;

create or replace function public.create_shared_playlist(
  p_share_id text,
  p_title text,
  p_creator_name text default 'Hover Listener',
  p_creator_user_id text default null,
  p_tracks jsonb default '[]'::jsonb
)
returns table (share_id text, created_at timestamptz)
language plpgsql
security definer
set search_path = public
as $$
declare
  v_id text := left(regexp_replace(coalesce(nullif(trim(p_share_id), ''), replace(gen_random_uuid()::text, '-', '')), '[^a-zA-Z0-9_-]', '', 'g'), 24);
begin
  if v_id = '' then
    v_id := left(replace(gen_random_uuid()::text, '-', ''), 12);
  end if;

  insert into public.hover_shared_playlists (share_id, title, creator_name, creator_user_id, tracks)
  values (
    v_id,
    coalesce(nullif(trim(p_title), ''), 'Hover Playlist'),
    coalesce(nullif(trim(p_creator_name), ''), 'Hover Listener'),
    nullif(trim(p_creator_user_id), ''),
    coalesce(p_tracks, '[]'::jsonb)
  )
  on conflict (share_id) do update
    set title = excluded.title,
        creator_name = excluded.creator_name,
        tracks = excluded.tracks;

  return query
    select p.share_id, p.created_at
    from public.hover_shared_playlists p
    where p.share_id = v_id;
end;
$$;

create or replace function public.get_shared_playlist(p_share_id text)
returns table (
  share_id text,
  title text,
  creator_name text,
  tracks jsonb,
  created_at timestamptz
)
language sql
security definer
set search_path = public
as $$
  select p.share_id, p.title, p.creator_name, p.tracks, p.created_at
  from public.hover_shared_playlists p
  where p.share_id = trim(p_share_id)
  limit 1;
$$;

revoke all on function public.create_shared_playlist(text, text, text, text, jsonb) from public;
grant execute on function public.create_shared_playlist(text, text, text, text, jsonb) to anon, authenticated;

revoke all on function public.get_shared_playlist(text) from public;
grant execute on function public.get_shared_playlist(text) to anon, authenticated;

-- 2. Server-backed Daily Free Song Quota Guard (prevents local clear-cache bypass)
create table if not exists public.hover_daily_playback (
  user_key text not null,
  day_iso text not null,
  song_ids jsonb not null default '[]'::jsonb check (jsonb_typeof(song_ids) = 'array'),
  updated_at timestamptz not null default now(),
  primary key (user_key, day_iso)
);

alter table public.hover_daily_playback enable row level security;
revoke all on public.hover_daily_playback from anon, authenticated;

create or replace function public.sync_daily_playback(
  p_user_key text,
  p_day_iso text,
  p_song_ids jsonb default '[]'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_existing jsonb;
  v_merged jsonb;
begin
  select song_ids into v_existing
  from public.hover_daily_playback
  where user_key = p_user_key and day_iso = p_day_iso;

  select coalesce(jsonb_agg(distinct val), '[]'::jsonb) into v_merged
  from (
    select jsonb_array_elements_text(coalesce(v_existing, '[]'::jsonb)) as val
    union
    select jsonb_array_elements_text(coalesce(p_song_ids, '[]'::jsonb)) as val
  ) s;

  insert into public.hover_daily_playback (user_key, day_iso, song_ids, updated_at)
  values (p_user_key, p_day_iso, v_merged, now())
  on conflict (user_key, day_iso) do update
    set song_ids = v_merged,
        updated_at = now();

  return v_merged;
end;
$$;

revoke all on function public.sync_daily_playback(text, text, jsonb) from public;
grant execute on function public.sync_daily_playback(text, text, jsonb) to anon, authenticated;
