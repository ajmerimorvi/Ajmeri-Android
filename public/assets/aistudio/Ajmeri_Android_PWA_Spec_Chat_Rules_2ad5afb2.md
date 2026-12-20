# PWA V1.10.2 source for Community Rules (Step 7) and Community Chat (Step 8)

Attach this file before Step 7 and Step 8. Source of truth for table columns, RLS, triggers and service logic.


========== FILE: supabase/migrations/0088_community_rules_module.sql ==========
```sql
-- Ajmeri Community Rules V1.0: structured rulebook, delegated management, revisions and visibility.
create table if not exists public.community_rule_settings (
  id integer primary key default 1 check (id = 1),
  visibility text not null default 'everyone' check (visibility in ('everyone','members')),
  updated_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);
insert into public.community_rule_settings(id, visibility) values (1, 'everyone') on conflict (id) do nothing;

create table if not exists public.community_rule_sections (
  id uuid primary key default gen_random_uuid(),
  title_gu text not null default '', title_en text not null default '',
  sort_order integer not null default 100,
  status text not null default 'published' check (status in ('published','archived')),
  created_by uuid references auth.users(id) on delete set null,
  updated_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create index if not exists community_rule_sections_order_idx on public.community_rule_sections(status, sort_order);

create table if not exists public.community_rule_clauses (
  id uuid primary key default gen_random_uuid(),
  section_id uuid not null references public.community_rule_sections(id) on delete cascade,
  title_gu text not null default '', title_en text not null default '',
  content_gu text not null default '', content_en text not null default '',
  sort_order integer not null default 100,
  status text not null default 'published' check (status in ('published','archived')),
  created_by uuid references auth.users(id) on delete set null,
  updated_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create index if not exists community_rule_clauses_order_idx on public.community_rule_clauses(section_id, status, sort_order);

create table if not exists public.community_rule_permissions (
  id uuid primary key default gen_random_uuid(),
  sub_admin_id uuid not null unique references public.profiles(id) on delete cascade,
  permissions jsonb not null default '{}'::jsonb,
  scope text not null default 'all' check (scope = 'all'),
  granted_by uuid references auth.users(id) on delete set null,
  updated_at timestamptz not null default now()
);

create table if not exists public.community_rule_revisions (
  id bigint generated always as identity primary key,
  entity_type text not null check (entity_type in ('section','clause')),
  entity_id uuid not null,
  action text not null check (action in ('insert','update','archive','delete')),
  old_data jsonb,
  new_data jsonb,
  changed_by uuid references auth.users(id) on delete set null,
  changed_at timestamptz not null default now()
);
create index if not exists community_rule_revisions_entity_idx on public.community_rule_revisions(entity_type, entity_id, changed_at desc);

create table if not exists public.community_rule_audit_logs (
  id bigint generated always as identity primary key,
  action text not null,
  entity_type text not null,
  entity_id text,
  details jsonb not null default '{}'::jsonb,
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);
create index if not exists community_rule_audit_created_idx on public.community_rule_audit_logs(created_at desc);

create or replace function public.community_rules_has_permission(p_permission text)
returns boolean language plpgsql stable security definer set search_path = public, pg_temp as $$
declare v_role text; v_permissions jsonb;
begin
  select role into v_role from public.profiles where id = auth.uid() and is_active = true;
  if v_role = 'super_admin' then return true; end if;
  if v_role <> 'sub_admin' then return false; end if;
  select permissions into v_permissions from public.community_rule_permissions where sub_admin_id = auth.uid();
  return coalesce((v_permissions ->> p_permission)::boolean, false);
end; $$;
revoke all on function public.community_rules_has_permission(text) from public;
grant execute on function public.community_rules_has_permission(text) to anon, authenticated;

create or replace function public.community_rules_can_read()
returns boolean language sql stable security definer set search_path = public, pg_temp as $$
  select coalesce((select visibility = 'everyone' from public.community_rule_settings where id = 1), true)
    or coalesce(public.current_app_role() in ('member','sub_admin','super_admin'), false)
$$;
revoke all on function public.community_rules_can_read() from public;
grant execute on function public.community_rules_can_read() to anon, authenticated;

create or replace function public.community_rules_touch_updated_at()
returns trigger language plpgsql as $$ begin new.updated_at = now(); return new; end; $$;
create trigger community_rule_sections_touch before update on public.community_rule_sections for each row execute function public.community_rules_touch_updated_at();
create trigger community_rule_clauses_touch before update on public.community_rule_clauses for each row execute function public.community_rules_touch_updated_at();

create or replace function public.community_rules_guard_reorder()
returns trigger language plpgsql as $$
begin
  if new.sort_order is distinct from old.sort_order and not public.community_rules_has_permission('reorder') then
    raise exception 'Reorder permission required';
  end if;
  return new;
end; $$;
create trigger community_rule_sections_guard_reorder before update on public.community_rule_sections for each row execute function public.community_rules_guard_reorder();
create trigger community_rule_clauses_guard_reorder before update on public.community_rule_clauses for each row execute function public.community_rules_guard_reorder();

create or replace function public.community_rules_guard_content_update()
returns trigger language plpgsql as $$
begin
  if tg_table_name = 'community_rule_sections' then
    if (new.title_gu is distinct from old.title_gu or new.title_en is distinct from old.title_en)
       and not public.community_rules_has_permission('edit_sections') then
      raise exception 'Edit section permission required';
    end if;
    if new.status is distinct from old.status and not public.community_rules_has_permission('delete_sections') then
      raise exception 'Archive section permission required';
    end if;
  else
    if (new.title_gu is distinct from old.title_gu or new.title_en is distinct from old.title_en
        or new.content_gu is distinct from old.content_gu or new.content_en is distinct from old.content_en)
       and not public.community_rules_has_permission('edit_clauses') then
      raise exception 'Edit clause permission required';
    end if;
    if new.status is distinct from old.status and not public.community_rules_has_permission('delete_clauses') then
      raise exception 'Archive clause permission required';
    end if;
  end if;
  return new;
end; $$;
create trigger community_rule_sections_guard_content before update on public.community_rule_sections for each row execute function public.community_rules_guard_content_update();
create trigger community_rule_clauses_guard_content before update on public.community_rule_clauses for each row execute function public.community_rules_guard_content_update();

create or replace function public.community_rules_capture_revision()
returns trigger language plpgsql security definer set search_path = public, pg_temp as $$
declare v_old jsonb; v_new jsonb; v_id uuid; v_type text; v_action text;
begin
  v_type := case when tg_table_name = 'community_rule_sections' then 'section' else 'clause' end;
  if tg_op = 'INSERT' then v_new := to_jsonb(new); v_id := new.id; v_action := 'insert';
  elsif tg_op = 'UPDATE' then v_old := to_jsonb(old); v_new := to_jsonb(new); v_id := new.id; v_action := case when new.status = 'archived' and old.status <> 'archived' then 'archive' else 'update' end;
  else v_old := to_jsonb(old); v_id := old.id; v_action := 'delete'; end if;
  insert into public.community_rule_revisions(entity_type, entity_id, action, old_data, new_data, changed_by)
  values (v_type, v_id, v_action, v_old, v_new, auth.uid());
  insert into public.community_rule_audit_logs(action, entity_type, entity_id, details, actor_id)
  values (v_action, v_type, v_id::text, jsonb_build_object('old',v_old,'new',v_new), auth.uid());
  if tg_op = 'DELETE' then return old; else return new; end if;
end; $$;
create trigger community_rule_sections_revision after insert or update or delete on public.community_rule_sections for each row execute function public.community_rules_capture_revision();
create trigger community_rule_clauses_revision after insert or update or delete on public.community_rule_clauses for each row execute function public.community_rules_capture_revision();

create or replace function public.community_rules_settings_audit()
returns trigger language plpgsql security definer set search_path = public, pg_temp as $$
begin
  if old.visibility is distinct from new.visibility then
    insert into public.community_rule_audit_logs(action, entity_type, entity_id, details, actor_id)
    values ('visibility_changed','settings','1',jsonb_build_object('old_visibility',old.visibility,'new_visibility',new.visibility),auth.uid());
  end if;
  return new;
end; $$;
create trigger community_rule_settings_audit after update on public.community_rule_settings for each row execute function public.community_rules_settings_audit();

create or replace function public.community_rules_permissions_audit()
returns trigger language plpgsql security definer set search_path = public, pg_temp as $$
declare v_id uuid; v_old jsonb; v_new jsonb; v_action text;
begin
  if tg_op = 'DELETE' then v_id := old.sub_admin_id; v_old := to_jsonb(old); v_action := 'permissions_revoked';
  elsif tg_op = 'INSERT' then v_id := new.sub_admin_id; v_new := to_jsonb(new); v_action := 'permissions_granted';
  else v_id := new.sub_admin_id; v_old := to_jsonb(old); v_new := to_jsonb(new); v_action := 'permissions_updated'; end if;
  insert into public.community_rule_audit_logs(action, entity_type, entity_id, details, actor_id)
  values (v_action,'permissions',v_id::text,jsonb_build_object('old',v_old,'new',v_new),auth.uid());
  if tg_op = 'DELETE' then return old; else return new; end if;
end; $$;
create trigger community_rule_permissions_audit after insert or update or delete on public.community_rule_permissions for each row execute function public.community_rules_permissions_audit();

alter table public.community_rule_settings enable row level security;
alter table public.community_rule_sections enable row level security;
alter table public.community_rule_clauses enable row level security;
alter table public.community_rule_permissions enable row level security;
alter table public.community_rule_revisions enable row level security;
alter table public.community_rule_audit_logs enable row level security;

drop policy if exists community_rule_settings_read on public.community_rule_settings;
create policy community_rule_settings_read on public.community_rule_settings for select to anon, authenticated using (id = 1);
drop policy if exists community_rule_settings_update on public.community_rule_settings;
create policy community_rule_settings_update on public.community_rule_settings for update to authenticated using (public.is_super_admin()) with check (public.is_super_admin());

drop policy if exists community_rule_sections_read on public.community_rule_sections;
create policy community_rule_sections_read on public.community_rule_sections for select to anon, authenticated using ((public.community_rules_can_read() and status = 'published') or public.community_rules_has_permission('access'));
drop policy if exists community_rule_sections_insert on public.community_rule_sections;
create policy community_rule_sections_insert on public.community_rule_sections for insert to authenticated with check ((public.community_rules_has_permission('add_sections') and public.community_rules_has_permission('publish')));
drop policy if exists community_rule_sections_update on public.community_rule_sections;
create policy community_rule_sections_update on public.community_rule_sections for update to authenticated using ((public.community_rules_has_permission('edit_sections') or public.community_rules_has_permission('delete_sections')) and public.community_rules_has_permission('publish')) with check (public.community_rules_has_permission('publish'));
drop policy if exists community_rule_sections_delete on public.community_rule_sections;
create policy community_rule_sections_delete on public.community_rule_sections for delete to authenticated using ((public.community_rules_has_permission('delete_sections') and public.community_rules_has_permission('publish')));

drop policy if exists community_rule_clauses_read on public.community_rule_clauses;
create policy community_rule_clauses_read on public.community_rule_clauses for select to anon, authenticated using ((public.community_rules_can_read() and status = 'published') or public.community_rules_has_permission('access'));
drop policy if exists community_rule_clauses_insert on public.community_rule_clauses;
create policy community_rule_clauses_insert on public.community_rule_clauses for insert to authenticated with check ((public.community_rules_has_permission('add_clauses') and public.community_rules_has_permission('publish')));
drop policy if exists community_rule_clauses_update on public.community_rule_clauses;
create policy community_rule_clauses_update on public.community_rule_clauses for update to authenticated using ((public.community_rules_has_permission('edit_clauses') or public.community_rules_has_permission('delete_clauses')) and public.community_rules_has_permission('publish')) with check (public.community_rules_has_permission('publish'));
drop policy if exists community_rule_clauses_delete on public.community_rule_clauses;
create policy community_rule_clauses_delete on public.community_rule_clauses for delete to authenticated using ((public.community_rules_has_permission('delete_clauses') and public.community_rules_has_permission('publish')));

drop policy if exists community_rule_permissions_select on public.community_rule_permissions;
create policy community_rule_permissions_select on public.community_rule_permissions for select to authenticated using (public.is_super_admin() or sub_admin_id = auth.uid());
drop policy if exists community_rule_permissions_write on public.community_rule_permissions;
create policy community_rule_permissions_write on public.community_rule_permissions for all to authenticated using (public.is_super_admin()) with check (public.is_super_admin());

drop policy if exists community_rule_revisions_read on public.community_rule_revisions;
create policy community_rule_revisions_read on public.community_rule_revisions for select to authenticated using (public.community_rules_has_permission('view_history'));
drop policy if exists community_rule_audit_read on public.community_rule_audit_logs;
create policy community_rule_audit_read on public.community_rule_audit_logs for select to authenticated using (public.community_rules_has_permission('view_history'));

revoke all on public.community_rule_settings, public.community_rule_sections, public.community_rule_clauses, public.community_rule_permissions, public.community_rule_revisions, public.community_rule_audit_logs from public;
grant select on public.community_rule_settings, public.community_rule_sections, public.community_rule_clauses to anon, authenticated;
grant update on public.community_rule_settings to authenticated;
grant insert, update, delete on public.community_rule_sections, public.community_rule_clauses to authenticated;
grant select, insert, update, delete on public.community_rule_permissions to authenticated;
grant select on public.community_rule_revisions, public.community_rule_audit_logs to authenticated;
grant usage, select on sequence public.community_rule_revisions_id_seq, public.community_rule_audit_logs_id_seq to authenticated;

-- Import the attached source as the initial published rulebook. All source clauses are retained verbatim in their Gujarati/English content fields.
do $seed$
declare v_section jsonb; v_clause jsonb; v_section_id uuid;
begin
  if not exists (select 1 from public.community_rule_sections) then
    for v_section in select value from jsonb_array_elements($rules_seed$[{"title_gu":"પ્રસ્તાવના અને હોદ્દેદારની વિગત","title_en":"Preamble & Leadership Details","sort_order":10,"clauses":[{"title_gu":"પ્રસ્તાવના / નોંધ","title_en":"પ્રસ્તાવના / નોંધ","content_gu":"આ બંધારણ અને નિયમો દરેક સમાજના સભ્યના બહેતરી માટે બનાવવામાં આવ્યા છે. દરેકે તેનો ચુસ્તપણે અમલ કરવાનો રહેશે. આ બંધારણ નિયમો પેટા કાયદાનું પાલન કરવાનો ઉદ્દેશ માત્રને માત્ર રાજકોટ અજમેરી સમાજની પ્રગતી છે. સમાજના સભ્યોને અન્યાય ન થાય તે માટે છે તેમજ ખોટા રિત રિવાજોને ખતમ કરવાનો છે નાતમાં ભાઈચારો વધારવાનો છે અને ભવિષ્યની પેઢીને સાચી દિશા, એકતા અને રસ્તો બતાવવાનો છે.","content_en":"This constitution and its rules are created for the betterment of every community member and must be strictly followed. The sole purpose is the progress of the Rajkot Ajmeri community, preventing injustice, eliminating harmful customs, increasing brotherhood, and guiding future generations toward unity.\n• President (પ્રમુખ): ફિરોઝભાઈ યુસુફભાઈ બાંભણીયા (Firozbhai Yusufbhai Bambhaniya)\n• Mobile: ૯૯૯૮૧ ૮૦૮૦૮ (99981 80808)\n• Address: મોચીનગર-૬, પ્લોટ નં. ૧૬૦/બી, શિતલ પાર્ક મેઇન રોડ, હિંદ બેકરી સામે, રાજકોટ. (Mochinagar-6, Plot No. 160/B, Shital Park Main Road, Opp. Hind Bakery, Rajkot)","sort_order":10},{"title_gu":"શીર્ષક","title_en":"Title","content_gu":"સુન્ની મુસ્લિમ અજમેરી પિંજારા સમાજ રાજકોટ-જામનગર તથા ગ્રામ્યના પેટા નિયમો, સામાજીક રીત રીવાજો તથા અન્ય બાબતો","content_en":"Sub-rules, Social Customs, and Other Matters of Sunni Muslim Ajmeri Pinjara Samaj — Rajkot, Jamnagar, and Rural Areas","sort_order":20}]},{"title_gu":"કલમ નં. ૧ - સગાઈ સગપણ અંગેના નિયમો","title_en":"Section 1: Engagement Rules","sort_order":20,"clauses":[{"title_gu":"Rule 1.1 — Applicability of Engagement Rules","title_en":"Rule 1.1 — Applicability of Engagement Rules","content_gu":"સગાઈ સગપણ અંગેના નિયમો : સ્થાનિક તેમજ જનરલ જમાતને બંધનકર્તા છે. આ ઉપરાંત કોઈપણ વ્યક્તિ પોતાના પુત્ર કે પુત્રીની સગાઈ સુન્ની મુસ્લીમ અજમેરી પિંજારા જમાતની કોઈપણ વ્યક્તિ કે જેનું નામ સંસ્થાના સભ્ય રજીસ્ટર ઉપર હોય તેવી વ્યક્તિના ઘેર કરવા જાય અથવા જાય ત્યારે આ બંધારણ તથા પેટા નિયમો પ્રમાણે તેણે વર્તવાનું રહેશે અને આ બંધારણ તથા નિયમોમાં આવેલ દરેક કલમો તેને બંધનકર્તા રહેશે.","content_en":"Binding on local and general Jamat members. Whenever anyone arranges an engagement for their son or daughter with any registered member of the Sunni Muslim Ajmeri Pinjara Jamat, they must abide by all clauses of this constitution.","sort_order":20},{"title_gu":"કાચી સગાઈ - પાકી સગાઈ","title_en":"Rule 1.2 — Informal & Formal Engagement","content_gu":"કાચી સગાઈ - પાકી સગાઈ : કાચી કે પાકી સગાઈ કરતી વખતે નાતના આગેવાનોને બોલાવવાના રહેશે અને તેની રૂબરૂમાં વાતચીત કરવાની રહેશે અથવા તો જો સગાઈ બહારગામ કરવા જવાનું થાય તો નાતના આગેવાનોની રજા ચીઠી મેળવવાની રહેશે. સગાઈ કરનાર કે કરવા જનારે માત્ર દસ માણસો લઈ જવાના રહેશે. તેમજ સગાઈનો નાતનો દાદ દિકરાવાળા પક્ષે રૂા. ૨૫૧/- આપવાનો રહેશે. સદર રકમની મર્યાદામાં વધારો કે ફેરફાર જનરલ જમાત કરી શકશે.","content_en":"Community leaders must be invited to witness informal or formal engagements, or a written permission slip (Raja Chithhi) must be obtained if traveling out of town. Only 10 people are permitted to attend. The groom's side must pay ₹251/- as community Daad (fee), subject to revision by the General Jamat.","sort_order":30},{"title_gu":"માંડવાનો વ્યવહાર","title_en":"Rule 1.3 — Mandvo Expenses","content_gu":"કાચી સગાઈ-પાકી સગાઈ કે માંડવાનો વ્યવહાર સ્વૈચ્છીક પરસ્પર સગવડ સંબંધો પર કરવાનો રહેશે. જમાત તરફથી વ્યવહાર કરવામાં કોઈ રકમ ફરજીયાત કરેલ નથી.","content_en":"Financial/gift exchanges during engagement or Mandvo are purely voluntary based on mutual convenience; no amount is mandated by the Jamat.","sort_order":40},{"title_gu":"કાચી-પાકી સગાઈમાં અપાતી વસ્તુ","title_en":"Rule 1.4 — Mandatory Gifts in Engagement","content_gu":"કાચી-પાકી સગાઈમાં અપાતી વસ્તુ : કાચી સગાઈમાં સાડી-૧ તથા નાકનો દાણો તથા નાતના રીવાજ પ્રમાણે જે આપવાનું થતું હશે તે આપવાનું રહેશે. પાકી સગાઈમાં ૧ જોડી કપડાં, નાકનો દાણો, કાનની ૧ જોડી, પગની ઝાંજરી, નારીયેલ-૩ નંગ, ખાંડ-૫ કિલો, ફરજીયાત આપવાના રહેશે. પાકી સગાઈમાં મીઠા મોઢાની સાડી ફરજીયાત નથી. બાકી નાતના રીત રીવાજ પ્રમાણે જે વ્યવહાર થતો હોય તે કરવાનો રહેશે.","content_en":"Kachi Sagai (Informal): 1 saree, nose pin (Nak no Dano*), and customary items.\n   Paki Sagai (Formal): 1 pair of clothes, nose pin, 1 pair of earrings, anklets (Zanjari), 3 coconuts, and 5 kg sugar are mandatory. Mitha Modha* saree is not mandatory.","sort_order":50}]},{"title_gu":"કલમ નં. ૨ - લગ્નના રીત રીવાજ","title_en":"Section 2: Marriage Customs & Rules","sort_order":30,"clauses":[{"title_gu":"Rule 2.1 — Legal Age & Aadhaar Verification","title_en":"Rule 2.1 — Legal Age & Aadhaar Verification","content_gu":"લગ્ન વખતે દિકરી કે દિકરા પક્ષે ખાસ યાદ રાખવાનું રહેશે કે દિકરી કે દિકરો પુખ્ત વયની ઉંમરના હોવા જોઈએ જયારે તેઓના આધાર પુરાવા માંગવામાં આવે ત્યારે આગેવાનો પાસે રજુ કરવાના રહેશે.","content_en":"Both bride and groom must be of legal adult age, and valid identity/age proof (Aadhaar) must be presented to community leaders when requested.","sort_order":20},{"title_gu":"Rule 2.2 — Adherence to Engagement Terms","title_en":"Rule 2.2 — Adherence to Engagement Terms","content_gu":"સગાઈ વખતે સામસામા પક્ષે જે વાતચીત થઈ હોય તે પ્રમાણે લગ્ન લેવાના રહેશે. બન્ને પક્ષની રાજીખુશી હોય તો લગ્ન વહેલા કરી શકાશે.","content_en":"Marriage must proceed as agreed during the engagement; however, it may be held earlier if both families mutually consent.","sort_order":30},{"title_gu":"Rule 2.3 — Presence of Leaders / Permission Slip","title_en":"Rule 2.3 — Presence of Leaders / Permission Slip","content_gu":"લગ્ન લેતી વખતે નાતના બે આગેવાનોને બોલાવવાના રહેશે અને તેમની રૂબરૂમાં સમજુતી કરવાની રહેશે અથવા તો તેઓની રજા ચીઠી મેળવવાની રહેશે.","content_en":"Two community leaders must be invited to witness the marriage agreement, or their written permission slip (Raja Chithhi) must be obtained.","sort_order":40},{"title_gu":"Rule 2.4 — Pending Engagement Gifts","title_en":"Rule 2.4 — Pending Engagement Gifts","content_gu":"જો સગાઈમાં યથા શક્તિ વ્યવહાર થઈ શકેલ ન હોય લગ્ન વખતે તે વ્યવહાર પૂર્ણ કરવાનો રહેશે. લગ્ન સમયે આપવાનાં કપડાં (છાબમાં) જો બાકી રહેતા હોય તો તે કપડાં પણ પુરા આપવાના રહેશે.","content_en":"Any pending gift commitments from the engagement, including remaining clothes in the bridal basket (Chhab), must be fulfilled at the time of marriage.","sort_order":50},{"title_gu":"Rule 2.5 — Groom's Side Obligations","title_en":"*Chhab*, *Hayda*, *Nikah Lani*","content_gu":"છાબમાં કપડાં જોડી-૧, હાયડાના કપડાં જોડી-૪, જે બાકી રહેતા હોય તે, પડા નં. ૭, નાળીયેર છાબના નં. ૨, તથા હાયડાના-૨, બીજુ નાતના રીવાજ પ્રમાણે તથા નિકાહ લાણી દિકરા પક્ષે આપવાની રહેશે.","content_en":"The groom's side must provide: 1 pair of clothes in Chhab, 4 pairs of Hayda clothes (any pending), 7 Pada, 2 coconuts for Chhab and 2 for Hayda, plus Nikah Lani as per community custom.","sort_order":60},{"title_gu":"Rule 2.6 — Photo Nikahnama & Qazi Arrangements","title_en":"Rule 2.6 — Photo Nikahnama & Qazi Arrangements","content_gu":"નિકાહ પઢાવતી વખતે રાજકોટ અજમેરી સમાજમાં દુલ્હા-દુલ્હનું ફોટાવાળુ નિકાહનામું ફરજીયાત કરેલ છે તે માટે દુલ્હા-દુલ્હનના ત્રણ-ત્રણ પાસપોર્ટ સાઈઝ ફોટા અગાઉ થી આપવાના રહેશે તથા દુલ્હા-દુલ્હનના આધાર કાર્ડની ઝેરોક્ષ આપવાની રહેશે. નિકાહ પઢાવનાર કાજીની વ્યવસ્થા દિકરી પક્ષવાળાએ કરવાની રહેશે. અને તે કાજીને અપાતી નિકાહની રકમ દિકરા પક્ષવાળાએ આપવાની રહેશે.","content_en":"A photo Nikahnama is mandatory. Bride and groom must submit 3 passport-size photos each and Aadhaar photocopies in advance. The bride's family arranges the Qazi, while the groom's family pays the Qazi's fee.","sort_order":70},{"title_gu":"Rule 2.7 — Anu Saree","title_en":"Rule 2.7 — Anu Saree","content_gu":"જો આણું સાથે હોય તો હેલવાડાની સાડી નં.-૧ આપવાની રહેશે.","content_en":"If Anu (bridal send-off) takes place alongside the wedding, 1 Helvada saree must be given.","sort_order":80},{"title_gu":"Rule 2.8 — Triplicate List of Durable Items","title_en":"Rule 2.8 — Triplicate List of Durable Items","content_gu":"આણા માં આપેલ વસ્તુ જે લાંબો સમય ટકી શકે તેનું જ લીસ્ટ કરવાનું રહેશે. તેની ત્રણ કોપી બનાવી ૧ દિકરી પક્ષને, ૧ દિકરા પક્ષને અને ૧ જમાતને આપવાની રહેશે.","content_en":"Only durable items given in Anu should be listed in triplicate: 1 copy for the bride's side, 1 for the groom's side, and 1 for the Jamat.","sort_order":90},{"title_gu":"મહેર","title_en":"Rule 2.9 — Mehr","content_gu":"બીબીની મહેરની રકમ શરિયત પ્રમાણે આપવાની રહેશે.","content_en":"The bride's Mehr must be paid in accordance with Sharia.","sort_order":100},{"title_gu":"Rule 2.10 — Marriage & Chehlum Community Fees","title_en":"*Daad*","content_gu":"લગ્નનો વ્યવહાર દાદ દિકરા પક્ષનો ૨૫૦૦/- રૂ રહેશે તથા દિકરી પક્ષનો લગ્નનો વ્યવહાર દાદ ૧૫૧૦/- રહેશે તથા ચહેલુમનો વ્યવહાર દાદ ૧૧૦૦/- તથા બહારગામ થી આવતી જાનના નિકાહના ૧૦૦૦/- દાદ રહેશે તથા ઘરમેળે તથા (સમુહ લગ્નના જમણ રાખ્યા વગર) લગ્નનો વ્યવહાર દાદ ૧૦૦૦/- રહેશે.","content_en":"Mandatory community Daad rates:\n   Groom's side marriage Daad*: ₹2,500/-\n   Bride's side marriage Daad*: ₹1,510/-\n   Chehlum Daad*: ₹1,100/-\n   Nikah of wedding procession (Jaan*) arriving from out of town: ₹1,000/-\n   Private home wedding / Mass marriage (Samuh Lagna* without feast): ₹1,000/-","sort_order":110},{"title_gu":"Rule 2.11 — Treatment of Bride & No Taunts Over Gifts","title_en":"Rule 2.11 — Treatment of Bride & No Taunts Over Gifts","content_gu":"દિકરી પક્ષવાળા પોતાની દિકરીને આણામાં જે કાંઈ વસ્તુ આપે તે તેની શક્તિ પ્રમાણે હોય, દિકરીને લઈ ગયા પછી વસ્તુ બાબત મેણા-ટોણા મારવા નહી. લેવાયેલ દીકરાની વહુને વડીલોએ પોતાની દીકરી સમાન ગણીને તેની સાથે સારુ વર્તન કરવાનું રહેશે. તેમજ માનવ અધિકાર પુરો આપવાનો રહેશે.","content_en":"Whatever the bride's parents give in Anu is per their financial capacity; no taunts or harassment over gifts are permitted after marriage. Elders must treat the daughter-in-law like their own daughter and respect her full human rights.","sort_order":120},{"title_gu":"Rule 2.12 — Standard Gift/Cash Exchange","title_en":"*Vahevar*","content_gu":"લગ્ન તેમજ ચાલીસમાનો વહેવાર સમગ્ર જમાતનો એક જ રહેશે અને તે રૂા. ૨૦૦/- દરેકે કરવાનો રહેશે. છતાં સમય જતા અને મોંઘવારી વધતા જો જનરલ બહુમતીએ વહેવાર વધારે તો તે વધારી શકાશે.","content_en":"The standard community gift exchange (Vahevar) for weddings and Chalisma is uniform across the entire Jamat at ₹200/- per person (adjustable later by general majority due to inflation).","sort_order":130},{"title_gu":"Rule 2.13 — No Tailoring Charges","title_en":"Rule 2.13 — No Tailoring Charges","content_gu":"લગ્ન વખતે આણામાં અપાતા કપડાંની સિલાઈ લેવાની રહેશે નહિ.","content_en":"No tailoring fees may be charged/demanded for clothes given during Anu at the wedding.","sort_order":140}]},{"title_gu":"કલમ નં. ૩ - સગાઈ બાબત તોડફોડ","title_en":"Section 3: Breaking of Engagement","sort_order":40,"clauses":[{"title_gu":"Rule 3.1 — Return/Forfeiture of Gifts & Jamat Enforcement","title_en":"Rule 3.1 — Return/Forfeiture of Gifts & Jamat Enforcement","content_gu":"જો પાકી સગાઈ દિકરા પક્ષના તોડે તો તેને દિકરી પક્ષના દિકરીને ચડાવેલા દાગીના, કપડાં કે અન્ય વસ્તુ જતી કરવાની રહેશે અને જો દિકરી પક્ષવાળા સગાઈ તોડે તો તેને દિકરા પક્ષે ચડાવેલા દાગીના, કપડાં કે અન્ય વસ્તુઓ દિકરા પક્ષવાળાને પાછા સોપવાના રહેશે. જો આ નિયમનો અમલ નહી કરે તો તે જમાતના કસુરવાર ગણાશે અને જમાત તેનો પ્રસંગ રોકી વસ્તુ અપાવશે અને રકમ વસુલ કરી શકશે તથા કાયદેસરની કાર્યવાહી કરશે.","content_en":"If the groom's side breaks a formal engagement (Paki Sagai), they forfeit all jewelry, clothes, and items given to the bride. If the bride's side breaks it, they must return all items given by the groom's side. Non-compliance makes them an offender of the Jamat, which can halt their future events, recover items/amounts, and take legal action.","sort_order":20}]},{"title_gu":"કલમ નં. ૪ - લગ્ન બાબત તોડફોડ","title_en":"Section 4: Marital Disputes, Divorce & Custody","sort_order":50,"clauses":[{"title_gu":"Rule 4.1 — Prohibition of Secret/Second Marriage Without Resolution or Talaq","title_en":"Rule 4.1 — Prohibition of Secret/Second Marriage Without Resolution or Talaq","content_gu":"કોઈપણ અજમેરી સમાજના સભ્યો પરિણીત હોઈ અને કોઈ કારણોસર વાંધા પડે કે બંને વચ્ચે મન-મેળ ન રહેતો હોય અને તેની પત્ની રિસામણે બેઠી હોય અને તેનો પતિ તેની પત્નિ સાથે સમાધાન ન કરે અથવા તો જયાં સુધી ત્રણ (૩) તલાક ન થાય ત્યાં સુધી તે પુરુષ બીજા લગ્ન કરી શકશે નહી. અથવા બંધ-બારણે છુપી રીતે બીજા લગ્ન રી શકશે નહી અને જે આ નિયમોનું ઉલ્લંઘન કરશે તે ભારતીય કાયદા મુજબ ગુનો ગણાશે અને સમાજનો પણ ગુનેગાર ગણાશે. તેથી આવા કાર્યો કરવાથી બચવું તેની ખાસ નોંધ લેવી. ઉપરોક્ત નિયમ તેની પત્નિને પણ લાગુ પડશે. તેની પણ નોંધ લેવી પડશે.","content_en":"If a married member has disputes and the wife is estranged, neither the husband nor the wife may remarry (openly or secretly) until reconciliation occurs or triple talaq is finalized. Violation is both a crime under Indian law and an offense against the community.","sort_order":20},{"title_gu":"Rule 4.2 — 3-Month Reconciliation Window & Mandatory Written Notice","title_en":"Rule 4.2 — 3-Month Reconciliation Window & Mandatory Written Notice","content_gu":"નિકાહ થયા બાદ પતિ-પત્નિ વચ્ચે, કોઈપણ ખટરાગ ઉત્પન્ન થાય અને પત્નિ પોતાના માવતરના ઘેર ચાલી જાય અથવા કાઢી મુકવામાં આવે તો ત્રણ માસની અંદર બન્ને પક્ષવાળાએ ઘરમેળે સમજુતી કરી લેવાની રહેશે. છતાં વાંધે પાર ન પડે તો જમાતને કોઈપણ એક પક્ષે નાતના આગેવાનોને લેખિતમાં ફરજીયાત જાણ કરવાની રહેશે. જો આમ ન કરે તો માવતરે બેઠેલી દિકરી વિશેની પુછપરછ ત્રણ માસ પછી કારોબારી તેમના ઘરે જઈ પુછી શકશે. તેનો તમારે ખુલાસો આપવાનો રહેશે.","content_en":"If marital conflict leads to the wife returning to her parents' home or being sent away, both families must try to settle internally within 3 months. If unresolved, at least one side must notify community leaders in writing. Otherwise, the Executive Committee (Karobari) may visit the home after 3 months to inquire and demand an explanation.","sort_order":30},{"title_gu":"Rule 4.3 — Ban on Remarriage During Pending Disputes & Social Boycott of Enablers","title_en":"Rule 4.3 — Ban on Remarriage During Pending Disputes & Social Boycott of Enablers","content_gu":"જમાતમાં દિકરા-દિકરીના વાંધા-વચકા ચાલતા હોય અને જયાં સુધી વાંધા-વચકાનો નિકાલ ન આવે ત્યાં સુધી દિકરા-દિકરી બીજે નિકાહ કરી શકશે નહી. જો આવું કોઈ કરશે તો સમાજની કારોબારી આકરા પગલાંઓ લઈ તેનું સભ્યપદ રદ કરી તેને કાયદાનું ભાન અપાવશે. આવી વ્યકિતને જે સમાજમાંથી સાથ સહકાર આપશે તો તેને પણ કાયદાનું ભાન કરાવવામાં આવશે. આથી સમગ્ર અજમેરી સમાજને અમારી ગુજારીશ છે. આ કાયદાઓનો અમલ કરવામાં અજમેરી સમાજે સાથ સહકાર આપવાનો રહેશે. તેમજ ઉપરોક્ત બાબતે સમાજના લોકોએ પણ તેઓ સાથે દિકરી કે દિકરાનો વ્યવહાર કરવો નહી. આવો વ્યવહાર સમાજનો ગુન્હો ગણાશે. જેથી ચુસ્તપણે અમલ કરવાનો રહેશે. જો આવો વ્યવહાર કરનાર પર કારોબારી કાયદેસરની કાર્યવાહી કરશે.","content_en":"Neither party may remarry while a marital dispute is pending in the Jamat. Violators—and anyone in the community who assists them or enters into marriage alliances with them—will have their membership revoked and face strict legal/community action.","sort_order":40},{"title_gu":"Rule 4.4 — Written Notification of Divorce","title_en":"Rule 4.4 — Written Notification of Divorce","content_gu":"જમાતનો કોઈપણ સખસ પોતાની પત્નિને તલાક આપે અથવા કોઈ સ્ત્રી તલાક લઈ લે, તો તે સ્ત્રી કે પુરૂષે તેની જાણ જમાતના આગેવાનો ને લેખીતમાં કરવાની રહેશે.","content_en":"Any man who gives talaq or woman who takes divorce must notify the Jamat leaders in writing.","sort_order":50},{"title_gu":"Rule 4.5 — Child Custody After Divorce","title_en":"Rule 4.5 — Child Custody After Divorce","content_gu":"જમાતનો કોઈપણ સભ્ય પોતાની પત્નિને તલ્લાક આપે અને તેને બચ્ચાં હશે તેવા સંજોગોમાં સ્ત્રી બીજુ ઘર કરવા ન ઈચ્છતી હોય તો દિકરી અથવા દિકરા ઉપર સ્ત્રીનો અધિકાર રહેશે અને જો તલ્લાક થયેલી સ્ત્રી બીજુ ઘર કરવા માંગતી હોય અથવા તો બીજા નિકાહ કરે તો સંતાનોનો કબ્જો આગલા પતિને સોંપવાનો રહેશે.","content_en":"After divorce, if the mother does not wish to remarry, she retains custody rights over the children. If she chooses to remarry, custody of the children must be handed over to the former husband.","sort_order":60},{"title_gu":"Rule 4.6 — Joint Custody & Visitation Before Remarriage","title_en":"Rule 4.6 — Joint Custody & Visitation Before Remarriage","content_gu":"આપણા સમાજના સ્ત્રી કે પુરુષ છૂટાછેડા લીધા બાદ જયાં સુધી બીજા લગ્ન ન કરે ત્યાં સુધી સંતાનનો હક અને અધિકારી બન્નેનો રહેશે અને સંતાનોને બન્ને પક્ષના ઘર એટલે કે માતા-પિતા સાથે અરસ-પરસ રાખી શકશે.","content_en":"Until either divorced parent remarries, both hold equal parental rights and children may stay mutually with both mother and father.","sort_order":70},{"title_gu":"Rule 4.7 — Return of Bridal Belongings (*Kariyavar*) on Talaq","title_en":"Rule 4.7 — Return of Bridal Belongings (*Kariyavar*) on Talaq","content_gu":"તલ્લાક આપનારે સ્ત્રીના કર કરીયાવર, દર-દાગીના તમામ વસ્તુઓ જે તે સ્ત્રીચ હશે તે સ્ત્રીને સુપરત કરવાની રહેશે.","content_en":"The husband giving talaq must return all Kariyavar (bridal trousseau), jewelry, and personal belongings to the woman.","sort_order":80},{"title_gu":"Rule 4.8 — Return of *Kariyavar* Upon Wife's Death Within 1 Year","title_en":"Rule 4.8 — Return of *Kariyavar* Upon Wife's Death Within 1 Year","content_gu":"જમાતના કોઈપણ સભ્યને ત્યાં લગ્ન થયા બાદ, તેની પત્નિ આણું વાળીને સાસરે આવે અને ગમે તે કારણસર તે સ્ત્રી એક વરસની અંદર ગુજરી જાય તો દીધેલો કરીયાવર પત્નિના માતા-પિતા અથવા વાલીને પાછો સોંપવાનો રહેશે. આ સમયે જો સ્ત્રીને બચ્ચાં હશે તો કરીયાવરનો અધિકાર સ્ત્રીના સસરા પક્ષનો રહેશે.","content_en":"If a bride passes away within 1 year of arriving at her marital home (Anu), her Kariyavar must be returned to her parents/guardians—unless she has surviving children, in which case the in-laws retain the Kariyavar for the children.","sort_order":90},{"title_gu":"Rule 4.9 — Binding Nature of Executive Committee (*Karobari*) Verdicts","title_en":"Rule 4.9 — Binding Nature of Executive Committee (*Karobari*) Verdicts","content_gu":"જો સમાધાનની પ્રક્રિયા ચાલતી હોય અને સમાધાન ન થાય તો કોઈપણ એક પક્ષ સહમત ન થાય તેવા સંજોગોમાં પરિસ્થિતિ અને મુદાઓને ધ્યાનમાં લઈ સમાજની કારોબારી ન્યાયના હિતમાં જે ફેસલો આપશે જે બન્ને પક્ષોને બંધનકર્તા રહેશે. જો કોઈપણ પક્ષ કારોબારીએ આપેલા ફેસલાને નહી માને તો જે પક્ષ કસુરવાર હશે તેની સાથે કાયદેસરની કાર્યવાહી કરવામાં આવશે અને જે પક્ષ ફેસલાને માન્ય રાખશે તેની સાથે સમાજનું કારોબારી તેવા પક્ષને સાથ સહકાર આપશે.","content_en":"If mediation fails, the Executive Committee's decision in the interest of justice is binding on both parties. The Jamat will take legal action against the non-compliant party and fully support the compliant party.","sort_order":100},{"title_gu":"Rule 4.10 — Out-of-Court Settlement for Pending Court Cases","title_en":"Rule 4.10 — Out-of-Court Settlement for Pending Court Cases","content_gu":"જો કોઈપણ સંજોગોમાં કેસ કોર્ટની અંદર ચાલતો હોય તેવા સમયે વિવાદીત બન્ને પક્ષો ઘરમેળે સમાધાન કરવા માંગતા હોય તો તેઓએ એક અરજી રૂા. ૨૦/- અથવા રૂા. ૫૦/-ના સરકારી સ્ટેમ્પ પેપર ઉપર લેખિતમાં બાંહેધરી સાથે અરજી કરવાની રહેશે. ત્યારબાદ સમાજના આગેવાનો જે કોઈપણ ફેસલો આપે જેવો કે કોર્ટની કાર્યવાહી બંધ કરવાનું કહે તો પક્ષકારોએ માનવાનું રહેશે અને કેસ પાછો ખેંચવાનો રહેશે.","content_en":"If a dispute is already in court and both parties seek community mediation, they must submit a written undertaking on a ₹20/- or ₹50/- government stamp paper agreeing to abide by the leaders' verdict and withdraw the court case.","sort_order":110},{"title_gu":"Rule 4.11 — Permanent Expulsion for Elopement / Adultery","title_en":"Rule 4.11 — Permanent Expulsion for Elopement / Adultery","content_gu":"કોઈપણ અજમેરી સમાજના પરિણીત સ્ત્રી કે પુરુષ કોઈપણ પત્નિ ખરાબ ઈરાદે ભગાડીને લઈ જાય અથવા એવી સ્ત્રી જે પોતાના પતિને છોડીને બીજા સમાજના પુરુષ સાથે ભાગીને ઘરમાં બેસી જાય તેવા સંજોગોમાં શરીયતનો ગુન્હો બનતો હોય અને ભારતના કાયદાનું ઉલ્લંઘન થતું હોય તેવો આ ગુન્હો છે. અજમેરી સમાજમાં આ ગુન્હાને ગંભીર ગણાશે. આવા ગુન્હા કરનારનું સભ્ય પદ કાયમ માટે રદ કરવામાં આવશે જેની દરેકે ખાસ નોંધ લેવી.","content_en":"Eloping with another's spouse or abandoning one's husband to live with a man outside the community is a grave offense under Sharia, Indian law, and community rules. Offenders face permanent cancellation of membership.","sort_order":120}]},{"title_gu":"કલમ નં. ૫ - બહારની જમાતમાં નિકાહ","title_en":"Section 5: Marriage Outside the Community","sort_order":60,"clauses":[{"title_gu":"Rule 5.1 — Nikah with a Muslim Woman Outside Ajmeri Jamat","title_en":"Rule 5.1 — Nikah with a Muslim Woman Outside Ajmeri Jamat","content_gu":"જો કોઈપણ અજમેરી જમાતનો પુરુષ અજમેરી જમાત સિવાયની કોઈપણ મુસ્લીમ સ્ત્રી સાથે નિકાહ કરશે તેણે નાતને દાદ ઉપરાંત રૂા. ૫૦૦૧/- આપવાના રહેશે.","content_en":"Any Ajmeri man marrying a Muslim woman outside the Ajmeri Jamat must pay ₹5,001/- in addition to the standard Daad.","sort_order":20},{"title_gu":"Rule 5.2 — Marriage with a Non-Muslim","title_en":"Collector Approval Required","content_gu":"કોઈપણ અજમેરી સમાજનો પુરુષ પહેલી વખત કે બીજી વખત બીન-મુસ્લીમ સાથે લગ્ન કરે તે પહેલા તેને કલેકટરશ્રીની મંજુરી લેવાની રહેશે. તેમજ સરકારી કાયદાનો પુરેપુરો અમલ કરી અને કલેકટરશ્રીની મેળવેલ મંજુરી (હુકુમ) સમાજને આપવાનો રહેશે. ત્યા સુધી આવી વ્યકિતને અજમેરી સમાજ સ્વીકાર સે નહી અને જો કલેકટરશ્રીની મંજુરી (હુકુમ) મેળવેલ હશે તો અને સમાજમાં સ્વીકાર કરવામાં આવશે. તેની ખાસ નોંધ લેવી.","content_en":"Before marrying a non-Muslim (first or second marriage), the man must legally obtain prior approval from the District Collector and submit the official order to the Jamat. Until then, the person will not be accepted in the Ajmeri community.","sort_order":30},{"title_gu":"Rule 5.3 — Boycott for Non-Payment of Outside-Marriage Fee","title_en":"Rule 5.3 — Boycott for Non-Payment of Outside-Marriage Fee","content_gu":"ઉપર પ્રમાણેની કલમમાં દર્શાવેલ નિકાહની જો તે વ્યકિત રકમ ભરવાનો ઈન્કાર કરે તો જનરલ જમાત તેની સાથેનો વહેવાર તોડી નાખશે. તેમજ તેને નાતનું કોઈપણ જાતનું આમંત્રણ નહી આપે અને બીજાને આપવા પણ નહી દે.","content_en":"If the individual refuses to pay the prescribed fee for marrying outside the Jamat, the General Jamat will sever social ties and revoke/block all community invitations.","sort_order":40}]},{"title_gu":"કલમ નં. ૬ - લવાજમ તેમજ દાદ બાબત","title_en":"Section 6: Membership Subscriptions & Dues","sort_order":70,"clauses":[{"title_gu":"Rule 6.1 — Mandatory Subscription & Recovery Rights","title_en":"Rule 6.1 — Mandatory Subscription & Recovery Rights","content_gu":"નાતે નકકી કરેલ લવાજમ નાતના દરેક સભ્યોએ ચુકવવાનું ફરજીયાત છે. તેમજ બાકી નિકળતા લવાજમના અથવા કોઈપણ દાદની રકમ જમાતના આગેવાનોને વસુલ કરવાનો અધિકાર છે. નાતના સભ્યોનો કોઈ સારા પ્રસંગ સમયે તે વસુલ કરી શકશે. તથા કાયદેસરની કાર્યવાહી કરવામાં આવશે.","content_en":"Paying the prescribed subscription (Lavajam) is mandatory for all members. Leaders have the right to recover pending dues/fees during family occasions or through legal action.","sort_order":20},{"title_gu":"Rule 6.2 — Recovery of Dues During Out-of-Town Weddings","title_en":"Rule 6.2 — Recovery of Dues During Out-of-Town Weddings","content_gu":"જમાતના કોઈપણ સભ્ય પાસે જમાતની કોઈપણ પ્રકારની રકમ બાકી નીકળતી હશે અને તે રકમ આપ્યા વગર બહારગામ પોતાના દિકરા કે દિકરીને પરણાવે તો તેવા પ્રસંગે જમાતના આગેવાનો તે પ્રસંગે સમયે વસુલ કરી શકશે. તથા કાયદેસરની કાર્યવાહી કરવામાં આવશે.","content_en":"If a member with unpaid Jamat dues arranges a child's wedding out of town without clearing dues, leaders may recover the amount at the event and initiate legal proceedings.","sort_order":30},{"title_gu":"Rule 6.3 — Suspension of Rights & Invitations (*Ijan*) for Defaulters","title_en":"Rule 6.3 — Suspension of Rights & Invitations (*Ijan*) for Defaulters","content_gu":"જમાતના કોઈપણ સભ્ય પાસે દાદ કે અન્ય રકમ પોતાની જોહુકમી કરીને અથવા કોઈપણ કારણસર નહી આપે તો તેવા સભ્યને નાતના આગેવાનો તેમના કોઈ પ્રકારના હકક કે હિત અપાવશે નહી તેમજ જમાતનું તેનું ઈજન બંધ કરાવશે અને આ સતા જમાતના આગેવાનોની રહેશે. તેમજ તેનું સભ્યપદ રદ કરી શકાશે.","content_en":"Members who willfully withhold Daad or dues will lose community rights/benefits, have their Jamat invitations (Ijan) stopped, and risk cancellation of membership.","sort_order":40},{"title_gu":"Rule 6.4 — Rules for Second Marriage","title_en":"*Bijā Nikah*","content_gu":"કોઈપણ અજમેરી સ્ત્રી કે પુરૂષ બીજી વખત નિકાહ કરવા માંગતો હોય તો તેમણે જાહેરમાં નિકાહ કરવાના રહેશે અને નાતનો દાદ થાય તે નાતમાં આપવાનો રહેશે. તથા રજા ચીઠી લેવાની ફરજીયાત રહેશે.","content_en":"Any Ajmeri man or woman entering a second marriage must hold the Nikah publicly, pay the applicable community Daad, and mandatorily obtain a permission slip (Raja Chithhi).","sort_order":50}]},{"title_gu":"કલમ નં. ૭ - પીરના કર બાબત & વિધવા વિવાહ પ્રોત્સાહન","title_en":"Section 7: Peer na Kar & Widow Remarriage Incentive","sort_order":80,"clauses":[{"title_gu":"Rule 7.1 — Abolition of Cash/Gift Collection (*Vahevar*) at *Peer na Kar*","title_en":"Rule 7.1 — Abolition of Cash/Gift Collection (*Vahevar*) at *Peer na Kar*","content_gu":"જો કોઈપણ વ્યકિત અજમેરી જમાતની જેમને ત્યાં તેમના કર પીરનો પ્રોગ્રામ હોય અને ન્યાજ કરવાની હોય તેવી વ્યકિત પોતાની મરજી પ્રમાણે પોતાના સગા અથવા તમામ જમાતીને આમંત્રણ આપી શકે છે. પરંતુ કરના પ્રસંગે જે વહેવાર લેવાનું ચાલુ કરેલ છે તે ગેરવ્યાજબી છે. માટે કરનો વહેવાર આપવાનો રહેશે નહી અને તેનો વહેવાર સદંતર બંધ કરવામાં આવે છે.","content_en":"Members hosting Peer na Kar and Nyaz may invite relatives or the entire Jamat, but collecting/giving financial Vahevar at such events is deemed improper and is completely abolished.","sort_order":20},{"title_gu":"Rule 7.2 — ₹5,000 Incentive for Unmarried Men Marrying a Widow","title_en":"Rule 7.2 — ₹5,000 Incentive for Unmarried Men Marrying a Widow","content_gu":"અજમેરી જમાતનો કોઈપણ કુંવારો પુરુષ અજમેરી જમાતની વિધવા ઓરત સાથે શરીયત પ્રમાણે નિકાહ કરે તો તેવા પુરુષને અજમેરી જમાત તરફથી પ્રોત્સાહન ઈનામરૂપે રૂા. ૫૦૦૦/- આપવામાં આવશે.","content_en":"Any unmarried Ajmeri man who marries an Ajmeri widow according to Sharia will receive a ₹5,000/- encouragement reward from the Jamat.","sort_order":30}]},{"title_gu":"કલમ નં. ૮ - મૌત, મૈયત જીયારત","title_en":"Section 8: Death, Funeral & Ziyarat Rules","sort_order":90,"clauses":[{"title_gu":"Rule 8.1 — Mandatory Household Attendance at Funerals","title_en":"Rule 8.1 — Mandatory Household Attendance at Funerals","content_gu":"જયારે જમાતમાં મૈયત થઈ જાય ત્યારે ઘર દીઠ બે વ્યકિતએ વાંધા કે ભેદભાવ વગર આવવું. નહીતર એક વ્યકિતએ ફરજીયાત આવવાનું રહેશે. તે પણ મૈયત સ્થળે (ઘરે) આવવાનું રહેશે.","content_en":"Upon a death in the Jamat, 2 members per household (or at least 1 member mandatorily) must attend without bias or excuse, directly at the deceased's residence.","sort_order":20},{"title_gu":"Rule 8.2 — Strict Punctuality for Burial","title_en":"*Dafan Vidhi*","content_gu":"ખાસ નોંધ : જે કોઈના ઘરે મૈયત થઈ જાય તેના વારસદારોએ જમાતને મૈયતમાં આવવાનું જે સમયે આપેલ હોય તે સમયે જનાજાને કબ્રસ્તાન તરફ સમયસર પહોંચી દફન વિધિ કરવાની રહેશે. બને ત્યાં સુધી સમયની પાબંધી જાળવી ફરજીયાત છે.","content_en":"Special Note: Heirs must ensure the funeral procession (Janaza) departs for the graveyard strictly at the announced time. Punctuality is mandatory.","sort_order":30},{"title_gu":"Rule 8.3 — Roti Dues & Ziyarat Attendance","title_en":"Rule 8.3 — Roti Dues & Ziyarat Attendance","content_gu":"મૈયતમાં રોટીના રૂપિયા બાકી હોય તે સામેથી જીયારતમાં આવે તો આપી દેવા. જીયારત સમયે પણ ઉપર પ્રમાણે એટલે કે કલમ નં. ૮(૧) પ્રમાણે વર્તવાનું રહેશે.","content_en":"Any pending Roti contributions from the funeral must be voluntarily settled during Ziyarat. Attendance rules from Rule 8.1 also apply to Ziyarat.","sort_order":40},{"title_gu":"Rule 8.4 — Meals at Ziyarat Are Optional","title_en":"Rule 8.4 — Meals at Ziyarat Are Optional","content_gu":"જીયારત સમયે જે ખાણું કરવામાં આવે છે તે ફરજીયાત નથી મરજીયાત છે. જે પરિસ્થિતિ મુજબ સમાજમાં હાલમાં ચાલે છે તે ચાલુ રહેશે.","content_en":"Serving food during Ziyarat is voluntary, not mandatory, and may follow current prevailing practice based on family circumstances.","sort_order":50},{"title_gu":"Rule 8.5 — Chehlum Attendance for Spiritual Reward","title_en":"*Sawab*","content_gu":"મૈયત પછી કરવામાં આવતું ચહેલુમ તે મુર્દાની રૂહાની સવાબ માટે હોય છે. જેથી તેમાં દરેક વ્યકિતએ આવવું સવાબ હોય છે.","content_en":"Chehlum is held for the spiritual benefit (Sawab) of the deceased; everyone is encouraged to attend for reward.","sort_order":60},{"title_gu":"Rule 8.6 — Chehlum Fee & Universal Invitation","title_en":"*Ijan*","content_gu":"ચહેલુમમાં નાતનો વહેવાર ફરજીયાત હોય છે. બને ત્યાં સુધી મૈયતના પ્રસંગે તેમજ ચહેલુમમાં દરેકને ઈઝન (આમંત્રણ) આપવું તેમજ જેને ચહેલુમનું આમંત્રણ આવે તેને કોઈપણ વાંધા વગર ચહેલુમમાં આવવું.","content_en":"Community Vahevar is mandatory at Chehlum. Invitations (Ijan) should be extended to everyone as far as possible, and invitees must attend without objection.","sort_order":70}]},{"title_gu":"કલમ નં. ૯ - અન્ય રીત રીવાજો અંગે","title_en":"Section 9: Other Social & Religious Customs","sort_order":100,"clauses":[{"title_gu":"Rule 9.1 — Ban on Tiffin System at Community Feasts","title_en":"Exception for Disabled","content_gu":"અજમેરી જમાતના કોઈપણ જમણવારમાં ન્યાઝ શરીફમાં અથવા લગ્ન પ્રસંગોમાં ટીફીન પ્રથા બંધ કરેલ છે. જેનો દરેક જમાતી ભાઈઓએ અમલ કરવાનો રહેશે. અપવાદ રૂપે જમાતમાં કોઈપણ વ્યકિત અપંગ હશે તેને ટીફીન ભરી આપવામાં આવશે.","content_en":"Packing/taking tiffins from Nyaz Sharif or wedding feasts is banned. Exception: Differently-abled (Apang) members will be provided filled tiffins.","sort_order":20},{"title_gu":"Rule 9.2 — Permanent Ban on *Kholo Bharvo*","title_en":"Baby Shower Custom","content_gu":"અજમેરી જમાતમાં જે ખોળો ભરવાનો રીવાજ છે તે ઈસ્લામના કાનુન વિરુદ્ધ છે અને તે ભરવું મુશરીકી છે અને તેનું ખાણું ખાવ તે પણ નાજાઈઝ છે. જેથી ખોળો ભરવાનો રીવાજ હંમેશા માટે બંધ કરવામાં આવેલ છે.","content_en":"The Kholo Bharvo custom is declared contrary to Islamic law and permanently abolished.","sort_order":30},{"title_gu":"Rule 9.3 — Permissible Sharia-Compliant Visit","title_en":"Max 5 Relatives","content_gu":"પરંતુ દિકરીના માવતર સહિત અંગત ૫ (પાંચ) વ્યકિતઓ વેવાઈના ઘરે આવી દિકરીને કપડાં પહેરાવી અને દિકરીને લઈ જઈ શકશે. જેથી શરીયત મુજબ આ કામ થઈ શકે. જેથી શરીયતનો અમલ થાય. તે દરેક અજમેરી ભાઈઓની ફરજ.","content_en":"Instead, up to 5 close family members (including the daughter's parents) may visit the in-laws' home to gift clothes to the daughter and bring her home in accordance with Sharia.","sort_order":40}]},{"title_gu":"કલમ નં. ૧૦ - સમાધાનની અરજી બાબત","title_en":"Section 10: Dispute Resolution & Mediation Applications","sort_order":110,"clauses":[{"title_gu":"Rule 10.1 — Binding Executive Committee Decisions & Penalties","title_en":"Rule 10.1 — Binding Executive Committee Decisions & Penalties","content_gu":"કારોબારી ને સમાધાની અરજી આપનાર અજમેરી ભાઈએ તેમના દિકરા-દિકરી બાબતના વાંધા, વચકા અંગેની બેઠક (મીટીંગ)માં કારોબારી ન્યાયના હિતમાં જે કાંઈ નકકી કરે - નિર્ણય લે તે માન્ય રહેશે. અરજી આપનાર માન્ય નહી રાખે તો કારોબારી કાયદેસરની કાર્યવાહી કરી દંડની રકમ નકકી કરે તે ભરપાઈ કરવાની રહેશે.","content_en":"Applicants seeking mediation from the Executive Committee (Karobari) for their children's marital disputes must accept the committee's fair decision, or face legal action and fines set by the committee.","sort_order":20},{"title_gu":"Rule 10.2 — Merit-Based Acceptance of Applications","title_en":"Rule 10.2 — Merit-Based Acceptance of Applications","content_gu":"સમાધાનની અરજી યોગ્યતા ના આધારે સ્વીકાર કરવાની સતા કારોબારીની રહેશે.","content_en":"The Executive Committee holds the authority to accept mediation applications based on merit.","sort_order":30},{"title_gu":"Rule 10.3 — Authority to Accept or Reject Applications","title_en":"Rule 10.3 — Authority to Accept or Reject Applications","content_gu":"સમાધાનની અરજીનો સ્વીકાર કે અસ્વીકાર કરવાની સતા કારોબારીની રહેશે.","content_en":"The Executive Committee has full discretion to accept or reject any mediation application.","sort_order":40},{"title_gu":"Rule 10.4 — Enforcement & Support After Mediation Verdict","title_en":"Rule 10.4 — Enforcement & Support After Mediation Verdict","content_gu":"સમાધાનની મીટીંગમાં કારોબારી ન્યાયના હિતમાં જે ફેસલો - ચુકાદો કે નિર્ણય લે તે બન્ને પક્ષકારોને માન્ય રહેશે. બંધનકર્તા રહેશે. જો કોઈ પક્ષ કારોબારીના ફેસલાને નહી માને - જે પક્ષ કસૂરવાર હશે તેની સાથે કાયદેસરની કાર્યવાહી કરવામાં આવશે અને જે પક્ષ ફેસલાને માન્ય રાખશે તેને સમાજની કારોબારી જરૂર પડયે તેની તરફેણમાં લેખિત લખાણ તથા સાથ સહકાર આપશે.","content_en":"Mediation verdicts are binding on both parties. Non-compliant parties face legal action, while compliant parties will receive written documentation and full backing from the Executive Committee if needed.","sort_order":50},{"title_gu":"Rule 10.5 — Inter-City Mediation Cooperation","title_en":"Rule 10.5 — Inter-City Mediation Cooperation","content_gu":"સમાધાનની અરજી કરનાર અજમેરી ભાઈ તેમના વેવાઈ પક્ષ જેમની સામે અરજી થયેલ હોય તે બહારગામ રહેતા હોય તે ગામ-શહેરના પક્ષકાર કારોબારી-આગેવાનોનો સાથ-સહકાર મળતા સમાધાનની અરજી વિશેની મીટીંગ કરવામાં આવશે.","content_en":"If the opposing in-laws reside in another town/city, the mediation meeting will be conducted in coordination with the Executive Committee/leaders of that respective town or city.","sort_order":60},{"title_gu":"Rule 10.6 — Written Undertaking at Time of Application","title_en":"Rule 10.6 — Written Undertaking at Time of Application","content_gu":"સમાધાનની અરજી આપનારે કારોબારી ન્યાય હિતમાં જે કાંઈ ફેસલો લે તે માન્ય રહેશે. આ અંગે તેમણે અરજી આપવા સાથે લેખિત બાંહેધરી આપવાની રહેશે.","content_en":"Applicants must submit a written undertaking alongside their application agreeing to abide by the committee's decision.","sort_order":70},{"title_gu":"Rule 10.7 — Committee Review Process","title_en":"Rule 10.7 — Committee Review Process","content_gu":"આપણા રાજકોટ-જામનગર તથા ગ્રામ્યના અજમેરી સમાજમાં સભ્યપદ ધરાવતા અજમેરીભાઈ તેમના દિકરા તથા દિકરીના વાંધા - વચકાની સમાધાનની લેખિત અરજી આપ્યા બાદ અરજીના અનુસંધાને કારોબારીની બેઠક કરી અરજીની સમીક્ષા કરી અરજીની યોગ્યતા તપાસ્યા બાદ અરજીનો સ્વીકાર ગણાશે.","content_en":"Applications from registered members of Rajkot, Jamnagar, and rural areas are officially accepted only after an Executive Committee meeting reviews and verifies the merit of the written request.","sort_order":80}]},{"title_gu":"કલમ નં. ૧૧ - આ બંધારણ કોને કોને લાગુ પડે તે અંગે","title_en":"Section 11: Jurisdiction & Amendments","sort_order":120,"clauses":[{"title_gu":"Rule 11.1 — Coverage of Registered Members & Talukas","title_en":"Rule 11.1 — Coverage of Registered Members & Talukas","content_gu":"આ બંધારણમાં લખવામાં આવેલી દરેક પ્રકારની કલમો સુન્ની મુસ્લીમ અજમેરી પીંજારા જમાતની દરેક વ્યકિત કે જેનું નામ નાતના રજીસ્ટર પર ચડાવેલ હોય તેમને તથા આ નાતના તાબામાં આવેલા નાની ગ્રામ પંચાયતો તથા તાલુકાઓમાં રહેલ સુન્ની મુસ્લીમ અજમેરી પીંજારા જમાત જ્ઞાતિની વ્યકિતને લાગુ પડશે.","content_en":"Applies to every registered member of the Sunni Muslim Ajmeri Pinjara Jamat, including those residing in affiliated Gram Panchayats and Talukas.","sort_order":20},{"title_gu":"Rule 11.2 — Coverage of Out-of-Town Visitors Marrying in Rajkot","title_en":"Rule 11.2 — Coverage of Out-of-Town Visitors Marrying in Rajkot","content_gu":"આ ઉપરાંત બહારગામથી સુન્ની મુસ્લીમ અજમેરી પીંજારા જમાત જ્ઞાતિની કોઈપણ વ્યકિત રાજકોટમાં રહેતા સુન્ની મુસ્લીમ અજમેરી પીંજારા જમાત જ્ઞાતિની વ્યકિતને ત્યાં સગપણ કે લગ્ન કરવાને માટે આવેલ હોય તેવી દરેક વ્યકિતને લાગુ પડશે. આવી વ્યકિતને લેખિત બાંહેધરી લેવામાં અને ભવિષ્યમાં સ્થાનિક જમાત રાજકોટના આગેવાનો કોઈપણ બાબતમાં જે નિર્ણયો આપે તે નિર્ણયો તેમને બંધનકર્તા રહેશે.","content_en":"Also applies to any out-of-town community member visiting Rajkot for engagement or marriage with a local member. A written undertaking will be taken, and future decisions by Rajkot Jamat leaders will be binding on them.","sort_order":30},{"title_gu":"Rule 11.3 — Amendments & Unlisted Matters","title_en":"2/3 Majority Rule","content_gu":"આ બંધારણમાં કોઈ કલમો ન હોય તો તે બાબત - આ બંધારણમાં કોઈ કલમોનો સમાવેશ થયેલ ન હોય તેવી બાબતનો સમાજમાં પ્રશ્ન આવે કે કોઈ બાબત ઉભી થાય તો આ અંગે જનરલ જમાતમાં સર્વાનુમતે ઠરાવ પસાર કરી ૨/૩ આવેલ મીટીંગમાંથી બહુમતીથી તે અંગે યોગ્ય નિર્ણય લેવામાં આવશે અને કલમોમાં સુધારા વધારા કરવામાં આવશે.","content_en":"For any issue not covered in this constitution, a resolution will be passed in a General Jamat meeting requiring a 2/3 majority of attendees to make decisions and amend the rules.","sort_order":40}]},{"title_gu":"ખાસ નોંધ","title_en":"Special Religious & Editorial Notes — Page 65","sort_order":130,"clauses":[{"title_gu":"Religious Creed & Boycott Notice","title_en":"Religious Creed & Boycott Notice","content_gu":"ખાસ નોંધ: આ બંધારણ તેની તમામ કલમો તેમાં દર્શાવેલ દરેક કાયદા સુન્ની મુસ્લીમ અજમેરી પીંજારા જમાત દરેક સુન્ની ભાઈઓ માટે છે. દરેક સુન્ની ભાઈઓ એ મસ્લકે આલા હઝરત ઉપર અમલ કરવાનો રહેશે. તેમજ જરાપણ શંકાસ્પદ લાગતા કોઈપણ જમાતી જો વહાબીયત તરફ અથવા બદઅકિદાના લાગશે તો તેનો આ રાજકોટ, જામનગર તથા ગ્રામ્યના અજમેરી ભાઈઓ અકીદાની સાથે જોરદાર બહિષ્કાર કરશે. જે કોઈપણ અજમેરી જમાતના સભ્ય તેમના કોઈપણ સગા ભાઈ કે વેવાઈ તેના પોતાના ઘરે વહાબીઓને બોલાવી શકશે નહી. વહાબીના ઘરે જઈ શકશે નહી. આ સુન્નીઓનો અકીદો છે એક તરફ જન્નત છે. એક તરફ દોઝખ છે. કયાં જવું તે તમારે વિચારવાનું છે.","content_en":"This constitution applies to all Sunni brothers of the Sunni Muslim Ajmeri Pinjara Jamat following Maslak-e-Ala Hazrat. Members are instructed to maintain strict Sunni creed (Aqeedah) and boycott Wahhabiyat / Bad-Aqeedah practices, including not inviting or visiting such individuals at home.","sort_order":20},{"title_gu":"દુઆ","title_en":"Closing Prayer","content_gu":"> ઈમાન બચાવો, દિન બચાવો,  \n> તમારી ઓલાદને બદ્ અકિદાવાળાથી બચાવો.  \n> આમીન....","content_en":"","sort_order":30},{"title_gu":"Publisher's Disclaimer","title_en":"Publisher's Disclaimer","content_gu":":: ખાસ નોંધ :: આ બુકમાં સંજોગોવસાત કોઈપણ જાતની ભુલચુક રહી ગઈ હોય તો, સુધારીને વાંચજો.  \n  માણસ માત્ર ભૂલને પાત્ર  \n  કોઈપણ ભૂલચુક હોય તો દિલગીરી વ્યક્ત કરીએ છીએ.","content_en":"Special Note: If any inadvertent typographical error remains in this book, please read it with correction. To err is human — we apologize for any unintentional errors.","sort_order":40}]}]$rules_seed$::jsonb) loop
      insert into public.community_rule_sections(title_gu,title_en,sort_order,status)
      values (v_section->>'title_gu',v_section->>'title_en',(v_section->>'sort_order')::integer,'published') returning id into v_section_id;
      for v_clause in select value from jsonb_array_elements(v_section->'clauses') loop
        insert into public.community_rule_clauses(section_id,title_gu,title_en,content_gu,content_en,sort_order,status)
        values (v_section_id,coalesce(v_clause->>'title_gu',''),coalesce(v_clause->>'title_en',''),coalesce(v_clause->>'content_gu',''),coalesce(v_clause->>'content_en',''),(v_clause->>'sort_order')::integer,'published');
      end loop;
    end loop;
  end if;
end; $seed$;

```


