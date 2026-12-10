"use client";

import { motion, useReducedMotion } from "motion/react";
import { Equal, Minus, Plus, SlidersHorizontal } from "lucide-react";
import { Avatar1 } from "@/shared/components/avatar/Avatar1/Avatar1";
import type { PiloteLoad } from "@/shared/types";
import { cn } from "@/shared/utils/cn";

/** One colour per pilot, the same in the stacked bar and on his row. */
const COLORS = ["#2f6bff", "#12b5a6", "#8b5cf6", "#f59e0b", "#ec4899", "#0ea5e9", "#22c55e", "#ef4444", "#6366f1", "#14b8a6", "#d946ef", "#84cc16"];

const nameOf = (p: { fullName: string | null; username: string }) => p.fullName || p.username;

/** Equal parts of `total` between the pilots (the first ones get the remainder). */
export function equalParts(total: number, pilots: string[]): Record<string, number> {
  const parts: Record<string, number> = {};
  pilots.forEach((p, i) => (parts[p] = Math.floor(total / pilots.length) + (i < total % pilots.length ? 1 : 0)));
  return parts;
}

interface PartsEditorProps {
  pilotes: PiloteLoad[];
  /** Dossiers this dispatch will give out. */
  total: number;
  parts: Record<string, number>;
  onChange: (parts: Record<string, number>) => void;
}

/**
 * How many each pilot receives, decided before the dispatch: a stacked bar of the parts, then one
 * slider (+ / − and the number) per pilot. Over the total = blocked; under = the rest stays without pilot.
 */
export function PartsEditor({ pilotes, total, parts, onChange }: PartsEditorProps) {
  const reduce = useReducedMotion();
  const given = pilotes.reduce((s, p) => s + (parts[p.username] ?? 0), 0);
  const over = given > total;
  const set = (u: string, v: number) => onChange({ ...parts, [u]: Math.max(0, Math.min(total, Math.round(v))) });

  return (
    <section className="mb-8 overflow-hidden rounded-[28px] bg-white shadow-[0_30px_60px_-40px_rgb(20_33_61/0.45)] ring-1 ring-slate-200" aria-label="Parts de chaque pilote">
      <div className="flex flex-wrap items-center gap-3 bg-linear-to-r from-night via-brand-900 to-brand-700 px-5 py-3.5 text-white">
        <span className="grid size-9 place-items-center rounded-xl bg-white/10 ring-1 ring-white/20">
          <SlidersHorizontal className="size-4 text-sky-300" />
        </span>
        <div className="min-w-0 flex-1">
          <h2 className="font-display text-[15px] font-semibold tracking-tight">Parts de chaque pilote</h2>
          <p className="text-xs text-brand-100">Réglez combien chacun reçoit avant de répartir. Le reste éventuel reste sans pilote.</p>
        </div>
        <span
          className={cn(
            "rounded-full px-3 py-1 font-mono text-xs font-bold tabular-nums ring-1",
            over ? "bg-rose-500/90 ring-rose-300" : given === total ? "bg-emerald-500/90 ring-emerald-300" : "bg-white/10 ring-white/20",
          )}
        >
          {given} / {total}
        </span>
        <button
          type="button"
          onClick={() => onChange(equalParts(total, pilotes.map((p) => p.username)))}
          className="inline-flex h-8 items-center gap-1.5 rounded-lg bg-white/10 px-3 text-xs font-semibold transition-[translate,background-color] duration-300 ease-out-expo hover:-translate-y-px hover:bg-white/20"
        >
          <Equal className="size-3.5" /> Parts égales
        </button>
      </div>

      {/* the parts, side by side */}
      <div className="flex h-3 w-full bg-slate-100" aria-hidden>
        {pilotes.map((p, i) => (
          <motion.span
            key={p.username}
            className="h-full"
            style={{ background: COLORS[i % COLORS.length] }}
            animate={{ width: `${total ? (Math.min(parts[p.username] ?? 0, total) / Math.max(total, given)) * 100 : 0}%` }}
            transition={reduce ? { duration: 0 } : { type: "spring", stiffness: 420, damping: 40 }}
          />
        ))}
      </div>

      <div className="grid gap-x-6 gap-y-2 p-4 sm:grid-cols-2 xl:grid-cols-3">
        {pilotes.map((p, i) => {
          const v = parts[p.username] ?? 0;
          const color = COLORS[i % COLORS.length];
          return (
            <div key={p.username} className="flex items-center gap-2.5 rounded-xl px-2 py-1.5 transition-colors hover:bg-slate-50">
              <span className="relative">
                <Avatar1 name={nameOf(p)} size="sm" />
                <span className="absolute -right-0.5 -bottom-0.5 size-2.5 rounded-full ring-2 ring-white" style={{ background: color }} />
              </span>
              <span className="w-28 min-w-0 truncate text-[13px] font-semibold text-slate-800" title={nameOf(p)}>
                {nameOf(p)}
              </span>
              <button
                type="button"
                aria-label={`Un de moins pour ${nameOf(p)}`}
                onClick={() => set(p.username, v - 1)}
                className="grid size-7 shrink-0 place-items-center rounded-lg text-slate-500 ring-1 ring-slate-200 transition hover:text-brand-700 hover:ring-brand-200 active:scale-90"
              >
                <Minus className="size-3.5" />
              </button>
              <input
                type="range"
                min={0}
                max={Math.max(total, 1)}
                value={v}
                onChange={(e) => set(p.username, Number(e.target.value))}
                aria-label={`Part de ${nameOf(p)}`}
                className="h-1.5 min-w-0 flex-1 cursor-pointer"
                style={{ accentColor: color }}
              />
              <button
                type="button"
                aria-label={`Un de plus pour ${nameOf(p)}`}
                onClick={() => set(p.username, v + 1)}
                className="grid size-7 shrink-0 place-items-center rounded-lg text-slate-500 ring-1 ring-slate-200 transition hover:text-brand-700 hover:ring-brand-200 active:scale-90"
              >
                <Plus className="size-3.5" />
              </button>
              <input
                type="number"
                min={0}
                max={total}
                value={v}
                onChange={(e) => set(p.username, Number(e.target.value) || 0)}
                aria-label={`Nombre de dossiers pour ${nameOf(p)}`}
                className="h-8 w-14 shrink-0 rounded-lg bg-slate-50 text-center font-mono text-sm font-bold text-slate-900 tabular-nums ring-1 ring-slate-200 outline-none focus:ring-2 focus:ring-brand-400"
              />
            </div>
          );
        })}
      </div>
      {over && <p className="px-5 pb-4 text-xs font-semibold text-rose-600">Il y a {given - total} dossier(s) de trop : baissez une part pour pouvoir répartir.</p>}
      {!over && given < total && (
        <p className="px-5 pb-4 text-xs text-slate-500">{total - given} dossier(s) resteront sans pilote (vous pourrez les répartir ensuite).</p>
      )}
    </section>
  );
}
