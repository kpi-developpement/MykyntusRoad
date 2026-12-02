"use client";

import { useCallback, useEffect, useState } from "react";
import { CloudUpload, GitBranch, History } from "lucide-react";
import { DatePickerField } from "@/shared/components/filters/DatePickerField/DatePickerField";
import { tomorrow } from "@/shared/utils/date";
import { Card1 } from "@/shared/components/card/Card1/Card1";
import { Skeleton } from "@/shared/components/feedback/Skeleton/Skeleton";
import { ImportTimeline } from "@/shared/components/import/ImportTimeline/ImportTimeline";
import { PageHeader } from "@/shared/components/layout/PageHeader/PageHeader";
import { useToast } from "@/shared/components/toast/ToastProvider/ToastProvider";
import { secService } from "@/shared/services/secService";
import type { ImportBatch, SecSource } from "@/shared/types";
import { GlobalImportCard } from "../../components/import/GlobalImportCard/GlobalImportCard";
import { SecSlotCard } from "../../components/import/SecSlotCard/SecSlotCard";

/** Global file (every dossier + flags) and the 3 sécurisation files that enrich the dossiers (matched by EPS). */
export function SecImportsPage() {
  const toast = useToast();
  const [sources, setSources] = useState<SecSource[] | null>(null);
  const [history, setHistory] = useState<ImportBatch[] | null>(null);
  // one date for every file of the page: a dossier = EPS + date
  const [date, setDate] = useState(tomorrow);

  const load = useCallback(() => {
    secService
      .sources()
      .then(setSources)
      .catch((e: Error) => toast.error("Chargement impossible", e.message));
    secService
      .history()
      .then(setHistory)
      .catch(() => setHistory([]));
  }, [toast]);

  useEffect(load, [load]);

  return (
    <>
      <PageHeader
        eyebrow="Sécurisation"
        title="Fichiers sécurisation"
        description="Le fichier global apporte tous les dossiers et leurs drapeaux. Les 3 fichiers complètent les dossiers (rattachés par l'EPS) avec leurs propres colonnes."
        icon={<CloudUpload />}
      />

      <div className="mb-6 flex flex-wrap items-center gap-4 rounded-3xl bg-linear-to-r from-night via-brand-900 to-brand-700 p-3 pr-5 text-white shadow-[0_24px_48px_-28px_rgb(11_19_71/0.9)]">
        <DatePickerField value={date} onChange={setDate} tone="dark" className="w-full sm:w-auto sm:min-w-[22rem]" />
        <p className="flex min-w-0 flex-1 items-start gap-2 text-xs leading-relaxed text-brand-100">
          <GitBranch className="mt-0.5 size-4 shrink-0 text-sky-300" />
          <span>
            Tous les fichiers ci-dessous (global et 1, 2, 3) vont à cette date. Même EPS, même date : <b className="text-white">mis à jour</b>.
            Même EPS, autre date : <b className="text-white">nouvelle version</b>, celle des autres dates reste intacte.
          </span>
        </p>
      </div>

      {sources === null ? (
        <Skeleton className="mb-6 h-[26rem] rounded-[28px]" />
      ) : (
        <GlobalImportCard source={sources.find((s) => s.slot === 0)} date={date} onImported={load} />
      )}

      <h2 className="mb-4 flex items-center gap-2 font-mono text-[11px] font-medium tracking-[0.24em] text-brand-600 uppercase">
        <span className="h-px w-6 bg-linear-to-r from-brand-600 to-sky-400" />
        Fichiers complémentaires
      </h2>
      <div className="mb-6 grid gap-5 lg:grid-cols-3">
        {sources === null
          ? [0, 1, 2].map((i) => <Skeleton key={i} className="h-96 rounded-3xl" />)
          : sources
              .filter((s) => s.slot > 0)
              .map((s, i) => <SecSlotCard key={s.slot} source={s} index={i} date={date} onImported={load} />)}
      </div>

      <Card1 title="Historique" subtitle="Derniers fichiers sécurisation importés" icon={<History />} bodyClassName="scroll-thin max-h-[28rem] overflow-y-auto">
        <ImportTimeline batches={history} />
      </Card1>
    </>
  );
}