========== FILE: src/modules/communityRules/rulesService.ts ==========
```ts
import { supabase } from '../../lib/supabase';

export type RuleSettings = { id: number; visibility: 'everyone' | 'members'; updated_at: string };
export type RuleSection = {
  id: string; title_gu: string; title_en: string; sort_order: number; status: 'published' | 'archived';
};
export type RuleClause = {
  id: string; section_id: string; title_gu: string; title_en: string;
  content_gu: string; content_en: string; sort_order: number; status: 'published' | 'archived';
};
export type RulePermissions = {
  access: boolean; add_sections: boolean; edit_sections: boolean; delete_sections: boolean;
  add_clauses: boolean; edit_clauses: boolean; delete_clauses: boolean;
  reorder: boolean; publish: boolean; view_history: boolean;
};
export const emptyRulePermissions: RulePermissions = {
  access: false, add_sections: false, edit_sections: false, delete_sections: false,
  add_clauses: false, edit_clauses: false, delete_clauses: false,
  reorder: false, publish: false, view_history: false
};

function requireClient() {
  if (!supabase) throw new Error('Supabase is not configured.');
  return supabase;
}

export async function getRuleSettings(): Promise<RuleSettings> {
  const db = requireClient();
  const { data, error } = await db.from('community_rule_settings').select('*').eq('id', 1).single();
  if (error) throw error;
  return data as RuleSettings;
}
export async function setRuleVisibility(visibility: RuleSettings['visibility']) {
  const db = requireClient();
  const { data: userData } = await db.auth.getUser();
  const { error } = await db.from('community_rule_settings').update({ visibility, updated_by: userData.user?.id ?? null }).eq('id', 1);
  if (error) throw error;
}
export async function listRuleSections(includeArchived = false): Promise<RuleSection[]> {
  const db = requireClient();
  let q = db.from('community_rule_sections').select('*').order('sort_order').order('created_at');
  if (!includeArchived) q = q.eq('status', 'published');
  const { data, error } = await q;
  if (error) throw error;
  return (data ?? []) as RuleSection[];
}
export async function listRuleClauses(sectionIds: string[], includeArchived = false): Promise<RuleClause[]> {
  if (!sectionIds.length) return [];
  const db = requireClient();
  let q = db.from('community_rule_clauses').select('*').in('section_id', sectionIds).order('sort_order').order('created_at');
  if (!includeArchived) q = q.eq('status', 'published');
  const { data, error } = await q;
  if (error) throw error;
  return (data ?? []) as RuleClause[];
}
async function actorId() {
  const { data } = await requireClient().auth.getUser();
  return data.user?.id ?? null;
}
export async function saveRuleSection(input: Partial<RuleSection> & { title_gu: string; title_en: string }) {
  const db = requireClient(); const actor = await actorId();
  const payload = { ...input, updated_by: actor, ...(input.id ? {} : { created_by: actor }) };
  const { error } = input.id
    ? await db.from('community_rule_sections').update(payload).eq('id', input.id)
    : await db.from('community_rule_sections').insert(payload);
  if (error) throw error;
}
export async function archiveRuleSection(id: string) {
  const { error } = await requireClient().from('community_rule_sections').update({ status: 'archived' }).eq('id', id);
  if (error) throw error;
}
export async function restoreRuleSection(id: string) {
  const { error } = await requireClient().from('community_rule_sections').update({ status: 'published' }).eq('id', id);
  if (error) throw error;
}
export async function saveRuleClause(input: Partial<RuleClause> & { section_id: string; title_gu: string; title_en: string; content_gu: string; content_en: string }) {
  const db = requireClient(); const actor = await actorId();
  const payload = { ...input, updated_by: actor, ...(input.id ? {} : { created_by: actor }) };
  const { error } = input.id
    ? await db.from('community_rule_clauses').update(payload).eq('id', input.id)
    : await db.from('community_rule_clauses').insert(payload);
  if (error) throw error;
}
export async function archiveRuleClause(id: string) {
  const { error } = await requireClient().from('community_rule_clauses').update({ status: 'archived' }).eq('id', id);
  if (error) throw error;
}
export async function restoreRuleClause(id: string) {
  const { error } = await requireClient().from('community_rule_clauses').update({ status: 'published' }).eq('id', id);
  if (error) throw error;
}
export async function getMyRulePermissions(): Promise<RulePermissions | null> {
  const db = requireClient();
  const { data: userData } = await db.auth.getUser();
  if (!userData.user) return null;
  const { data, error } = await db.from('community_rule_permissions').select('permissions').eq('sub_admin_id', userData.user.id).maybeSingle();
  if (error) throw error;
  return data?.permissions ? { ...emptyRulePermissions, ...(data.permissions as Partial<RulePermissions>) } : null;
}
export async function listRuleSubAdmins(): Promise<Array<{ id: string; display_name: string | null; login_identifier: string | null; is_active: boolean }>> {
  const { data, error } = await requireClient().rpc('list_profiles', { p_role: 'sub_admin', p_limit: 100, p_offset: 0 });
  if (error) throw error;
  return (data ?? []) as Array<{ id: string; display_name: string | null; login_identifier: string | null; is_active: boolean }>;
}
export async function getRulePermissionForAdmin(id: string): Promise<RulePermissions | null> {
  const { data, error } = await requireClient().from('community_rule_permissions').select('permissions').eq('sub_admin_id', id).maybeSingle();
  if (error) throw error;
  return data?.permissions ? { ...emptyRulePermissions, ...(data.permissions as Partial<RulePermissions>) } : null;
}
export async function saveRulePermissions(id: string, permissions: RulePermissions) {
  const db = requireClient(); const actor = await actorId();
  const { error } = await db.from('community_rule_permissions').upsert({ sub_admin_id: id, permissions, scope: 'all', granted_by: actor, updated_at: new Date().toISOString() }, { onConflict: 'sub_admin_id' });
  if (error) throw error;
}
export async function revokeRulePermissions(id: string) {
  const { error } = await requireClient().from('community_rule_permissions').delete().eq('sub_admin_id', id);
  if (error) throw error;
}
export async function listRuleRevisions() {
  const { data, error } = await requireClient().from('community_rule_revisions').select('*').order('changed_at', { ascending: false }).limit(100);
  if (error) throw error;
  return data ?? [];
}

export async function listRuleAuditLogs() {
  const { data, error } = await requireClient().from('community_rule_audit_logs').select('*').order('created_at', { ascending: false }).limit(100);
  if (error) throw error;
  return data ?? [];
}

export async function restoreRuleRevision(revisionId: number) {
  const db = requireClient();
  const { data: revision, error: readError } = await db.from('community_rule_revisions').select('*').eq('id', revisionId).single();
  if (readError) throw readError;
  if (!revision.old_data) throw new Error('This revision has no previous content to restore.');
  const actor = await actorId();
  const snapshot = { ...(revision.old_data as Record<string, unknown>) };
  delete snapshot.id; delete snapshot.created_at; delete snapshot.created_by; delete snapshot.updated_at; delete snapshot.sort_order;
  snapshot.updated_by = actor;
  snapshot.status = 'published';
  const table = revision.entity_type === 'section' ? 'community_rule_sections' : 'community_rule_clauses';
  const { error } = await db.from(table).update(snapshot).eq('id', revision.entity_id);
  if (error) throw error;
}

```


