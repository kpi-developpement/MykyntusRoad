"use client";

import { useEffect, useMemo, useState } from "react";
import { FLAGS_RECOMPUTED_EVENT } from "../../flag/FlagLegend/FlagLegend";
import { Copy, CopyCheck, FilterX, X } from "lucide-react";
import { copyText } from "../../../utils/clipboard";
import { Checkbox1 } from "../../checkbox/Checkbox1/Checkbox1";
import { dossierService } from "../../../services/dossierService";
import { useToast } from "../../toast/ToastProvider/ToastProvider";
import type { DossierGrid } from "../../../hooks/useDossierGrid";
import { useGridPreferences } from "../../../hooks/useGridPreferences";
import type { DossierRow, FieldSection } from "../../../types";
import { Alert1 } from "../../alert/Alert1/Alert1";
import { Button1 } from "../../button/Button1/Button1";
import { EmptyState } from "../../feedback/EmptyState/EmptyState";
import { Pagination1 } from "../../pagination/Pagination1/Pagination1";
import { Surface } from "../../surface/Surface/Surface";
import { DataGrid } from "../DataGrid/DataGrid";
import type { GridColumn, GridGroup } from "../DataGrid/types";
import { FilterChips } from "../FilterChips/FilterChips";
import { FilterDock } from "../FilterDock/FilterDock";
import { GridToolbar } from "../GridToolbar/GridToolbar";
import { ProgressFilter } from "../ProgressFilter/ProgressFilter";

/** Default "Avancement" sections. */
const PROGRESS_SECTIONS: FieldSection[] = ["J", "J_PLUS_1"];

interface DossierGridPanelProps {
  /** Key used to remember density / visible columns. */
  gridId: string;
  grid: DossierGrid;
  /** Every column (the user chooses the visible ones). */
  columns: GridColumn<DossierRow>[];
  groups?: GridGroup[];
  emptyAction?: React.ReactNode;
  maxHeight?: string;
  /** Sections offered in the "Avancement" quick filter (non touchés / en cours / traités). */
  progressSections?: FieldSection[];
  /** Rows shown greyed out (read only). */
  rowMuted?: (row: DossierRow) => boolean;
  /** Tooltip of a greyed out row. */
  mutedTitle?: string;
  /** Rows highlighted (the dossiers the connected pilot works on). */
  rowMine?: (row: DossierRow) => boolean;
  /** Content shown between the toolbar and the table (alerts...). */
  banner?: React.ReactNode;
}

