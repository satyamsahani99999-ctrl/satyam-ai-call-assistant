create table if not exists public.user_session (
    id uuid primary key,
    owner_id uuid not null references auth.users (id) on delete cascade,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.voice_settings (
    owner_id uuid primary key references auth.users (id) on delete cascade,
    language text not null,
    voice text not null,
    assistant_instructions text not null default '',
    updated_at timestamptz not null default now()
);

create table if not exists public.call_summaries (
    id uuid primary key,
    owner_id uuid not null references auth.users (id) on delete cascade,
    title text not null,
    contact text not null,
    occurred_at timestamptz not null,
    duration_seconds integer not null default 0 check (duration_seconds >= 0),
    summary text not null default '',
    transcript text not null default '',
    actions jsonb not null default '[]'::jsonb,
    is_saved boolean not null default false,
    is_incoming boolean not null default false
);

alter table public.user_session enable row level security;
alter table public.voice_settings enable row level security;
alter table public.call_summaries enable row level security;

drop policy if exists "Users manage their own sessions" on public.user_session;
create policy "Users manage their own sessions"
    on public.user_session for all to authenticated
    using ((select auth.uid()) = owner_id)
    with check ((select auth.uid()) = owner_id);

drop policy if exists "Users manage their own voice settings" on public.voice_settings;
create policy "Users manage their own voice settings"
    on public.voice_settings for all to authenticated
    using ((select auth.uid()) = owner_id)
    with check ((select auth.uid()) = owner_id);

drop policy if exists "Users manage their own call summaries" on public.call_summaries;
create policy "Users manage their own call summaries"
    on public.call_summaries for all to authenticated
    using ((select auth.uid()) = owner_id)
    with check ((select auth.uid()) = owner_id);

grant select, insert, update, delete on public.user_session to authenticated;
grant select, insert, update, delete on public.voice_settings to authenticated;
grant select, insert, update, delete on public.call_summaries to authenticated;