========== FILE: supabase/migrations/0089_community_chat_module.sql ==========
```sql
-- V1.10.0-alpha.1 Community Group Chat module
-- Hardened schema, RLS, audit logs, unread tracking, Realtime.
-- Aligns with 0085 (active profiles only via current_app_role) and existing is_super_admin / app_role.

-- ---------------------------------------------------------------------------
-- Helper: is_admin() — Super Admin or active Sub Admin (matches frontend isAdmin)
-- ---------------------------------------------------------------------------
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
  select coalesce(public.current_app_role() in ('super_admin', 'sub_admin'), false);
$$;

revoke all on function public.is_admin() from public, anon;
grant execute on function public.is_admin() to authenticated, service_role;

-- ---------------------------------------------------------------------------
-- Helper: chat_is_active_member() — authenticated + active profile
-- ---------------------------------------------------------------------------
create or replace function public.chat_is_active_member()
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
  select public.current_app_role() is not null;
$$;

revoke all on function public.chat_is_active_member() from public, anon;
grant execute on function public.chat_is_active_member() to authenticated, service_role;

-- ---------------------------------------------------------------------------
-- 1. chat_channels
-- ---------------------------------------------------------------------------
create table if not exists public.chat_channels (
  id text primary key,
  slug text not null unique,
  title_gu text not null default '',
  title_en text not null default '',
  description_gu text not null default '',
  description_en text not null default '',
  post_permission text not null default 'all_members'
    check (post_permission in ('admin_only', 'all_members')),
  slow_mode_seconds integer not null default 0 check (slow_mode_seconds >= 0),
  is_active boolean not null default true,
  sort_order integer not null default 0,
  created_at timestamptz not null default now()
);

insert into public.chat_channels (id, slug, title_gu, title_en, description_gu, description_en, post_permission, sort_order)
values
  (
    'announcements',
    'announcements',
    'જાહેરાત',
    'Announcements',
    'મૈયત / જનાઝા, ઝિયારત / ચહેલુમ, કારોબારી મીટિંગ અને તાત્કાલિક રક્તદાનની જાહેરાતો',
    'Mayyat/Janaza, Ziyarat/Chehlum, Karobari meetings and urgent blood requests',
    'admin_only',
    1
  ),
  (
    'general',
    'general',
    'સામાન્ય ચર્ચા',
    'General Chat',
    'સમાજની સામાન્ય ચર્ચા, વ્યવસાય / નોકરી નેટવર્કિંગ અને પ્રશ્નો',
    'Community discussion, business/job networking and general queries',
    'all_members',
    2
  )
on conflict (id) do nothing;

-- ---------------------------------------------------------------------------
-- 2. chat_messages
-- ---------------------------------------------------------------------------
create table if not exists public.chat_messages (
  id uuid primary key default gen_random_uuid(),
  channel_id text not null references public.chat_channels (id) on delete restrict,
  sender_auth_id uuid not null references auth.users (id) on delete cascade,
  sender_person_id uuid null references public.persons (id) on delete set null,
  message_type text not null default 'text'
    check (message_type in ('text', 'voice', 'image', 'urgent_notice')),
  content text not null default '',
  media_url text null,
  media_duration_sec integer null check (media_duration_sec is null or (media_duration_sec >= 0 and media_duration_sec <= 60)),
  notice_payload jsonb null,
  notice_status text not null default 'active'
    check (notice_status in ('active', 'resolved', 'expired')),
  expires_at timestamptz null,
  reply_to_id uuid null references public.chat_messages (id) on delete set null,
  is_pinned boolean not null default false,
  is_deleted boolean not null default false,
  edited_at timestamptz null,
  created_at timestamptz not null default now()
);

create index if not exists chat_messages_channel_created_idx
  on public.chat_messages (channel_id, created_at desc);

create index if not exists chat_messages_pinned_idx
  on public.chat_messages (channel_id, is_pinned)
  where is_pinned = true and is_deleted = false;

create index if not exists chat_messages_sender_idx
  on public.chat_messages (sender_auth_id, created_at desc);

create index if not exists chat_messages_reply_idx
  on public.chat_messages (reply_to_id)
  where reply_to_id is not null;

-- ---------------------------------------------------------------------------
-- 3. chat_message_reactions
-- ---------------------------------------------------------------------------
create table if not exists public.chat_message_reactions (
  message_id uuid not null references public.chat_messages (id) on delete cascade,
  user_id uuid not null references auth.users (id) on delete cascade,
  emoji text not null,
  created_at timestamptz not null default now(),
  primary key (message_id, user_id, emoji)
);

create index if not exists chat_message_reactions_message_idx
  on public.chat_message_reactions (message_id);

-- ---------------------------------------------------------------------------
-- 4. chat_channel_reads (unread tracking)
-- ---------------------------------------------------------------------------
create table if not exists public.chat_channel_reads (
  user_id uuid not null references auth.users (id) on delete cascade,
  channel_id text not null references public.chat_channels (id) on delete cascade,
  last_read_at timestamptz not null default now(),
  primary key (user_id, channel_id)
);

-- ---------------------------------------------------------------------------
-- 5. chat_reports
-- ---------------------------------------------------------------------------
create table if not exists public.chat_reports (
  id uuid primary key default gen_random_uuid(),
  message_id uuid not null references public.chat_messages (id) on delete cascade,
  reported_by uuid not null references auth.users (id) on delete cascade,
  reason text not null default '',
  status text not null default 'pending'
    check (status in ('pending', 'reviewed', 'dismissed')),
  reviewed_by uuid null references auth.users (id) on delete set null,
  created_at timestamptz not null default now()
);

create index if not exists chat_reports_status_idx
  on public.chat_reports (status, created_at desc);

-- ---------------------------------------------------------------------------
-- 6. chat_user_mutes
-- ---------------------------------------------------------------------------
create table if not exists public.chat_user_mutes (
  user_id uuid primary key references auth.users (id) on delete cascade,
  muted_until timestamptz not null,
  reason text not null default '',
  muted_by uuid not null references auth.users (id) on delete cascade,
  created_at timestamptz not null default now()
);

create index if not exists chat_user_mutes_until_idx
  on public.chat_user_mutes (muted_until);

-- ---------------------------------------------------------------------------
-- Helper: chat_is_muted() — must be created AFTER chat_user_mutes exists
-- ---------------------------------------------------------------------------
create or replace function public.chat_is_muted(p_user_id uuid default auth.uid())
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
  select exists (
    select 1 from public.chat_user_mutes m
    where m.user_id = coalesce(p_user_id, auth.uid())
      and m.muted_until > now()
  );
$$;

revoke all on function public.chat_is_muted(uuid) from public, anon;
grant execute on function public.chat_is_muted(uuid) to authenticated, service_role;

-- ---------------------------------------------------------------------------
-- 7. chat_audit_logs (immutable admin action trail)
-- ---------------------------------------------------------------------------
create table if not exists public.chat_audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid not null references auth.users (id) on delete cascade,
  action text not null,
  target_message_id uuid null,
  target_user_id uuid null,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create index if not exists chat_audit_logs_created_idx
  on public.chat_audit_logs (created_at desc);

create index if not exists chat_audit_logs_actor_idx
  on public.chat_audit_logs (actor_id, created_at desc);

-- ---------------------------------------------------------------------------
-- Audit helper RPC (called from service layer / admin actions)
-- ---------------------------------------------------------------------------
create or replace function public.chat_write_audit(
  p_action text,
  p_target_message_id uuid default null,
  p_target_user_id uuid default null,
  p_metadata jsonb default '{}'::jsonb
)
returns uuid
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  v_id uuid;
begin
  if auth.uid() is null then
    raise exception 'Authentication required';
  end if;
  if not public.is_admin() then
    raise exception 'Admin access required';
  end if;

  insert into public.chat_audit_logs (actor_id, action, target_message_id, target_user_id, metadata)
  values (auth.uid(), p_action, p_target_message_id, p_target_user_id, coalesce(p_metadata, '{}'::jsonb))
  returning id into v_id;

  return v_id;
end;
$$;

revoke all on function public.chat_write_audit(text, uuid, uuid, jsonb) from public, anon;
grant execute on function public.chat_write_audit(text, uuid, uuid, jsonb) to authenticated, service_role;

-- ---------------------------------------------------------------------------
-- Guard: slow-mode + mute + post_permission on INSERT into chat_messages
-- ---------------------------------------------------------------------------
create or replace function public.chat_messages_before_insert()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  v_perm text;
  v_slow integer;
  v_last timestamptz;
begin
  if not public.chat_is_active_member() then
    raise exception 'Active membership required';
  end if;

  if public.chat_is_muted(new.sender_auth_id) then
    raise exception 'You are muted and cannot post';
  end if;

  select post_permission, slow_mode_seconds
    into v_perm, v_slow
  from public.chat_channels
  where id = new.channel_id and is_active = true;

  if v_perm is null then
    raise exception 'Channel not found or inactive';
  end if;

  if v_perm = 'admin_only' and not public.is_admin() then
    raise exception 'Only admins can post in this channel';
  end if;

  -- Force sender_auth_id from session (never trust client)
  new.sender_auth_id := auth.uid();

  if v_slow > 0 and not public.is_admin() then
    select max(created_at) into v_last
    from public.chat_messages
    where channel_id = new.channel_id
      and sender_auth_id = auth.uid()
      and is_deleted = false;

    if v_last is not null and v_last > now() - (v_slow || ' seconds')::interval then
      raise exception 'Slow mode: please wait % seconds between messages', v_slow;
    end if;
  end if;

  return new;
end;
$$;

drop trigger if exists chat_messages_before_insert on public.chat_messages;
create trigger chat_messages_before_insert
  before insert on public.chat_messages
  for each row execute function public.chat_messages_before_insert();

-- ---------------------------------------------------------------------------
-- Guard: own-text edit window (15 minutes) + admin notice updates
-- ---------------------------------------------------------------------------
create or replace function public.chat_messages_before_update()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
  -- Soft-delete / pin / notice status: admin only (enforced also by RLS)
  if (old.is_deleted is distinct from new.is_deleted)
     or (old.is_pinned is distinct from new.is_pinned)
     or (old.notice_status is distinct from new.notice_status)
     or (old.notice_payload is distinct from new.notice_payload)
  then
    if not public.is_admin() then
      raise exception 'Admin access required for this change';
    end if;
    return new;
  end if;

  -- Content edit: owner only, within 15 minutes, text messages only
  if old.content is distinct from new.content then
    if new.sender_auth_id is distinct from auth.uid() then
      raise exception 'You can only edit your own messages';
    end if;
    if old.message_type <> 'text' then
      raise exception 'Only text messages can be edited';
    end if;
    if old.created_at < now() - interval '15 minutes' then
      raise exception 'Edit window of 15 minutes has expired';
    end if;
    new.edited_at := now();
  end if;

  return new;
end;
$$;

drop trigger if exists chat_messages_before_update on public.chat_messages;
create trigger chat_messages_before_update
  before update on public.chat_messages
  for each row execute function public.chat_messages_before_update();

-- ---------------------------------------------------------------------------
-- RLS
-- ---------------------------------------------------------------------------
alter table public.chat_channels enable row level security;
alter table public.chat_messages enable row level security;
alter table public.chat_message_reactions enable row level security;
alter table public.chat_channel_reads enable row level security;
alter table public.chat_reports enable row level security;
alter table public.chat_user_mutes enable row level security;
alter table public.chat_audit_logs enable row level security;

-- chat_channels
drop policy if exists chat_channels_select on public.chat_channels;
create policy chat_channels_select on public.chat_channels
  for select to authenticated
  using (public.chat_is_active_member() and is_active = true);

drop policy if exists chat_channels_admin_update on public.chat_channels;
create policy chat_channels_admin_update on public.chat_channels
  for update to authenticated
  using (public.is_admin())
  with check (public.is_admin());

-- chat_messages SELECT: active members see non-deleted messages
drop policy if exists chat_messages_select on public.chat_messages;
create policy chat_messages_select on public.chat_messages
  for select to authenticated
  using (public.chat_is_active_member() and is_deleted = false);

-- chat_messages INSERT: trigger enforces channel permission + mute + slow mode
drop policy if exists chat_messages_insert on public.chat_messages;
create policy chat_messages_insert on public.chat_messages
  for insert to authenticated
  with check (
    public.chat_is_active_member()
    and sender_auth_id = auth.uid()
    and not public.chat_is_muted(auth.uid())
  );

-- chat_messages UPDATE: own content within window OR admin moderation
drop policy if exists chat_messages_update on public.chat_messages;
create policy chat_messages_update on public.chat_messages
  for update to authenticated
  using (
    public.chat_is_active_member()
    and (
      public.is_admin()
      or (
        sender_auth_id = auth.uid()
        and message_type = 'text'
        and created_at > now() - interval '15 minutes'
      )
    )
  )
  with check (
    public.chat_is_active_member()
    and (
      public.is_admin()
      or sender_auth_id = auth.uid()
    )
  );

-- No direct DELETE; soft-delete via is_deleted
drop policy if exists chat_messages_delete on public.chat_messages;
create policy chat_messages_delete on public.chat_messages
  for delete to authenticated
  using (false);

-- chat_message_reactions
drop policy if exists chat_message_reactions_select on public.chat_message_reactions;
create policy chat_message_reactions_select on public.chat_message_reactions
  for select to authenticated
  using (public.chat_is_active_member());

drop policy if exists chat_message_reactions_insert on public.chat_message_reactions;
create policy chat_message_reactions_insert on public.chat_message_reactions
  for insert to authenticated
  with check (
    public.chat_is_active_member()
    and user_id = auth.uid()
    and not public.chat_is_muted(auth.uid())
  );

drop policy if exists chat_message_reactions_delete on public.chat_message_reactions;
create policy chat_message_reactions_delete on public.chat_message_reactions
  for delete to authenticated
  using (
    public.chat_is_active_member()
    and user_id = auth.uid()
  );

-- chat_channel_reads: own row only
drop policy if exists chat_channel_reads_select on public.chat_channel_reads;
create policy chat_channel_reads_select on public.chat_channel_reads
  for select to authenticated
  using (public.chat_is_active_member() and user_id = auth.uid());

drop policy if exists chat_channel_reads_upsert on public.chat_channel_reads;
create policy chat_channel_reads_upsert on public.chat_channel_reads
  for all to authenticated
  using (public.chat_is_active_member() and user_id = auth.uid())
  with check (public.chat_is_active_member() and user_id = auth.uid());

-- chat_reports
drop policy if exists chat_reports_select on public.chat_reports;
create policy chat_reports_select on public.chat_reports
  for select to authenticated
  using (
    public.chat_is_active_member()
    and (reported_by = auth.uid() or public.is_admin())
  );

drop policy if exists chat_reports_insert on public.chat_reports;
create policy chat_reports_insert on public.chat_reports
  for insert to authenticated
  with check (
    public.chat_is_active_member()
    and reported_by = auth.uid()
  );

drop policy if exists chat_reports_update on public.chat_reports;
create policy chat_reports_update on public.chat_reports
  for update to authenticated
  using (public.is_admin())
  with check (public.is_admin());

-- chat_user_mutes: admins manage; users can see own mute status
drop policy if exists chat_user_mutes_select on public.chat_user_mutes;
create policy chat_user_mutes_select on public.chat_user_mutes
  for select to authenticated
  using (
    public.chat_is_active_member()
    and (user_id = auth.uid() or public.is_admin())
  );

drop policy if exists chat_user_mutes_admin on public.chat_user_mutes;
create policy chat_user_mutes_admin on public.chat_user_mutes
  for all to authenticated
  using (public.is_admin())
  with check (public.is_admin());

-- chat_audit_logs: admin read only; writes only via chat_write_audit
drop policy if exists chat_audit_logs_select on public.chat_audit_logs;
create policy chat_audit_logs_select on public.chat_audit_logs
  for select to authenticated
  using (public.is_admin());

drop policy if exists chat_audit_logs_insert on public.chat_audit_logs;
create policy chat_audit_logs_insert on public.chat_audit_logs
  for insert to authenticated
  with check (false); -- only security definer function writes

-- ---------------------------------------------------------------------------
-- Realtime
-- ---------------------------------------------------------------------------
do $$
begin
  begin
    alter publication supabase_realtime add table public.chat_messages;
  exception when duplicate_object then null;
  end;
  begin
    alter publication supabase_realtime add table public.chat_message_reactions;
  exception when duplicate_object then null;
  end;
end;
$$;

-- ---------------------------------------------------------------------------
-- Grants (table privileges; RLS still applies)
-- ---------------------------------------------------------------------------
grant select on public.chat_channels to authenticated;
grant select, insert, update on public.chat_messages to authenticated;
grant select, insert, delete on public.chat_message_reactions to authenticated;
grant select, insert, update, delete on public.chat_channel_reads to authenticated;
grant select, insert, update on public.chat_reports to authenticated;
grant select, insert, update, delete on public.chat_user_mutes to authenticated;
grant select on public.chat_audit_logs to authenticated;

-- service_role full access for edge functions / maintenance
grant all on public.chat_channels to service_role;
grant all on public.chat_messages to service_role;
grant all on public.chat_message_reactions to service_role;
grant all on public.chat_channel_reads to service_role;
grant all on public.chat_reports to service_role;
grant all on public.chat_user_mutes to service_role;
grant all on public.chat_audit_logs to service_role;

```


