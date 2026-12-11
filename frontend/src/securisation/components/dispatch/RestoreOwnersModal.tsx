"use client";

import { useEffect, useState } from "react";
import { CheckCircle2, History, LoaderCircle, RotateCcw } from "lucide-react";
import { Button1 } from "@/shared/components/button/Button1/Button1";
import { Modal1 } from "@/shared/components/modal/Modal1/Modal1";
import { teamService } from "@/shared/services/teamService";
import type { DispatchMoment, DossierCriteria, RestoreOwnersResult, Team } from "@/shared/types";
import { cn } from "@/shared/utils/cn";
import { formatDateLong, formatDateTime } from "@/shared/utils/date";

/** "" = as before the last cancellation of each dossier; otherwise the time of a dispatch to go back to. */
type Point = string;

interface RestoreOwnersModalProps {
  open: boolean;
  team: Team;
  criteria: DossierCriteria;
  onClose: () => void;
  onDone: (result: RestoreOwnersResult) => void;
}

const HOW: Record<string, string> = {
  dispatch: "Dispatch",
  "dispatch (parts choisies)": "Dispatch (parts choisies)",
  "modification manuelle": "Modification à la main",
  "nouvelle répartition": "Reprendre & redistribuer",
  "rendu à son pilote d'avant": "Rendu aux pilotes d'avant",
};

/**
 * Puts the dispatch of the date back as it was: choose the moment (a dispatch done earlier, or "before the
 * last cancellation"), see what comes back to whom, confirm. Worked dossiers always stay with whoever worked them.
 */
export function RestoreOwnersModal({ open, team, criteria, onClose, onDone }: RestoreOwnersModalProps) {
  const [moments, setMoments] = useState<DispatchMoment[] | null>(null);
  const [point, setPoint] = useState<Point>("");
  const [preview, setPreview] = useState<{ point: Point; result: RestoreOwnersResult } | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // the dispatches of the date
  useEffect(() => {
    if (!open) return;
    let cancelled = false;
    teamService.history(team, criteria).then(
      (list) => !cancelled && setMoments(list),
      (e: Error) => !cancelled && setError(e.message),
    );
    return () => {
      cancelled = true;
    };
  }, [open, team, criteria]);

  // what the chosen moment gives back
  useEffect(() => {
    if (!open) return;
    let cancelled = false;
    teamService.restoreOwnersPreview(team, criteria, point || null).then(
      (result) => !cancelled && setPreview({ point, result }),
      (e: Error) => !cancelled && setError(e.message),
    );
    return () => {
      cancelled = true;
    };
  }, [open, team, criteria, point]);

  const current = preview && preview.point === point ? preview.result : null;
  const nothing = !!current && current.worked + current.untouched + current.freed === 0;

  async function run() {
    setBusy(true);
    try {
      onDone(await teamService.restoreOwners(team, criteria, point || null));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Erreur");
    } finally {
      setBusy(false);
    }
  }

  const options: { value: Point; title: string; sub: string; count?: number }[] = [
    { value: "", title: "Avant la dernière annulation", sub: "Chaque dossier revient au pilote qui l'avait avant l'annulation de son fichier (sinon à son dernier pilote)." },
    ...(moments ?? []).map((m) => ({
      value: m.at,
      title: `${HOW[m.how] ?? m.how} du ${formatDateTime(m.at)}`,
      sub: `par ${m.actor} · ${m.count} dossier(s) touché(s) par cette opération`,
      count: m.count,
    })),
  ];

  return (
    <Modal1
      open={open}
      onClose={onClose}
      size="lg"
      icon={<History />}
      title="Rendre à chacun ses dossiers"
      description={`${criteria.date ? `Dossiers du ${formatDateLong(criteria.date)}` : "Toutes dates"} · choisissez la répartition à remettre. Un dossier déjà travaillé reste toujours au pilote qui l'a travaillé.`}
      footer={
        <>
          <Button1 variant="secondary" onClick={onClose}>
            Annuler
          </Button1>
          <Button1 leftIcon={<RotateCcw />} onClick={run} loading={busy} disabled={!current || nothing}>
            {current && !nothing ? `Remettre ${current.worked + current.untouched + current.freed} dossier(s)` : "Rien à rendre"}
          </Button1>
        </>
      }
    >
      <div className="scroll-thin max-h-[22rem] space-y-1.5 overflow-y-auto pr-1" role="radiogroup" aria-label="Répartition à remettre">
        {moments === null && !error && (
          <p className="flex items-center gap-2 px-2 py-3 text-sm text-slate-500">
            <LoaderCircle className="size-4 animate-spin" /> Historique des répartitions…
          </p>
        )}
        {options.map((o) => {
          const on = o.value === point;
          return (
            <button
              key={o.value || "auto"}
              type="button"
              role="radio"
              aria-checked={on}
              onClick={() => setPoint(o.value)}
              className={cn(
                "flex w-full items-start gap-3 rounded-2xl px-3.5 py-3 text-left ring-1 transition-[translate,background-color,box-shadow] duration-300 ease-out-expo",
                on ? "bg-brand-50 ring-2 ring-brand-500" : "bg-white ring-slate-200 hover:-translate-y-px hover:ring-brand-200 hover:shadow-[0_10px_20px_-14px_rgb(37_72_234/0.5)]",
              )}
            >
              <span className={cn("mt-0.5 grid size-4 shrink-0 place-items-center rounded-full ring-2", on ? "ring-brand-600" : "ring-slate-300")}>
                {on && <span className="size-2 rounded-full bg-brand-600" />}
              </span>
              <span className="min-w-0">
                <span className="block text-sm font-semibold text-slate-900">{o.title}</span>
                <span className="block text-xs text-slate-500">{o.sub}</span>
              </span>
            </button>
          );
        })}
        {moments !== null && moments.length === 0 && (
          <p className="px-2 py-2 text-xs text-slate-500">Aucune répartition enregistrée pour cette date.</p>
        )}
      </div>

      <div className="mt-4 rounded-2xl bg-slate-50 px-4 py-3 text-sm ring-1 ring-slate-200">
        {error ? (
          <p className="text-rose-600">{error}</p>
        ) : !current ? (
          <p className="flex items-center gap-2 text-slate-500">
            <LoaderCircle className="size-4 animate-spin" /> Calcul…
          </p>
        ) : nothing ? (
          <p className="flex items-center gap-2 text-emerald-700">
            <CheckCircle2 className="size-4" /> Chacun a déjà ses dossiers pour ce moment-là.
          </p>
        ) : (
          <p className="text-slate-700">
            <strong>{current.worked}</strong> dossier(s) travaillé(s) reviennent à qui les a travaillés, <strong>{current.untouched}</strong> dossier(s)
            non touché(s) reviennent au pilote qui les avait.
            {current.freed > 0 && ` ${current.freed} n'avaient pas de pilote à ce moment-là et personne n'y a touché : ils redeviennent sans pilote.`}
            {current.kept > 0 && ` ${current.kept} sont déjà au bon pilote.`}
            {current.unknown > 0 && ` ${current.unknown} n'avaient pas de pilote à ce moment-là : ils ne bougent pas.`}
          </p>
        )}
      </div>
    </Modal1>
  );
}
