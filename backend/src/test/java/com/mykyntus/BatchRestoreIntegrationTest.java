package com.mykyntus;

import com.mykyntus.dto.dossier.DossierRowResponse;
import com.mykyntus.dto.dossier.DossierSearchRequest;
import com.mykyntus.dto.dossier.DossierTableResponse;
import com.mykyntus.dto.field.AppFieldResponse;
import com.mykyntus.dto.importing.BatchSummaryResponse;
import com.mykyntus.dto.importing.ImportResultResponse;
import com.mykyntus.dto.sec.AssignRequest;
import com.mykyntus.entity.EventType;
import com.mykyntus.entity.Role;
import com.mykyntus.entity.Team;
import com.mykyntus.exception.ApiException;
import com.mykyntus.security.CurrentUser;
import com.mykyntus.service.*;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A file cancelled by mistake is restored: its dossiers, their pilots, their values and the file's columns come back. */
@SpringBootTest
@ActiveProfiles("test")
class BatchRestoreIntegrationTest {

    private static final LocalDate DAY = LocalDate.of(2026, 6, 9);

    @Autowired
    ImportService importService;
    @Autowired
    DossierService dossierService;
    @Autowired
    BatchService batchService;
    @Autowired
    BatchRestoreService restoreService;
    @Autowired
    DispatchService dispatchService;
    @Autowired
    WorkerService workerService;
    @Autowired
    DossierValueService valueService;
    @Autowired
    DossierTimelineService timelineService;
    @Autowired
    com.mykyntus.repository.ImportRowRepository rowRepository;

    @Test
    void restoreACancelledFile() throws Exception {
        CurrentUser secAdmin = new CurrentUser("admin.secu", Role.ADMIN_SECURISATION);
        CurrentUser secPilot = new CurrentUser("pilote.secu", Role.PILOTE_SECURISATION);
        CurrentUser jPilot = new CurrentUser("a.guengombe", Role.PILOTE_J);
        CurrentUser jOther = new CurrentUser("pilote.j", Role.PILOTE_J);

        ImportResultResponse global = importService.importSecurisation(0,
                file(new String[]{"EPS", "Motif de sécurisation"}, new String[][]{{"EPS-RS-0001", "P1"}, {"EPS-RS-0002", "GRE"}}), DAY, "admin.secu");
        DossierRowResponse first = row("EPS-RS-0001");
        // worked: dispatched, a value entered, two J pilots on it
        dispatchService.assign(Team.SECURISATION, new AssignRequest(List.of(first.id()), "pilote.secu"), "admin.secu");
        DossierTableResponse table = dossierService.search(new DossierSearchRequest(DAY, "EPS-RS", List.of(), null, 0, 50));
        AppFieldResponse comment = table.fields().stream().filter(f -> f.code().equals("sec_commentaire")).findFirst().orElseThrow();
        valueService.updateValue(first.id(), comment.id(), "Client rappelé", secPilot);
        workerService.join(first.id(), Team.J, jPilot);
        workerService.join(first.id(), Team.J, jOther);
        // a second file of the same kind changes a column of dossier 2 (restored by the cancellation, then put back)
        ImportResultResponse update = importService.importSecurisation(1,
                file(new String[]{"EPS", "Statut"}, new String[][]{{"EPS-RS-0002", "Joint"}}), DAY, "admin.secu");

        // cancelled by mistake: hidden from the work, pilots taken off
        batchService.rollback(global.batchId(), secAdmin);
        batchService.rollback(update.batchId(), secAdmin);
        assertThat(row("EPS-RS-0001").delay()).isEqualTo("CANCELLED");
        assertThat(row("EPS-RS-0001").assignedTo()).isNull();
        assertThat(row("EPS-RS-0001").assignedJ()).isNull();
        // dossier 2 had data from file 1 too: only the global file's columns were taken off it
        assertThat(row("EPS-RS-0002").raw()).doesNotContainKey("S1::Statut").doesNotContainKey("G::Motif de sécurisation");

        // what the restore will do
        BatchSummaryResponse.RestorePreview preview = restoreService.preview(global.batchId(), secAdmin);
        assertThat(preview.dossiers()).isEqualTo(2);
        assertThat(preview.revived()).isEqualTo(1);
        assertThat(preview.columns()).isEqualTo(1);
        assertThat(preview.pilots()).isEqualTo(3);
        assertThat(preview.worked()).isEqualTo(1);
        assertThatThrownBy(() -> restoreService.preview(global.batchId(), new CurrentUser("admin", Role.ADMIN))).isInstanceOf(ApiException.class);

        restoreService.restore(global.batchId(), secAdmin);
        DossierRowResponse back = row("EPS-RS-0001");
        assertThat(back.delay()).isNotEqualTo("CANCELLED");
        assertThat(back.assignedTo()).isEqualTo("pilote.secu");
        assertThat(back.assignedJ()).isEqualTo("a.guengombe");
        assertThat(back.workers()).containsEntry("J", List.of("pilote.j"));
        assertThat(back.values()).containsEntry(comment.id(), "Client rappelé");
        assertThat(back.raw()).containsEntry("G::Motif de sécurisation", "P1");
        assertThat(row("EPS-RS-0002").raw()).containsEntry("G::Motif de sécurisation", "GRE");
        assertThat(row("EPS-RS-0002").flags()).contains("GRE");
        assertThat(timelineService.timeline(back.id()).events()).anyMatch(e -> e.type() == EventType.IMPORT_RESTORED);
        // the file is active again (it can be cancelled again, not restored twice)
        assertThatThrownBy(() -> restoreService.restore(global.batchId(), secAdmin)).isInstanceOf(ApiException.class);

        // the second file's column comes back on the dossier it had completed
        BatchSummaryResponse.RestorePreview second = restoreService.restore(update.batchId(), secAdmin);
        assertThat(second.columns()).isEqualTo(1);
        assertThat(row("EPS-RS-0002").raw()).containsEntry("S1::Statut", "Joint");
    }