========== FILE: supabase/migrations/0089b_chat_is_muted_after_table_fix.sql ==========
```sql
-- Fix: ensure chat_is_muted exists only after chat_user_mutes table.
-- Safe to re-run. Use this if 0089 failed mid-way on chat_is_muted.

create table if not exists public.chat_user_mutes (
  user_id uuid primary key references auth.users (id) on delete cascade,
  muted_until timestamptz not null,
  reason text not null default '',
  muted_by uuid not null references auth.users (id) on delete cascade,
  created_at timestamptz not null default now()
);

create index if not exists chat_user_mutes_until_idx
  on public.chat_user_mutes (muted_until);

create or replace function public.chat_is_muted(p_user_id uuid default auth.uid())
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
  select exists (
    select 1 from public.chat_user_mutes m
    where m.user_id = coalesce(p_user_id, auth.uid())
      and m.muted_until > now()
  );
$$;

revoke all on function public.chat_is_muted(uuid) from public, anon;
grant execute on function public.chat_is_muted(uuid) to authenticated, service_role;

```


========== FILE: supabase/migrations/0090_chat_voice_storage_and_push.sql ==========
```sql
-- V1.10.0 / V1.10.2 — Announcement push idempotency for Community Chat
-- Media (images + voice) is stored exclusively on ImageKit.io via `imagekit-auth`.
-- This migration does NOT create Supabase Storage buckets.

-- ---------------------------------------------------------------------------
-- Idempotent push / in-app fan-out for announcement messages
-- ---------------------------------------------------------------------------
create table if not exists public.chat_push_dedupe (
  message_id uuid primary key references public.chat_messages (id) on delete cascade,
  channel_id text not null,
  enqueued_at timestamptz not null default now(),
  actor_id uuid references auth.users (id) on delete set null
);

alter table public.chat_push_dedupe enable row level security;

drop policy if exists chat_push_dedupe_admin_select on public.chat_push_dedupe;
create policy chat_push_dedupe_admin_select on public.chat_push_dedupe
  for select to authenticated
  using (public.is_admin());

drop policy if exists chat_push_dedupe_no_insert on public.chat_push_dedupe;
create policy chat_push_dedupe_no_insert on public.chat_push_dedupe
  for insert to authenticated
  with check (false);

grant select on public.chat_push_dedupe to authenticated;
grant all on public.chat_push_dedupe to service_role;

/**
 * Enqueue announcement alert once per message_id.
 * Requires admin. message must be in announcements and not deleted.
 */
create or replace function public.chat_enqueue_announcement_push(p_message_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  v_msg public.chat_messages%rowtype;
  v_title_gu text;
  v_title_en text;
  v_body_gu text;
  v_body_en text;
  v_count int := 0;
begin
  if auth.uid() is null or not public.is_admin() then
    raise exception 'Admin access required';
  end if;

  select * into v_msg from public.chat_messages where id = p_message_id;
  if not found then
    return jsonb_build_object('enqueued', false, 'reason', 'not_found');
  end if;
  if v_msg.channel_id is distinct from 'announcements' then
    return jsonb_build_object('enqueued', false, 'reason', 'not_announcements');
  end if;
  if v_msg.is_deleted then
    return jsonb_build_object('enqueued', false, 'reason', 'deleted');
  end if;

  begin
    insert into public.chat_push_dedupe (message_id, channel_id, actor_id)
    values (p_message_id, v_msg.channel_id, auth.uid());
  exception when unique_violation then
    return jsonb_build_object('enqueued', false, 'reason', 'already_sent');
  end;

  if v_msg.message_type = 'urgent_notice' then
    v_title_gu := 'તાત્કાલિક જાહેરાત';
    v_title_en := 'Urgent announcement';
  else
    v_title_gu := 'નવી જાહેરાત';
    v_title_en := 'New announcement';
  end if;
  v_body_gu := left(coalesce(nullif(trim(v_msg.content), ''), 'અજમેરી સમાજ ચર્ચા'), 160);
  v_body_en := left(coalesce(nullif(trim(v_msg.content), ''), 'Ajmeri Samaj Chat'), 160);

  insert into public.notifications (recipient_profile_id, title_gu, title_en, body_gu, body_en)
  select p.id, v_title_gu, v_title_en, v_body_gu, v_body_en
  from public.profiles p
  where p.is_active = true
    and p.role in ('member', 'sub_admin', 'super_admin')
    and p.id is distinct from auth.uid()
  limit 2000;

  get diagnostics v_count = row_count;

  return jsonb_build_object(
    'enqueued', true,
    'message_id', p_message_id,
    'notifications', v_count,
    'deep_link', '/?chat=announcements&message=' || p_message_id::text
  );
end;
$$;

revoke all on function public.chat_enqueue_announcement_push(uuid) from public, anon;
grant execute on function public.chat_enqueue_announcement_push(uuid) to authenticated, service_role;

```


