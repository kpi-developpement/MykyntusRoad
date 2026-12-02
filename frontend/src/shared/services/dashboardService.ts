import { api } from "./api";
import type { BatchSummary, DayStat, PilotWork, RestorePreview, RollbackPreview } from "../types";

/** Global view: state of the dates, imported files (cancel), new work of a pilot. */
export const dashboardService = {
  days: (from: string, to: string) => api.get<DayStat[]>("/api/dashboard/days", { from, to }),
  batches: (limit = 200) => api.get<BatchSummary[]>("/api/batches", { limit }),
  rollbackPreview: (id: number) => api.get<RollbackPreview>(`/api/batches/${id}/rollback`),
  rollback: (id: number) => api.post<RollbackPreview>(`/api/batches/${id}/rollback`, {}),
  /** A cancelled file: its dossiers, their pilots and the file's columns come back. */
  restorePreview: (id: number) => api.get<RestorePreview>(`/api/batches/${id}/restore`),
  restore: (id: number) => api.post<RestorePreview>(`/api/batches/${id}/restore`, {}),
  work: (since: string) => api.get<PilotWork>("/api/me/work", { since }),
};