    /** Cancelled by the previous version (nothing recorded): dossiers and pilots come back, the lost columns are announced. */
    @Test
    void restoreAFileCancelledBeforeTheRecord() throws Exception {
        CurrentUser secAdmin = new CurrentUser("admin.secu", Role.ADMIN_SECURISATION);
        ImportResultResponse global = importService.importSecurisation(0,
                file(new String[]{"EPS", "Motif de sécurisation"}, new String[][]{{"EPS-RO-0001", "P1"}, {"EPS-RO-0002", "GRE"}}), DAY2, "admin.secu");
        importService.importSecurisation(1, file(new String[]{"EPS", "Statut"}, new String[][]{{"EPS-RO-0002", "Joint"}}), DAY2, "admin.secu");
        DossierRowResponse first = row("EPS-RO-0001", DAY2);
        dispatchService.assign(Team.SECURISATION, new AssignRequest(List.of(first.id()), "pilote.secu"), "admin.secu");
        batchService.rollback(global.batchId(), secAdmin);
        // what the previous version left: no record of the removed columns
        var lines = rowRepository.findByBatch(global.batchId());
        lines.forEach(r -> r.setUndone(null));
        rowRepository.saveAllAndFlush(lines);

        BatchSummaryResponse.RestorePreview preview = restoreService.preview(global.batchId(), secAdmin);
        assertThat(preview.revived()).isEqualTo(1);
        assertThat(preview.pilots()).isEqualTo(1);
        assertThat(preview.columns()).isZero();
        // dossier 2 lost the global file's columns: inject the file again
        assertThat(preview.missing()).isEqualTo(1);

        restoreService.restore(global.batchId(), secAdmin);
        assertThat(row("EPS-RO-0001", DAY2).delay()).isNotEqualTo("CANCELLED");
        assertThat(row("EPS-RO-0001", DAY2).assignedTo()).isEqualTo("pilote.secu");
        // injecting the same file again brings the columns back on the same dossiers (same EPS, same date)
        ImportResultResponse again = importService.importSecurisation(0,
                file(new String[]{"EPS", "Motif de sécurisation"}, new String[][]{{"EPS-RO-0001", "P1"}, {"EPS-RO-0002", "GRE"}}), DAY2, "admin.secu");
        assertThat(again.createdRows()).isZero();
        assertThat(row("EPS-RO-0002", DAY2).raw()).containsEntry("G::Motif de sécurisation", "GRE").containsEntry("S1::Statut", "Joint");
        assertThat(row("EPS-RO-0001", DAY2).assignedTo()).isEqualTo("pilote.secu");
    }

    private static final LocalDate DAY2 = LocalDate.of(2026, 6, 10);

    private DossierRowResponse row(String id) {
        return row(id, DAY);
    }

    private DossierRowResponse row(String id, LocalDate day) {
        return dossierService.search(new DossierSearchRequest(day, id, List.of(), null, 0, 5)).rows().content().getFirst();
    }

    private static MockMultipartFile file(String[] headers, String[][] rows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Feuil1");
            Row h = sheet.createRow(0);
            for (int c = 0; c < headers.length; c++) h.createCell(c).setCellValue(headers[c]);
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < rows[r].length; c++) row.createCell(c).setCellValue(rows[r][c]);
            }
            wb.write(out);
            return new MockMultipartFile("file", "restore.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());
        }
    }
}