========== FILE: src/modules/chat/types.ts ==========
```ts
/** Community Group Chat — V1.10.0-alpha.1 type definitions */

export type ChatChannelId = 'announcements' | 'general';

export type ChatPostPermission = 'admin_only' | 'all_members';

export type ChatMessageType = 'text' | 'voice' | 'image' | 'urgent_notice';

export type ChatNoticeStatus = 'active' | 'resolved' | 'expired';

export type ChatReportStatus = 'pending' | 'reviewed' | 'dismissed';

export type UrgentNoticeCategory =
  | 'mayyat'
  | 'ziyarat_chehlum'
  | 'samaj_meeting'
  | 'blood_urgent';

/** Structured payload for urgent_notice cards. Phone is never auto-filled from directory. */
export interface UrgentNoticePayload {
  category: UrgentNoticeCategory;
  /** Explicit consent flag — must be true before contact number is shown / shared */
  show_contact_phone: boolean;
  contact_phone?: string | null;
  contact_label?: string | null;
  map_url?: string | null;
  note_gu?: string | null;
  note_en?: string | null;

  // mayyat
  deceased_name?: string | null;
  deceased_person_id?: string | null;
  age?: number | null;
  father_or_husband_name?: string | null;
  area_or_village?: string | null;
  janaza_time?: string | null;
  janaza_namaz_preset?: 'zohar' | 'asar' | 'maghrib' | 'custom' | null;
  kabrastan?: string | null;
  home_address?: string | null;

  // ziyarat_chehlum
  marhum_name?: string | null;
  event_subtype?: 'ziyarat' | 'chehlum' | null;
  event_date?: string | null;
  time_window?: string | null;
  venue?: string | null;

  // samaj_meeting
  meeting_title?: string | null;
  agenda?: string | null;
  target_audience?: 'all_members' | 'karobari' | 'youth' | null;
  meeting_date?: string | null;
  meeting_time?: string | null;

  // blood_urgent
  patient_name?: string | null;
  blood_group?: 'A+' | 'A-' | 'B+' | 'B-' | 'O+' | 'O-' | 'AB+' | 'AB-' | null;
  hospital_name?: string | null;
  hospital_city?: string | null;
  units_required?: number | null;
}

export interface ChatChannel {
  id: ChatChannelId | string;
  slug: string;
  title_gu: string;
  title_en: string;
  description_gu: string;
  description_en: string;
  post_permission: ChatPostPermission;
  slow_mode_seconds: number;
  is_active: boolean;
  sort_order: number;
  created_at: string;
}

export interface ChatMessage {
  id: string;
  channel_id: string;
  sender_auth_id: string;
  sender_person_id: string | null;
  message_type: ChatMessageType;
  content: string;
  media_url: string | null;
  media_duration_sec: number | null;
  notice_payload: UrgentNoticePayload | null;
  notice_status: ChatNoticeStatus;
  expires_at: string | null;
  reply_to_id: string | null;
  is_pinned: boolean;
  is_deleted: boolean;
  edited_at: string | null;
  created_at: string;
}

/** Message enriched with sender display fields for the feed */
export interface ChatMessageWithSender extends ChatMessage {
  sender_display_name: string;
  sender_person_code: string | null;
  sender_area: string | null;
  sender_is_admin: boolean;
  reply_preview?: {
    id: string;
    content: string;
    sender_display_name: string;
    message_type: ChatMessageType;
  } | null;
  reaction_summary?: ChatReactionSummary[];
}

export interface ChatReactionSummary {
  emoji: string;
  count: number;
  reacted_by_me: boolean;
}

export interface ChatChannelUnread {
  channel: ChatChannel;
  unread_count: number;
  last_read_at: string | null;
}

export interface ChatReport {
  id: string;
  message_id: string;
  reported_by: string;
  reason: string;
  status: ChatReportStatus;
  reviewed_by: string | null;
  created_at: string;
}

export interface SendMessagePayload {
  channel_id: string;
  message_type: ChatMessageType;
  content: string;
  media_url?: string | null;
  media_duration_sec?: number | null;
  notice_payload?: UrgentNoticePayload | null;
  notice_status?: ChatNoticeStatus;
  expires_at?: string | null;
  reply_to_id?: string | null;
  sender_person_id?: string | null;
}

export interface AdminUrgentNoticeUpdate {
  notice_payload?: UrgentNoticePayload;
  notice_status?: ChatNoticeStatus;
  content?: string;
  expires_at?: string | null;
}

export type ChatAuditAction =
  | 'delete_message'
  | 'pin_message'
  | 'unpin_message'
  | 'mute_user'
  | 'unmute_user'
  | 'slow_mode'
  | 'resolve_report'
  | 'dismiss_report'
  | 'correct_notice'
  | 'resolve_notice';

```


