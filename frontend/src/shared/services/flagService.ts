import { api } from "./api";
import type { Flag, FlagColor } from "../types";

export const flagService = {
  list: () => api.get<Flag[]>("/api/flags"),
  /** Checks every existing dossier again and updates its automatic flags (admins). */
  recompute: () => api.post<{ checked: number; changed: number }>("/api/flags/recompute"),
  create: (payload: { code: string; label: string; color: FlagColor }) => api.post<Flag>("/api/flags", payload),
};
