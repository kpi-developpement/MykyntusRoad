import { api } from "./api";
import { toBody } from "./dossierService";
import type { DispatchResult, DispatchSummary, DossierCriteria, Pilote, DispatchMoment, RepairResult, RestoreOwnersResult, Team } from "../types";

/** Pilots of a team, and the dispatch of the sécurisation team (sécurisation admin). */
export const teamService = {
  pilotes: (team: Team) => api.get<Pilote[]>(`/api/teams/${team}/pilotes`),
  summary: (team: Team, criteria: DossierCriteria) => api.post<DispatchSummary>(`/api/teams/${team}/dispatch/summary`, toBody(criteria)),
  /**
   * @param includeUntouched also share out again the given dossiers nobody touched yet
   * @param quotas how many each pilot receives (null = equal parts)
   */
  dispatch: (team: Team, criteria: DossierCriteria, pilotes: string[], includeUntouched = false, quotas: Record<string, number> | null = null) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch`, { criteria: toBody(criteria), pilotes, onlyUnassigned: true, includeUntouched, quotas }),
  assign: (team: Team, dossierIds: number[], pilote: string | null) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/assign`, { dossierIds, pilote }),
  /** "Rendre à chacun ses dossiers": worked and untouched dossiers back to their pilot of before. */
  /** @param at put the dispatch back as at this time (a dispatch done earlier); null = as before the last cancellation */
  restoreOwnersPreview: (team: Team, criteria: DossierCriteria, at: string | null = null) =>
    api.post<RestoreOwnersResult>(`/api/teams/${team}/dispatch/restore-owners/preview`, toBody(criteria), { at: at ?? undefined }),
  restoreOwners: (team: Team, criteria: DossierCriteria, at: string | null = null) =>
    api.post<RestoreOwnersResult>(`/api/teams/${team}/dispatch/restore-owners`, toBody(criteria), { at: at ?? undefined }),
  /** The operations that changed the pilots of the scope, newest first. */
  history: (team: Team, criteria: DossierCriteria) => api.post<DispatchMoment[]>(`/api/teams/${team}/dispatch/history`, toBody(criteria)),
  /** "Remettre en ordre": worked dossiers back to their pilot, untouched ones taken back. */
  repairPreview: (team: Team, criteria: DossierCriteria) => api.post<RepairResult>(`/api/teams/${team}/dispatch/repair/preview`, toBody(criteria)),
  repair: (team: Team, criteria: DossierCriteria) => api.post<RepairResult>(`/api/teams/${team}/dispatch/repair`, toBody(criteria)),
  /** Chosen dossiers shared out between chosen pilots (equal remaining work, flags spread). */
  spread: (team: Team, criteria: DossierCriteria, dossierIds: number[], pilotes: string[]) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/spread`, { criteria: toBody(criteria), dossierIds, pilotes }),
  transfer: (team: Team, criteria: DossierCriteria, from: string, to: string[], count: number | null, includeTreated = false) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/transfer`, { criteria: toBody(criteria), from, to, count, includeTreated }),
  unassign: (team: Team, criteria: DossierCriteria, pilote: string | null, includeTreated = false) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/unassign`, { criteria: toBody(criteria), pilote, includeTreated }),
};