========== FILE: src/modules/chat/chatService.ts ==========
```ts
/**
 * Community Group Chat service layer — V1.10.0-alpha.1
 * Matches rulesService.ts patterns: requireClient(), throw on error, typed returns.
 */
import { supabase } from '../../lib/supabase';
import { uploadToImageKit, validateImageFile, validateVoiceBlob } from '../../shared/imagekit';
import type {
  AdminUrgentNoticeUpdate,
  ChatChannel,
  ChatChannelId,
  ChatChannelUnread,
  ChatMessage,
  ChatMessageWithSender,
  ChatReactionSummary,
  ChatReport,
  SendMessagePayload,
} from './types';

function requireClient() {
  if (!supabase) throw new Error('Supabase is not configured.');
  return supabase;
}

async function actorId(): Promise<string | null> {
  const { data } = await requireClient().auth.getUser();
  return data.user?.id ?? null;
}

/** Build a human-readable display name from persons columns or profile fallback. */
function buildDisplayName(row: Record<string, unknown>): string {
  const firstGu = (row.first_name_gu as string | null)?.trim();
  const lastGu = (row.last_name_gu as string | null)?.trim();
  const firstEn = (row.first_name_en as string | null)?.trim();
  const lastEn = (row.last_name_en as string | null)?.trim();
  const profileName = (row.profile_display_name as string | null)?.trim();

  if (firstGu || lastGu) return [firstGu, lastGu].filter(Boolean).join(' ');
  if (firstEn || lastEn) return [firstEn, lastEn].filter(Boolean).join(' ');
  if (profileName) return profileName;
  return 'Member';
}

function mapMessageRow(row: Record<string, unknown>, myUserId: string | null): ChatMessageWithSender {
  const reactionsRaw = (row.reactions as Array<{ emoji: string; user_id: string }> | null) ?? [];
  const reactionMap = new Map<string, { count: number; reacted_by_me: boolean }>();
  for (const r of reactionsRaw) {
    const cur = reactionMap.get(r.emoji) ?? { count: 0, reacted_by_me: false };
    cur.count += 1;
    if (myUserId && r.user_id === myUserId) cur.reacted_by_me = true;
    reactionMap.set(r.emoji, cur);
  }
  const reaction_summary: ChatReactionSummary[] = Array.from(reactionMap.entries()).map(
    ([emoji, v]) => ({ emoji, count: v.count, reacted_by_me: v.reacted_by_me }),
  );

  const reply = row.reply as Record<string, unknown> | null | undefined;

  return {
    id: row.id as string,
    channel_id: row.channel_id as string,
    sender_auth_id: row.sender_auth_id as string,
    sender_person_id: (row.sender_person_id as string | null) ?? null,
    message_type: row.message_type as ChatMessageWithSender['message_type'],
    content: (row.content as string) ?? '',
    media_url: (row.media_url as string | null) ?? null,
    media_duration_sec: (row.media_duration_sec as number | null) ?? null,
    notice_payload: (row.notice_payload as ChatMessageWithSender['notice_payload']) ?? null,
    notice_status: (row.notice_status as ChatMessageWithSender['notice_status']) ?? 'active',
    expires_at: (row.expires_at as string | null) ?? null,
    reply_to_id: (row.reply_to_id as string | null) ?? null,
    is_pinned: Boolean(row.is_pinned),
    is_deleted: Boolean(row.is_deleted),
    edited_at: (row.edited_at as string | null) ?? null,
    created_at: row.created_at as string,
    sender_display_name: buildDisplayName(row),
    sender_person_code: (row.person_code as string | null) ?? null,
    sender_area: (row.area_label as string | null) ?? null,
    sender_is_admin: Boolean(row.sender_is_admin),
    reply_preview: reply
      ? {
          id: reply.id as string,
          content: (reply.content as string) ?? '',
          sender_display_name: (reply.reply_sender_name as string) ?? 'Member',
          message_type: (reply.message_type as ChatMessageWithSender['message_type']) ?? 'text',
        }
      : null,
    reaction_summary,
  };
}

// ---------------------------------------------------------------------------
// Channels & unread
// ---------------------------------------------------------------------------

export async function fetchChannelsWithUnread(): Promise<ChatChannelUnread[]> {
  const db = requireClient();
  const uid = await actorId();
  if (!uid) throw new Error('Authentication required');

  const { data: channels, error: chErr } = await db
    .from('chat_channels')
    .select('*')
    .eq('is_active', true)
    .order('sort_order', { ascending: true });
  if (chErr) throw chErr;

  const { data: reads, error: readErr } = await db
    .from('chat_channel_reads')
    .select('channel_id, last_read_at')
    .eq('user_id', uid);
  if (readErr) throw readErr;

  const readMap = new Map(
    (reads ?? []).map((r) => [r.channel_id as string, r.last_read_at as string]),
  );

  const result: ChatChannelUnread[] = [];
  for (const ch of channels ?? []) {
    const lastRead = readMap.get(ch.id as string) ?? null;
    let unread_count = 0;

    let q = db
      .from('chat_messages')
      .select('id', { count: 'exact', head: true })
      .eq('channel_id', ch.id)
      .eq('is_deleted', false);
    if (lastRead) {
      q = q.gt('created_at', lastRead);
    }
    const { count, error: cErr } = await q;
    if (cErr) throw cErr;
    unread_count = count ?? 0;

    result.push({
      channel: ch as ChatChannel,
      unread_count,
      last_read_at: lastRead,
    });
  }
  return result;
}

export async function markChannelRead(channelId: string): Promise<void> {
  const db = requireClient();
  const uid = await actorId();
  if (!uid) throw new Error('Authentication required');

  const { error } = await db.from('chat_channel_reads').upsert(
    {
      user_id: uid,
      channel_id: channelId,
      last_read_at: new Date().toISOString(),
    },
    { onConflict: 'user_id,channel_id' },
  );
  if (error) throw error;
}

// ---------------------------------------------------------------------------
// Messages
// ---------------------------------------------------------------------------

const MESSAGE_SELECT = `
  id, channel_id, sender_auth_id, sender_person_id, message_type, content,
  media_url, media_duration_sec, notice_payload, notice_status, expires_at,
  reply_to_id, is_pinned, is_deleted, edited_at, created_at,
  persons:sender_person_id (
    first_name_gu, first_name_en, last_name_gu, last_name_en, person_code
  ),
  chat_message_reactions (
    emoji, user_id
  )