/** Card with toolbar, active filter chips, data grid and pagination. */
export function DossierGridPanel({
  gridId,
  grid,
  columns,
  groups,
  emptyAction,
  maxHeight,
  progressSections = PROGRESS_SECTIONS,
  rowMuted,
  mutedTitle,
  rowMine,
  banner,
}: DossierGridPanelProps) {
  const prefs = useGridPreferences(gridId);
  // each profile's own order, then its visible columns
  const arranged = prefs.arrange(columns);
  const visible = arranged.filter((c) => prefs.isVisible(c));
  const rows = grid.data?.rows;
  const filtered = grid.criteria.filters.length > 0 || !!grid.criteria.search;
  const toast = useToast();
  const [exporting, setExporting] = useState(false);
  // selected dossiers (kept across pages): id -> ID Externe
  const [selected, setSelected] = useState<Map<number, string>>(() => new Map());
  const [copying, setCopying] = useState(false);
  // flags recomputed on the server: reload the rows
  const { reload } = grid;
  useEffect(() => {
    window.addEventListener(FLAGS_RECOMPUTED_EVENT, reload);
    return () => window.removeEventListener(FLAGS_RECOMPUTED_EVENT, reload);
  }, [reload]);
  const pageRows = useMemo(() => rows?.content ?? [], [rows]);
  const pageSelected = pageRows.filter((r) => selected.has(r.id)).length;
  const allPage = pageRows.length > 0 && pageSelected === pageRows.length;

  function toggleRow(row: DossierRow) {
    setSelected((prev) => {
      const next = new Map(prev);
      if (next.has(row.id)) next.delete(row.id);
      else next.set(row.id, row.idExterne);
      return next;
    });
  }

  function togglePage() {
    setSelected((prev) => {
      const next = new Map(prev);
      if (allPage) pageRows.forEach((r) => next.delete(r.id));
      else pageRows.forEach((r) => next.set(r.id, r.idExterne));
      return next;
    });
  }

  async function copyIds(ids: string[], what: string) {
    const unique = [...new Set(ids)];
    if (unique.length === 0) return;
    if (await copyText(unique.join("\n"))) toast.success(`${unique.length} EPS copié(s)`, what);
    else toast.error("Copie impossible", "Le navigateur a refusé l'accès au presse-papiers.");
  }

  async function copyAllFiltered() {
    setCopying(true);
    try {
      const ids = await dossierService.externalIds(grid.criteria);
      await copyIds(ids, filtered ? "Tous les dossiers filtrés (toutes les pages)" : "Tous les dossiers affichés (toutes les pages)");
    } catch (e) {
      toast.error("Copie impossible", e instanceof Error ? e.message : undefined);
    } finally {
      setCopying(false);
    }
  }

  const selectColumn: GridColumn<DossierRow> = {
    key: "__select",
    label: "Sélection",
    width: 44,
    pinned: true,
    bright: true,
    header: (
      <button
        type="button"
        role="checkbox"
        aria-checked={allPage ? true : pageSelected > 0 ? "mixed" : false}
        aria-label="Sélectionner les dossiers de la page"
        onClick={togglePage}
        className="group grid size-7 place-items-center rounded-md hover:bg-white/15"
      >
        <Checkbox1 checked={allPage} indeterminate={!allPage && pageSelected > 0} />
      </button>
    ),
    render: (row) => (
      <button
        type="button"
        role="checkbox"
        aria-checked={selected.has(row.id)}
        aria-label={`Sélectionner ${row.idExterne}`}
        onClick={() => toggleRow(row)}
        className="group grid size-7 place-items-center rounded-md hover:bg-brand-50"
      >
        <Checkbox1 checked={selected.has(row.id)} />
      </button>
    ),
  };

  async function exportExcel() {
    const titles = new Map((groups ?? []).map((g) => [g.id, g.title]));
    const cols = visible.flatMap((c) => {
      const group = c.groupId ? titles.get(c.groupId) : undefined;
      const col = { key: c.key, label: group && !c.key.startsWith("raw:") ? `${group} · ${c.label}` : c.label };
      // the flags live in the ID cell: exported right after it
      return c.key === "idExterne" ? [col, { key: "flags", label: "Drapeaux" }] : [col];
    });
    setExporting(true);
    try {
      await dossierService.exportExcel(grid.criteria, cols);
      toast.success("Export Excel prêt", `${rows?.totalElements ?? 0} dossier(s) · ${cols.length} colonnes`);
    } catch (e) {
      toast.error("Export impossible", e instanceof Error ? e.message : undefined);
    } finally {
      setExporting(false);
    }
  }

  return (
    <Surface as="section" className="overflow-hidden rounded-3xl">
      <GridToolbar
        grid={grid}
        columns={arranged}
        groups={groups}
        prefs={prefs}
        onExport={exportExcel}
        exporting={exporting}
        onCopyAll={copyAllFiltered}
        copying={copying}
        total={rows?.totalElements ?? 0}
      />
      {selected.size > 0 && (
        <div className="mx-4 mb-3 flex animate-fade-in flex-wrap items-center gap-2 rounded-2xl bg-linear-to-r from-brand-950 to-brand-800 px-3 py-2 text-white shadow-soft">
          <span className="grid size-7 place-items-center rounded-lg bg-white/10">
            <CopyCheck className="size-4" />
          </span>
          <span className="text-sm font-semibold tabular-nums">
            {selected.size} EPS sélectionné{selected.size > 1 ? "s" : ""}
          </span>
          <div className="ml-auto flex items-center gap-1.5">
            <Button1 variant="secondary" size="sm" leftIcon={<Copy />} onClick={() => copyIds([...selected.values()], "Sélection")}>
              Copier la sélection
            </Button1>
            <button
              type="button"
              onClick={() => setSelected(new Map())}
              aria-label="Vider la sélection"
              title="Vider la sélection"
              className="grid size-8 place-items-center rounded-lg text-white/70 hover:bg-white/10 hover:text-white"
            >
              <X className="size-4" />
            </button>
          </div>
        </div>
      )}
      {banner}
      {progressSections.length > 0 && <ProgressFilter grid={grid} sections={progressSections} />}
      <FilterChips
        filters={grid.criteria.filters}
        columns={columns}
        search={grid.criteria.search}
        onRemove={(key) => grid.setFilter(key, null)}
        onClearSearch={() => grid.setSearchInput("")}
        onClearAll={grid.clearFilters}
      />
      <FilterDock
        filters={grid.criteria.filters}
        columns={columns}
        search={grid.criteria.search}
        onRemove={(key) => grid.setFilter(key, null)}
        onClearSearch={() => grid.setSearchInput("")}
        onClearAll={grid.clearFilters}
      />
      {grid.error && (
        <div className="px-4 pb-3">
          <Alert1 tone="error" title="Chargement impossible">
            {grid.error}
          </Alert1>
        </div>
      )}
      <div className="border-t border-slate-100">
        <DataGrid
          columns={[selectColumn, ...visible]}
          groups={groups}
          rows={rows?.content ?? []}
          rowKey={(r) => r.id}
          loading={grid.loading}
          initialLoading={grid.initialLoading}
          version={grid.version}
          density={prefs.density}
          sort={grid.criteria.sort}
          onSortChange={grid.setSort}
          filters={grid.criteria.filters}
          onFilterChange={grid.setFilter}
          loadFacets={grid.loadFacets}
          maxHeight={maxHeight}
          rowMuted={rowMuted}
          mutedTitle={mutedTitle}
          rowMine={rowMine}
          rowSelected={(r) => selected.has(r.id)}
          empty={
            filtered ? (
              <EmptyState
                title="Aucun dossier ne correspond"
                description="Modifiez ou retirez des filtres pour élargir la recherche."
                action={
                  <Button1 variant="secondary" leftIcon={<FilterX />} onClick={grid.clearFilters}>
                    Effacer les filtres
                  </Button1>
                }
              />
            ) : (
              <EmptyState
                title="Aucun dossier pour cette date"
                description="Choisissez une autre date ou affichez toutes les dates."
                action={emptyAction}
              />
            )
          }
        />
      </div>
      {rows && rows.totalElements > 0 && (
        <div className="border-t border-slate-100 bg-slate-50/40">
          <Pagination1
            page={rows.page}
            size={grid.criteria.size}
            totalPages={rows.totalPages}
            totalElements={rows.totalElements}
            onPageChange={grid.setPage}
            onSizeChange={grid.setSize}
          />
        </div>
      )}
    </Surface>
  );
}
