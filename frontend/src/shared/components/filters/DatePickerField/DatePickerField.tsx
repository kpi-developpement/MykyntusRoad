"use client";

import { useState } from "react";
import { CalendarDays, ChevronDown } from "lucide-react";
import { cn } from "../../../utils/cn";
import { formatDateLong, toIsoDate, today } from "../../../utils/date";
import { DayCalendar } from "../../calendar/DayCalendar/DayCalendar";
import { Popover } from "../../popover/Popover/Popover";

interface DatePickerFieldProps {
  /** yyyy-MM-dd */
  value: string;
  onChange: (date: string) => void;
  label?: string;
  /** Dark version, on a coloured background. */
  tone?: "light" | "dark";
  className?: string;
}

function shift(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return toIsoDate(d);
}

/** Days between today and the date, said in words ("demain", "dans 16 j", "il y a 2 j"). */
function relative(iso: string): string {
  const [y, m, d] = iso.split("-").map(Number);
  const [ty, tm, td] = today().split("-").map(Number);
  const diff = Math.round((Date.UTC(y, m - 1, d) - Date.UTC(ty, tm - 1, td)) / 86_400_000);
  if (diff === 0) return "aujourd'hui";
  if (diff === 1) return "demain";
  if (diff === -1) return "hier";
  return diff > 0 ? `dans ${diff} j` : `il y a ${-diff} j`;
}

const QUICK = [
  { label: "Aujourd'hui", days: 0 },
  { label: "Demain", days: 1 },
  { label: "Après-demain", days: 2 },
];

/**
 * Date of the dossiers of an import: a large readable button ("jeudi 18 décembre 2026 · dans 16 j")
 * opening a calendar where each day shows the dossiers it already holds.
 */
export function DatePickerField({ value, onChange, label = "Date des dossiers", tone = "light", className }: DatePickerFieldProps) {
  const [anchor, setAnchor] = useState<HTMLElement | null>(null);
  const dark = tone === "dark";

  return (
    <>
      <button
        type="button"
        onClick={(e) => setAnchor(anchor ? null : e.currentTarget)}
        aria-expanded={!!anchor}
        aria-haspopup="dialog"
        className={cn(
          "group flex min-h-14 items-center gap-3 rounded-2xl py-2 pr-3 pl-2 text-left transition-all duration-200",
          dark
            ? "bg-white/10 text-white ring-1 ring-white/20 hover:bg-white/15"
            : "bg-white text-slate-900 shadow-soft ring-1 ring-slate-200 hover:ring-brand-300 hover:shadow-[0_12px_28px_-14px_rgb(37_72_234/0.5)]",
          anchor && !dark && "ring-2 ring-brand-500",
          className,
        )}
      >
        <span
          className={cn(
            "grid size-10 shrink-0 place-items-center rounded-xl",
            dark ? "bg-white text-brand-700" : "bg-linear-to-br from-brand-500 to-brand-800 text-white shadow-[inset_0_1px_0_rgb(255_255_255/0.3)]",
          )}
        >
          <CalendarDays className="size-5" />
        </span>
        <span className="min-w-0 flex-1">
          <span className={cn("block font-mono text-[10px] tracking-[0.2em] uppercase", dark ? "text-brand-200" : "text-brand-600")}>{label}</span>
          <span className="block truncate font-display text-[15px] font-semibold tracking-tight first-letter:uppercase">
            {value ? formatDateLong(value) : "Choisir une date"}
          </span>
        </span>
        {value && (
          <span
            className={cn(
              "shrink-0 rounded-full px-2 py-0.5 font-mono text-[10px] font-semibold",
              dark ? "bg-white/15 text-white" : "bg-brand-50 text-brand-700 ring-1 ring-brand-100",
            )}
          >
            {relative(value)}
          </span>
        )}
        <ChevronDown className={cn("size-4 shrink-0 opacity-60 transition-transform", anchor && "rotate-180")} />
      </button>

      <Popover anchor={anchor} open={!!anchor} onClose={() => setAnchor(null)} width={340}>
        <div className="p-3">
          <div className="mb-3 flex gap-1.5">
            {QUICK.map((q) => {
              const iso = shift(q.days);
              return (
                <button
                  key={q.label}
                  type="button"
                  onClick={() => {
                    onChange(iso);
                    setAnchor(null);
                  }}
                  className={cn(
                    "flex-1 rounded-lg px-2 py-1.5 text-xs font-semibold transition-colors",
                    iso === value ? "bg-brand-600 text-white" : "bg-slate-100 text-slate-700 hover:bg-brand-50 hover:text-brand-700",
                  )}
                >
                  {q.label}
                </button>
              );
            })}
          </div>
          <DayCalendar
            value={value}
            onSelect={(date) => {
              onChange(date);
              setAnchor(null);
            }}
          />
          <p className="mt-2 px-1 text-[11px] text-slate-500">
            Le même EPS à une autre date devient une <b className="text-slate-700">nouvelle version</b> : l&apos;ancienne reste à sa date.
          </p>
        </div>
      </Popover>
    </>
  );
}