`;

export async function fetchMessages(
  channelId: string,
  limit = 50,
  beforeTimestamp?: string,
): Promise<ChatMessageWithSender[]> {
  const db = requireClient();
  const uid = await actorId();

  let q = db
    .from('chat_messages')
    .select(MESSAGE_SELECT)
    .eq('channel_id', channelId)
    .eq('is_deleted', false)
    .order('created_at', { ascending: false })
    .limit(limit);

  if (beforeTimestamp) {
    q = q.lt('created_at', beforeTimestamp);
  }

  const { data, error } = await q;
  if (error) throw error;

  const rowsRaw = data ?? [];
  const senderIds = Array.from(
    new Set(rowsRaw.map((r) => (r as { sender_auth_id: string }).sender_auth_id).filter(Boolean)),
  );

  // Enrich sender role / display_name from profiles (separate query; no FK embed required)
  const profileMap = new Map<string, { display_name: string | null; role: string | null }>();
  if (senderIds.length) {
    const { data: profiles, error: pErr } = await db
      .from('profiles')
      .select('id, display_name, role')
      .in('id', senderIds);
    if (pErr) throw pErr;
    for (const p of profiles ?? []) {
      profileMap.set(p.id as string, {
        display_name: (p.display_name as string | null) ?? null,
        role: (p.role as string | null) ?? null,
      });
    }
  }

  const rows = rowsRaw.map((raw) => {
    const r = raw as Record<string, unknown>;
    const person = r.persons as Record<string, unknown> | null;
    const profile = profileMap.get(r.sender_auth_id as string);
    const reactions = (r.chat_message_reactions as Array<{ emoji: string; user_id: string }>) ?? [];

    return mapMessageRow(
      {
        ...r,
        first_name_gu: person?.first_name_gu,
        first_name_en: person?.first_name_en,
        last_name_gu: person?.last_name_gu,
        last_name_en: person?.last_name_en,
        person_code: person?.person_code,
        profile_display_name: profile?.display_name,
        sender_is_admin: profile?.role === 'super_admin' || profile?.role === 'sub_admin',
        reactions,
      },
      uid,
    );
  });

  // Oldest → newest for UI feed
  return rows.reverse();
}

export async function sendMessage(payload: SendMessagePayload): Promise<ChatMessage> {
  const db = requireClient();
  const uid = await actorId();
  if (!uid) throw new Error('Authentication required');

  const insert = {
    channel_id: payload.channel_id,
    sender_auth_id: uid,
    sender_person_id: payload.sender_person_id ?? null,
    message_type: payload.message_type,
    content: payload.content ?? '',
    media_url: payload.media_url ?? null,
    media_duration_sec: payload.media_duration_sec ?? null,
    notice_payload: payload.notice_payload ?? null,
    notice_status: payload.notice_status ?? 'active',
    expires_at: payload.expires_at ?? null,
    reply_to_id: payload.reply_to_id ?? null,
  };

  const { data, error } = await db.from('chat_messages').insert(insert).select('*').single();
  if (error) throw error;
  return data as ChatMessage;
}

export async function editOwnMessage(messageId: string, newContent: string): Promise<ChatMessage> {
  const db = requireClient();
  const { data, error } = await db
    .from('chat_messages')
    .update({ content: newContent })
    .eq('id', messageId)
    .select('*')
    .single();
  if (error) throw error;
  return data as ChatMessage;
}

// ---------------------------------------------------------------------------
// Reactions
// ---------------------------------------------------------------------------

export async function toggleReaction(messageId: string, emoji: string): Promise<{ added: boolean }> {
  const db = requireClient();
  const uid = await actorId();
  if (!uid) throw new Error('Authentication required');

  const { data: existing } = await db
    .from('chat_message_reactions')
    .select('emoji')
    .eq('message_id', messageId)
    .eq('user_id', uid)
    .eq('emoji', emoji)
    .maybeSingle();

  if (existing) {
    const { error } = await db
      .from('chat_message_reactions')
      .delete()
      .eq('message_id', messageId)
      .eq('user_id', uid)
      .eq('emoji', emoji);
    if (error) throw error;
    return { added: false };
  }

  const { error } = await db.from('chat_message_reactions').insert({
    message_id: messageId,
    user_id: uid,
    emoji,
  });
  if (error) throw error;
  return { added: true };
}

// ---------------------------------------------------------------------------
// Reports
// ---------------------------------------------------------------------------

export async function reportMessage(messageId: string, reason: string): Promise<ChatReport> {
  const db = requireClient();
  const uid = await actorId();
  if (!uid) throw new Error('Authentication required');

  const { data, error } = await db
    .from('chat_reports')
    .insert({
      message_id: messageId,
      reported_by: uid,
      reason: reason || '',
    })
    .select('*')
    .single();
  if (error) throw error;
  return data as ChatReport;
}

// ---------------------------------------------------------------------------
// Admin actions (each writes chat_audit_logs via chat_write_audit)
// ---------------------------------------------------------------------------

async function writeAudit(
  action: string,
  targetMessageId?: string | null,
  targetUserId?: string | null,
  metadata: Record<string, unknown> = {},
) {
  const db = requireClient();
  const { error } = await db.rpc('chat_write_audit', {
    p_action: action,
    p_target_message_id: targetMessageId ?? null,
    p_target_user_id: targetUserId ?? null,
    p_metadata: metadata,
  });
  if (error) throw error;
}

export async function adminUpdateUrgentNotice(
  messageId: string,
  updates: AdminUrgentNoticeUpdate,
): Promise<ChatMessage> {
  const db = requireClient();
  const payload: Record<string, unknown> = {};
  if (updates.notice_payload !== undefined) payload.notice_payload = updates.notice_payload;
  if (updates.notice_status !== undefined) payload.notice_status = updates.notice_status;
  if (updates.content !== undefined) payload.content = updates.content;
  if (updates.expires_at !== undefined) payload.expires_at = updates.expires_at;
  payload.edited_at = new Date().toISOString();

  const { data, error } = await db
    .from('chat_messages')
    .update(payload)
    .eq('id', messageId)
    .eq('message_type', 'urgent_notice')
    .select('*')
    .single();
  if (error) throw error;

  const action =
    updates.notice_status === 'resolved' ? 'resolve_notice' : 'correct_notice';
  await writeAudit(action, messageId, null, { updates });
  return data as ChatMessage;
}

export async function adminTogglePin(messageId: string, isPinned: boolean): Promise<void> {
  const db = requireClient();
  const { error } = await db
    .from('chat_messages')
    .update({ is_pinned: isPinned })
    .eq('id', messageId);
  if (error) throw error;
  await writeAudit(isPinned ? 'pin_message' : 'unpin_message', messageId);
}

export async function adminDeleteMessage(messageId: string): Promise<void> {
  const db = requireClient();
  const { error } = await db
    .from('chat_messages')
    .update({ is_deleted: true, media_url: null })
    .eq('id', messageId);
  if (error) throw error;
  await writeAudit('delete_message', messageId);
}

export async function adminMuteUser(
  userId: string,
  hours: number,
  reason: string,
): Promise<void> {
  const db = requireClient();
  const uid = await actorId();
  if (!uid) throw new Error('Authentication required');

  const mutedUntil = new Date(Date.now() + hours * 60 * 60 * 1000).toISOString();
  const { error } = await db.from('chat_user_mutes').upsert(
    {
      user_id: userId,
      muted_until: mutedUntil,
      reason: reason || '',
      muted_by: uid,
    },
    { onConflict: 'user_id' },
  );
  if (error) throw error;
  await writeAudit('mute_user', null, userId, { hours, reason, muted_until: mutedUntil });
}

export async function adminUnmuteUser(userId: string): Promise<void> {
  const db = requireClient();
  const { error } = await db.from('chat_user_mutes').delete().eq('user_id', userId);
  if (error) throw error;
  await writeAudit('unmute_user', null, userId);
}

export async function adminSetSlowMode(channelId: string, seconds: number): Promise<void> {
  const db = requireClient();
  const { error } = await db
    .from('chat_channels')
    .update({ slow_mode_seconds: Math.max(0, seconds) })
    .eq('id', channelId);
  if (error) throw error;
  await writeAudit('slow_mode', null, null, { channel_id: channelId, seconds });
}

export async function adminResolveReport(
  reportId: string,
  status: 'reviewed' | 'dismissed',
): Promise<void> {
  const db = requireClient();
  const uid = await actorId();
  const { error } = await db
    .from('chat_reports')
    .update({ status, reviewed_by: uid })
    .eq('id', reportId);
  if (error) throw error;
  await writeAudit(status === 'reviewed' ? 'resolve_report' : 'dismiss_report', null, null, {
    report_id: reportId,
  });
}

// ---------------------------------------------------------------------------
// Realtime subscription
// ---------------------------------------------------------------------------

export type ChannelSubscriptionHandlers = {
  onInsert?: (msg: ChatMessage) => void;
  onUpdate?: (msg: ChatMessage) => void;
  onReactionChange?: (payload: { message_id: string; event: 'INSERT' | 'DELETE' }) => void;
};

export function subscribeToChannel(
  channelId: string,
  handlers: ChannelSubscriptionHandlers,
): () => void {
  const db = requireClient();

  const msgChannel = db
    .channel(`chat-messages:${channelId}`)
    .on(
      'postgres_changes',
      {
        event: 'INSERT',
        schema: 'public',
        table: 'chat_messages',
        filter: `channel_id=eq.${channelId}`,
      },
      (payload) => {
        handlers.onInsert?.(payload.new as ChatMessage);
      },
    )
    .on(
      'postgres_changes',
      {
        event: 'UPDATE',
        schema: 'public',
        table: 'chat_messages',
        filter: `channel_id=eq.${channelId}`,
      },
      (payload) => {
        handlers.onUpdate?.(payload.new as ChatMessage);
      },
    )
    .subscribe();

  const reactionChannel = db
    .channel(`chat-reactions:${channelId}`)
    .on(
      'postgres_changes',
      {
        event: '*',
        schema: 'public',
        table: 'chat_message_reactions',
      },
      (payload) => {
        const row = (payload.new ?? payload.old) as { message_id?: string } | null;
        if (!row?.message_id) return;
        handlers.onReactionChange?.({
          message_id: row.message_id,
          event: payload.eventType as 'INSERT' | 'DELETE',
        });
      },
    )
    .subscribe();

  return () => {
    void db.removeChannel(msgChannel);
    void db.removeChannel(reactionChannel);
  };
}

/** Convenience: fetch a single channel by id */
export async function fetchChannel(channelId: ChatChannelId | string): Promise<ChatChannel | null> {
  const db = requireClient();
  const { data, error } = await db
    .from('chat_channels')
    .select('*')
    .eq('id', channelId)
    .eq('is_active', true)
    .maybeSingle();
  if (error) throw error;
  return (data as ChatChannel) ?? null;
}

// ---------------------------------------------------------------------------
// Media: ImageKit only (same helper as business / events / persons)
// ---------------------------------------------------------------------------

export { validateImageFile };

export async function uploadChatImage(file: File): Promise<string> {
  const err = validateImageFile(file);
  if (err) throw new Error(err);
  // Folder matches other modules: ajmeri/<feature>
  return uploadToImageKit(file, 'ajmeri/chat-media', { kind: 'image' });
}

/** Display URL — ImageKit returns absolute CDN URLs. */
export async function getChatImageUrl(mediaUrl: string): Promise<string> {
  return mediaUrl || '';
}

const VOICE_MAX_SEC = 60;

export async function uploadChatVoice(
  blob: Blob,
  durationSec: number,
): Promise<{ url: string; duration: number }> {
  if (durationSec > VOICE_MAX_SEC) throw new Error('Voice note must be 60 seconds or less.');
  const err = validateVoiceBlob(blob, durationSec);
  if (err) throw new Error(err);

  const ext = blob.type.includes('mp4') ? 'mp4' : blob.type.includes('mpeg') ? 'mp3' : 'webm';
  const url = await uploadToImageKit(blob, 'ajmeri/chat-voice', {
    kind: 'audio',
    fileName: `voice-${Date.now()}.${ext}`,
  });
  return { url, duration: Math.min(Math.round(durationSec), VOICE_MAX_SEC) };
}

/** Voice notes are public ImageKit CDN URLs (no signed storage). */
export async function getVoiceSignedUrl(storagePath: string): Promise<string> {
  return storagePath || '';
}

export async function sendImageMessage(
  channelId: string,
  file: File,
  replyToId?: string | null,
): Promise<ChatMessage> {
  const url = await uploadChatImage(file);
  return sendMessage({
    channel_id: channelId,
    message_type: 'image',
    content: '',
    media_url: url,
    reply_to_id: replyToId ?? null,
  });
}

export async function sendVoiceMessage(
  channelId: string,
  blob: Blob,
  durationSec: number,
  replyToId?: string | null,
): Promise<ChatMessage> {
  const { url, duration } = await uploadChatVoice(blob, durationSec);
  return sendMessage({
    channel_id: channelId,
    message_type: 'voice',
    content: '',
    media_url: url,
    media_duration_sec: duration,
    reply_to_id: replyToId ?? null,
  });
}

// ---------------------------------------------------------------------------
// Announcement push (idempotent by message_id)
// ---------------------------------------------------------------------------

export async function enqueueAnnouncementPush(messageId: string): Promise<{ enqueued: boolean; reason?: string }> {
  const db = requireClient();
  const { data, error } = await db.rpc('chat_enqueue_announcement_push', { p_message_id: messageId });
  if (error) throw error;
  const row = data as { enqueued?: boolean; reason?: string } | null;
  return { enqueued: !!row?.enqueued, reason: row?.reason };
}

// ---------------------------------------------------------------------------
// Moderation helpers
// ---------------------------------------------------------------------------

export async function fetchPinnedMessages(channelId: string): Promise<ChatMessageWithSender[]> {
  const rows = await fetchMessages(channelId, 20);
  return rows.filter((m) => m.is_pinned && !m.is_deleted);
}

export async function listPendingReports(limit = 30): Promise<ChatReport[]> {
  const db = requireClient();
  const { data, error } = await db
    .from('chat_reports')
    .select('*')
    .eq('status', 'pending')
    .order('created_at', { ascending: false })
    .limit(limit);
  if (error) throw error;
  return (data ?? []) as ChatReport[];
}

```
