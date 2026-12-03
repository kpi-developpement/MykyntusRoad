"use client";

import { useEffect, useMemo, useState } from "react";
import { AnimatePresence, motion, useReducedMotion } from "motion/react";
import { CheckCheck, CircleCheck, CircleDashed, Hourglass, Inbox, Layers, Search, Send, UserMinus, Users } from "lucide-react";
import { Avatar1 } from "@/shared/components/avatar/Avatar1/Avatar1";
import { Checkbox1 } from "@/shared/components/checkbox/Checkbox1/Checkbox1";
import { useConfirm } from "@/shared/components/confirm/ConfirmProvider/ConfirmProvider";
import { FlagBadge } from "@/shared/components/flag/FlagBadge/FlagBadge";
import { Surface } from "@/shared/components/surface/Surface/Surface";
import { useToast } from "@/shared/components/toast/ToastProvider/ToastProvider";
import { useFlags } from "@/shared/hooks/useFlags";
import { dossierService } from "@/shared/services/dossierService";
import { teamService } from "@/shared/services/teamService";
import type { DossierCriteria, DossierRow, PiloteLoad, Team } from "@/shared/types";
import { cn } from "@/shared/utils/cn";
import { formatDateLong } from "@/shared/utils/date";

type Progress = "UNTOUCHED" | "IN_PROGRESS" | "DONE";
/** Whose dossiers: everybody, the ones without pilot, or one pilot (username). */
export type ReassignSource = "ALL" | "NONE" | string;

const PROGRESS: { value: Progress; label: string; icon: typeof CircleDashed; tone: string }[] = [
  { value: "UNTOUCHED", label: "Non touchés", icon: CircleDashed, tone: "bg-slate-800 text-white ring-slate-800" },
  { value: "IN_PROGRESS", label: "En cours", icon: Hourglass, tone: "bg-amber-500 text-white ring-amber-500" },
  { value: "DONE", label: "Traités", icon: CircleCheck, tone: "bg-emerald-600 text-white ring-emerald-600" },
];
const PROGRESS_PILL: Record<Progress, string> = {
  UNTOUCHED: "bg-slate-100 text-slate-600 ring-slate-200",
  IN_PROGRESS: "bg-amber-50 text-amber-700 ring-amber-200",
  DONE: "bg-emerald-50 text-emerald-700 ring-emerald-200",
};
const PAGE = 500;
const EMPTY: Set<number> = new Set();

interface Row {
  id: number;
  idExterne: string;
  flags: string[];
  pilot: string | null;
  progress: Progress;
}

interface ReassignPanelProps {
  team: Team;
  /** Scope of the dispatch page (date, flags, file). */
  criteria: DossierCriteria;
  pilotes: PiloteLoad[];
  /** Changes when the page reloads (after a dispatch, a transfer...). */
  token: number;
  /** Pilot chosen from his card ("Choisir ses dossiers"). */
  source: ReassignSource;
  onSourceChange: (source: ReassignSource) => void;
  onChanged: () => void;
}

const nameOf = (p: { fullName: string | null; username: string }) => p.fullName || p.username;

/**
 * Take dossiers back and give them out again, by hand: every dossier of the date with its pilot and its
 * progress (untouched by default), pick some (or all), then give them to one pilot or share them
 * between several (equal remaining work, each kind of flag spread), or take their pilot away.
 */
export function ReassignPanel({ team, criteria, pilotes, token, source, onSourceChange, onChanged }: ReassignPanelProps) {
  const toast = useToast();
  const confirm = useConfirm();
  const reduce = useReducedMotion();
  const { byCode } = useFlags();
  const [progress, setProgress] = useState<Progress[]>(["UNTOUCHED"]);
  const [rows, setRows] = useState<Row[] | null>(null);
  const [q, setQ] = useState("");
  // the selection belongs to one scope (date, pilot): another scope starts with an empty one
  const scopeKey = JSON.stringify([criteria, source]);
  const [selection, setSelection] = useState<{ key: string; ids: Set<number> }>({ key: "", ids: new Set() });
  const picked = selection.key === scopeKey ? selection.ids : EMPTY;
  const setPicked = (update: Set<number> | ((prev: Set<number>) => Set<number>)) =>
    setSelection((prev) => {
      const base = prev.key === scopeKey ? prev.ids : EMPTY;
      return { key: scopeKey, ids: typeof update === "function" ? update(base) : update };
    });
  const [targets, setTargets] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const section = team === "SECURISATION" ? "SECURISATION" : "J";

  // every dossier of the scope, with its progress (one request per progress state, all pages)
  useEffect(() => {
    let cancelled = false;
    (async () => {
      const all: Row[] = [];
      for (const state of ["UNTOUCHED", "IN_PROGRESS", "DONE"] as Progress[]) {
        for (let page = 0; ; page++) {
          const res = await dossierService.search({
            ...criteria,
            filters: [...criteria.filters, { key: `status:${section}`, values: [state] }],
            page,
            size: PAGE,
          });
          for (const r of res.rows.content as DossierRow[]) {
            all.push({ id: r.id, idExterne: r.idExterne, flags: r.flags, pilot: (team === "SECURISATION" ? r.assignedTo : r.assignedJ) ?? null, progress: state });
          }
          if (page + 1 >= res.rows.totalPages) break;
        }
      }
      if (!cancelled) setRows(all);
    })().catch((e: Error) => !cancelled && toast.error("Chargement impossible", e.message));
    return () => {
      cancelled = true;
    };
  }, [criteria, token, section, team, toast]);

  const active = useMemo(() => pilotes.filter((p) => p.active), [pilotes]);
  const names = useMemo(() => new Map(pilotes.map((p) => [p.username, nameOf(p)])), [pilotes]);

  const ofSource = useMemo(
    () => (rows ?? []).filter((r) => (source === "ALL" ? true : source === "NONE" ? r.pilot === null : r.pilot === source)),
    [rows, source],
  );
  const shown = useMemo(() => {
    const text = q.trim().toLowerCase();
    return ofSource.filter((r) => progress.includes(r.progress) && (!text || r.idExterne.toLowerCase().includes(text)));
  }, [ofSource, progress, q]);
  const countBy = (s: ReassignSource) =>
    (rows ?? []).filter((r) => progress.includes(r.progress) && (s === "ALL" || (s === "NONE" ? r.pilot === null : r.pilot === s))).length;

  const allShown = shown.length > 0 && shown.every((r) => picked.has(r.id));
  const someShown = shown.some((r) => picked.has(r.id));

  function toggle(id: number) {
    setPicked((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  function toggleAll() {
    setPicked((prev) => {
      const next = new Set(prev);
      if (allShown) shown.forEach((r) => next.delete(r.id));
      else shown.forEach((r) => next.add(r.id));
      return next;
    });
  }

  async function give() {
    const ids = [...picked];
    if (!ids.length || !targets.length) return;
    const who = targets.map((t) => names.get(t) ?? t);
    const ok = await confirm({
      title: targets.length === 1 ? `Donner ${ids.length} dossier(s) à ${who[0]} ?` : `Répartir ${ids.length} dossier(s) entre ${targets.length} pilotes ?`,
      tone: "primary",
      confirmLabel: targets.length === 1 ? "Donner" : "Répartir",
      cancelLabel: "Annuler",
      description:
        targets.length === 1
          ? "Ils quittent leur pilote actuel. Leurs saisies restent sur les dossiers."
          : `Entre ${who.join(", ")} : chacun finit avec la même charge restante, et chacun reçoit sa part de P1, P2, GEM… Les saisies restent sur les dossiers.`,
    });
    if (!ok) return;
    setBusy(true);
    try {
      const res =
        targets.length === 1 ? await teamService.assign(team, ids, targets[0]) : await teamService.spread(team, criteria, ids, targets);
      toast.success(`${res.moved} dossier(s) redonnés`, targets.length === 1 ? `À ${who[0]}` : `Entre ${who.join(", ")}`);
      setPicked(new Set());
      onChanged();
    } catch (e) {
      toast.error("Répartition impossible", e instanceof Error ? e.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  async function takeBack() {
    const ids = [...picked];
    if (!ids.length) return;
    const ok = await confirm({
      title: `Retirer le pilote de ${ids.length} dossier(s) ?`,
      confirmLabel: "Retirer",
      cancelLabel: "Annuler",
      description: "Ils repassent « sans pilote » : le prochain dispatch (Compléter) les répartira. Leurs saisies restent.",
    });
    if (!ok) return;
    setBusy(true);
    try {
      const res = await teamService.assign(team, ids, null);
      toast.success(`${res.moved} dossier(s) repris`, "Ils sont maintenant sans pilote");
      setPicked(new Set());
      onChanged();
    } catch (e) {
      toast.error("Reprise impossible", e instanceof Error ? e.message : undefined);
    } finally {
      setBusy(false);
    }
  }

  const sourceChips: { value: ReassignSource; label: string; avatar?: string }[] = [
    { value: "ALL", label: "Tous" },
    { value: "NONE", label: "Sans pilote" },
    // only the pilots who hold dossiers with this progress (and the one chosen)
    ...pilotes
      .filter((p) => (p.active || p.assigned > 0) && (source === p.username || countBy(p.username) > 0))
      .map((p) => ({ value: p.username, label: nameOf(p), avatar: nameOf(p) })),
  ];
  // receivers: least loaded first, with their remaining work
  const receivers = [...active].sort((a, b) => a.assigned - a.treated - (b.assigned - b.treated) || nameOf(a).localeCompare(nameOf(b)));

  return (
    <Surface as="section" spotlight id="reassign" className="mb-8 scroll-mt-24 overflow-visible rounded-[28px]" aria-label="Reprendre et redistribuer">
      {/* header */}
      <div className="flex flex-wrap items-start gap-4 rounded-t-[28px] bg-linear-to-r from-night via-brand-900 to-brand-700 px-5 py-4 text-white">
        <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-white/10 ring-1 ring-white/20">
          <Layers className="size-5 text-sky-300" />
        </span>
        <div className="min-w-0 flex-1">
          <h2 className="font-display text-lg font-semibold tracking-tight">Reprendre &amp; redistribuer</h2>
          <p className="text-xs leading-relaxed text-brand-100">
            {criteria.date ? `Dossiers du ${formatDateLong(criteria.date)}` : "Toutes dates"} · choisissez les dossiers (par pilote, non touchés…), puis à
            qui les donner : un pilote, ou plusieurs à parts égales.
          </p>
        </div>
        <span className="rounded-full bg-white/10 px-3 py-1 font-mono text-[11px] font-semibold tabular-nums ring-1 ring-white/15">
          {rows === null ? "…" : `${shown.length} affiché(s)`}
        </span>
      </div>

      <div className="space-y-3 p-4 sm:p-5">
        {/* 1. whose dossiers */}
        <div className="flex items-start gap-3">
          <span className="mt-2 w-24 shrink-0 font-mono text-[10px] font-medium tracking-[0.18em] text-slate-500 uppercase">Chez qui</span>
          <div className="flex flex-wrap gap-1.5">
            {sourceChips.map((c) => {
              const on = source === c.value;
              return (
                <button
                  key={c.value}
                  type="button"
                  aria-pressed={on}
                  onClick={() => onSourceChange(c.value)}
                  className={cn(
                    "group/src inline-flex h-9 items-center gap-2 rounded-xl pr-2.5 pl-1.5 text-xs font-semibold ring-1 transition-[translate,box-shadow,background-color,color] duration-300 ease-out-expo active:scale-95",
                    on
                      ? "bg-brand-600 text-white shadow-glow ring-brand-600"
                      : "bg-white text-slate-600 ring-slate-200 hover:-translate-y-0.5 hover:text-brand-800 hover:shadow-[0_10px_20px_-12px_rgb(37_72_234/0.5)] hover:ring-brand-200",
                  )}
                >
                  {c.avatar ? (
                    <Avatar1 name={c.avatar} size="sm" className="size-6 text-[10px]" />
                  ) : (
                    <span className={cn("grid size-6 place-items-center rounded-lg", on ? "bg-white/20" : "bg-slate-100")}>
                      {c.value === "ALL" ? <Users className="size-3.5" /> : <Inbox className="size-3.5" />}
                    </span>
                  )}
                  {c.label}
                  <span className={cn("rounded-md px-1.5 font-mono text-[10.5px] tabular-nums", on ? "bg-white/20" : "bg-slate-100 text-slate-500")}>
                    {rows === null ? "…" : countBy(c.value)}
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        {/* 2. progress + search */}
        <div className="flex flex-wrap items-center gap-3">
          <span className="w-24 shrink-0 font-mono text-[10px] font-medium tracking-[0.18em] text-slate-500 uppercase">Avancement</span>
          <div className="flex flex-wrap gap-1.5">
            {PROGRESS.map((p) => {
              const on = progress.includes(p.value);
              const Icon = p.icon;
              return (
                <button
                  key={p.value}
                  type="button"
                  aria-pressed={on}
                  onClick={() => setProgress((prev) => (on ? (prev.length > 1 ? prev.filter((v) => v !== p.value) : prev) : [...prev, p.value]))}
                  className={cn(
                    "group/pg inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-semibold ring-1 transition-[translate,background-color,color] duration-300 ease-out-expo active:scale-95",
                    on ? p.tone : "bg-white text-slate-600 ring-slate-200 hover:-translate-y-0.5 hover:ring-slate-300",
                  )}
                >
                  <Icon className="size-3.5 transition-transform duration-500 ease-spring group-hover/pg:rotate-[24deg]" />
                  {p.label}
                </button>
              );
            })}
          </div>
          <label className="ml-auto flex h-9 w-full items-center gap-2 rounded-xl bg-slate-100/80 px-3 text-sm text-slate-500 ring-1 ring-transparent transition focus-within:bg-white focus-within:ring-brand-300 sm:w-64">
            <Search className="size-4 shrink-0" />
            <input
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Filtrer un EPS…"
              aria-label="Filtrer par ID Externe"
              className="min-w-0 flex-1 bg-transparent text-slate-900 outline-none placeholder:text-slate-400"
            />
          </label>
        </div>

        {/* 3. the dossiers */}
        <div className="overflow-hidden rounded-2xl ring-1 ring-slate-200">
          <button
            type="button"
            role="checkbox"
            aria-checked={allShown ? true : someShown ? "mixed" : false}
            onClick={toggleAll}
            disabled={shown.length === 0}
            className="group flex w-full items-center gap-3 border-b border-slate-200 bg-slate-50 px-3 py-2.5 text-left text-xs font-semibold text-slate-600 transition-colors hover:bg-brand-50/60 disabled:opacity-50"
          >
            <Checkbox1 checked={allShown} indeterminate={!allShown && someShown} />
            {allShown ? "Tout désélectionner" : `Tout sélectionner (${shown.length})`}
            <span className="ml-auto font-mono text-[11px] text-slate-500 tabular-nums">{picked.size} sélectionné(s)</span>
          </button>
          <div className="scroll-thin max-h-[22rem] overflow-y-auto">
            {rows === null ? (
              <div className="space-y-2 p-3">
                {[0, 1, 2, 3].map((i) => (
                  <div key={i} className="skeleton h-9 rounded-xl" />
                ))}
              </div>
            ) : shown.length === 0 ? (
              <p className="px-4 py-10 text-center text-sm text-slate-500">Aucun dossier ici avec cet avancement.</p>
            ) : (
              shown.map((r) => {
                const on = picked.has(r.id);
                return (
                  <button
                    key={r.id}
                    type="button"
                    role="checkbox"
                    aria-checked={on}
                    onClick={() => toggle(r.id)}
                    style={{ contentVisibility: "auto", containIntrinsicSize: "auto 44px" }}
                    className={cn(
                      "group flex w-full items-center gap-3 border-b border-slate-100 px-3 py-2 text-left transition-colors last:border-0",
                      on ? "bg-brand-50/80" : "bg-white hover:bg-row-hover",
                    )}
                  >
                    <Checkbox1 checked={on} />
                    <span className="w-36 shrink-0 truncate font-mono text-[12.5px] font-semibold text-brand-700">{r.idExterne}</span>
                    <span className="flex min-w-0 flex-1 gap-1 overflow-hidden">
                      {r.flags.slice(0, 4).map((f) => (
                        <FlagBadge key={f} code={f} flag={byCode.get(f)} />
                      ))}
                    </span>
                    <span className={cn("hidden shrink-0 rounded-full px-2 py-0.5 text-[10.5px] font-semibold ring-1 sm:inline", PROGRESS_PILL[r.progress])}>
                      {PROGRESS.find((p) => p.value === r.progress)?.label}
                    </span>
                    <span className="flex w-40 shrink-0 items-center justify-end gap-1.5 truncate text-xs text-slate-600">
                      {r.pilot ? (
                        <>
                          <Avatar1 name={names.get(r.pilot) ?? r.pilot} size="sm" className="size-5 text-[9px]" />
                          <span className="truncate">{names.get(r.pilot) ?? r.pilot}</span>
                        </>
                      ) : (
                        <span className="text-slate-400 italic">sans pilote</span>
                      )}
                    </span>
                  </button>
                );
              })
            )}
          </div>
        </div>
      </div>

      {/* 4. who receives them: appears with the selection */}
      <AnimatePresence initial={false}>
        {picked.size > 0 && (
          <motion.div
            initial={reduce ? false : { opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            exit={reduce ? undefined : { opacity: 0, y: 14 }}
            transition={{ type: "spring", stiffness: 480, damping: 40 }}
            className="sticky bottom-3 z-20 mx-3 mb-3 flex flex-wrap items-center gap-3 rounded-2xl bg-linear-to-r from-night to-brand-800 p-3 text-white shadow-[0_24px_48px_-20px_rgb(11_19_71/0.8)] sm:mx-5"
          >
            <span className="flex items-center gap-2 text-sm font-semibold tabular-nums">
              <CheckCheck className="size-4 text-sky-300" /> {picked.size} dossier(s)
            </span>
            <span className="font-mono text-[10px] tracking-[0.18em] text-brand-200 uppercase">Donner à</span>
            <div className="flex min-w-0 flex-1 flex-wrap gap-1.5">
              {receivers.map((p) => {
                const on = targets.includes(p.username);
                return (
                  <button
                    key={p.username}
                    type="button"
                    aria-pressed={on}
                    onClick={() => setTargets((prev) => (on ? prev.filter((u) => u !== p.username) : [...prev, p.username]))}
                    className={cn(
                      "inline-flex h-8 items-center gap-1.5 rounded-lg pr-2.5 pl-1 text-xs font-semibold transition-[translate,background-color,color] duration-300 ease-out-expo active:scale-95",
                      on ? "bg-white text-brand-900" : "bg-white/10 text-white hover:-translate-y-0.5 hover:bg-white/20",
                    )}
                  >
                    <Avatar1 name={nameOf(p)} size="sm" className="size-6 text-[10px]" />
                    {nameOf(p)}
                    <span
                      title="Dossiers en cours (non traités)"
                      className={cn("rounded-md px-1 font-mono text-[10px] tabular-nums", on ? "bg-brand-100 text-brand-700" : "bg-white/15 text-brand-100")}
                    >
                      {p.assigned - p.treated}
                    </span>
                  </button>
                );
              })}
            </div>
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={takeBack}
                disabled={busy}
                className="inline-flex h-9 items-center gap-1.5 rounded-xl px-3 text-xs font-semibold text-rose-200 transition-colors hover:bg-white/10 hover:text-white disabled:opacity-50"
              >
                <UserMinus className="size-4" /> Retirer le pilote
              </button>
              <button
                type="button"
                onClick={give}
                disabled={busy || targets.length === 0}
                className="group/give inline-flex h-9 items-center gap-1.5 rounded-xl bg-linear-to-br from-sky-400 to-brand-600 px-4 text-xs font-bold text-white shadow-[0_10px_24px_-10px_rgb(56_189_248/0.8)] transition-[translate,opacity] duration-300 ease-out-expo hover:-translate-y-px disabled:opacity-40"
              >
                <Send className="size-4 transition-transform duration-300 ease-out-expo group-hover/give:translate-x-0.5 group-hover/give:-translate-y-0.5" />
                {targets.length === 0
                  ? "Choisissez qui reçoit"
                  : targets.length === 1
                    ? `Donner à ${names.get(targets[0]) ?? targets[0]}`
                    : `Répartir entre ${targets.length} pilotes`}
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </Surface>
  );
}
