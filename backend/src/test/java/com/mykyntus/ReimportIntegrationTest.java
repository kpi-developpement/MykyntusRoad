package com.mykyntus;

import com.mykyntus.dto.dossier.DossierRowResponse;
import com.mykyntus.dto.dossier.DossierSearchRequest;
import com.mykyntus.dto.importing.ImportResultResponse;
import com.mykyntus.dto.dossier.DossierTimelineResponse;
import com.mykyntus.service.DossierService;
import com.mykyntus.service.DossierTimelineService;
import com.mykyntus.service.ImportService;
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

/** An updated file injected again in the same slot: same EPS = same dossier, its values are updated. */
@SpringBootTest
@ActiveProfiles("test")
class ReimportIntegrationTest {

    private static final LocalDate DAY = LocalDate.of(2026, 4, 2);

    @Autowired
    ImportService importService;
    @Autowired
    DossierService dossierService;
    @Autowired
    DossierTimelineService timelineService;

    @Test
    void updatedFileUpdatesTheSameDossiers() throws Exception {
        importService.importMain(file(new String[][]{{"EPS-RI-0001", "Raccordement"}, {"EPS-RI-0002", "Raccordement"}}), DAY, "admin");

        // same EPS written differently (case, non-breaking space, apostrophe): no new dossier
        ImportResultResponse again = importService.importMain(file(new String[][]{
                {"eps-ri-0001 ", "Migration P1"}, {"'EPS-RI-0002 ", "Travaux hauteur"}}), DAY, "admin");
        assertThat(again.createdRows()).isZero();
        assertThat(again.updatedRows()).isEqualTo(2);

        List<DossierRowResponse> rows = dossierService.search(new DossierSearchRequest(null, "EPS-RI", List.of(), null, 0, 50))
                .rows().content();
        assertThat(rows).extracting(DossierRowResponse::idExterne).containsExactlyInAnyOrder("EPS-RI-0001", "EPS-RI-0002");
        DossierRowResponse first = rows.stream().filter(r -> r.idExterne().equals("EPS-RI-0001")).findFirst().orElseThrow();
        assertThat(first.raw()).containsEntry("Ordre de travail: Type de commande", "Migration P1");
        // flags follow the new values
        assertThat(first.flags()).containsExactly("P1", "MIG");
    }

    @Test
    void securisationFilesAddUpWithoutLosingAnything() throws Exception {
        String[] h = {"EPS", "Motif de sécurisation", "Commentaire"};
        // 1st file
        importService.importSecurisation(0, sheet(h, new String[][]{
                {"EPS-SA-0001", "P1", "appel ok"}, {"EPS-SA-0002", "Rang 2", "rdv"}}), DAY, "admin.secu");
        // 2nd file the same day: new dossiers, an EPS again with empty cells, a duplicate inside the file
        ImportResultResponse second = importService.importSecurisation(0, sheet(h, new String[][]{
                {"EPS-SA-0001", "", ""}, {"EPS-SA-0003", "GRE", ""}, {"EPS-SA-0003", "", "rappel"}}), DAY, "admin.secu");
        assertThat(second.createdRows()).isEqualTo(1);

        List<DossierRowResponse> rows = dossierService.search(new DossierSearchRequest(null, "EPS-SA", List.of(), null, 0, 50))
                .rows().content();
        // the dossiers of the 1st file are still there, the new one is added
        assertThat(rows).extracting(DossierRowResponse::idExterne).containsExactlyInAnyOrder("EPS-SA-0001", "EPS-SA-0002", "EPS-SA-0003");
        DossierRowResponse first = rows.stream().filter(r -> r.idExterne().equals("EPS-SA-0001")).findFirst().orElseThrow();
        // empty cells of the 2nd file did not erase the 1st one
        assertThat(first.raw()).containsEntry("G::Motif de sécurisation", "P1").containsEntry("G::Commentaire", "appel ok");
        DossierRowResponse dup = rows.stream().filter(r -> r.idExterne().equals("EPS-SA-0003")).findFirst().orElseThrow();
        // both lines of the duplicate are kept
        assertThat(dup.raw()).containsEntry("G::Motif de sécurisation", "GRE").containsEntry("G::Commentaire", "rappel");
    }

    @Test
    void sameEpsOnAnotherDateIsANewVersion() throws Exception {
        LocalDate d1 = LocalDate.of(2026, 5, 4);
        LocalDate d2 = LocalDate.of(2026, 5, 18);
        String[] h = {"EPS", "Motif de sécurisation"};
        importService.importSecurisation(0, sheet(h, new String[][]{{"EPS-VE-0001", "P1"}, {"EPS-VE-0002", "GRE"}}), d1, "admin.secu");

        // the same EPS in a file of another date: a new dossier, the first one keeps its date and its data
        ImportResultResponse again = importService.importSecurisation(0, sheet(h, new String[][]{{"EPS-VE-0001", "Rang 2"}}), d2, "admin.secu");
        assertThat(again.createdRows()).isEqualTo(1);
        assertThat(again.updatedRows()).isZero();
        assertThat(again.warnings()).anyMatch(w -> w.contains("nouvelle version"));
        DossierRowResponse v1 = version("EPS-VE-0001", d1);
        DossierRowResponse v2 = version("EPS-VE-0001", d2);
        assertThat(v1.id()).isNotEqualTo(v2.id());
        assertThat(v1.raw()).containsEntry("G::Motif de sécurisation", "P1");
        assertThat(v1.flags()).contains("P1");
        assertThat(v2.raw()).containsEntry("G::Motif de sécurisation", "Rang 2");
        assertThat(v2.flags()).contains("R2").doesNotContain("P1");

        // a sécurisation file 1-3 goes to the date chosen at import: only that version is completed
        importService.importSecurisation(1, sheet(new String[]{"EPS", "Statut"}, new String[][]{{"EPS-VE-0001", "Joint"}}), d1, "admin.secu");
        assertThat(version("EPS-VE-0001", d1).raw()).containsEntry("S1::Statut", "Joint");
        assertThat(version("EPS-VE-0001", d2).raw()).doesNotContainKey("S1::Statut");

        // the admin's file of the second date completes the second version, the cross-check stays per date
        importService.importMain(file(new String[][]{{"EPS-VE-0001", "Raccordement"}}), d2, "admin");
        assertThat(version("EPS-VE-0001", d2).raw()).containsEntry("Ordre de travail: Type de commande", "Raccordement");
        assertThat(version("EPS-VE-0001", d2).horsSecu()).isFalse();
        assertThat(version("EPS-VE-0001", d1).raw()).doesNotContainKey("Ordre de travail: Type de commande");

        // the life cycle lists both versions, oldest date first
        DossierTimelineResponse timeline = timelineService.timeline(v2.id());
        assertThat(timeline.versions()).extracting(DossierTimelineResponse.Version::date).containsExactly(d1, d2);
        assertThat(timeline.versions()).filteredOn(DossierTimelineResponse.Version::current)
                .extracting(DossierTimelineResponse.Version::id).containsExactly(v2.id());
    }

    private DossierRowResponse version(String eps, LocalDate date) {
        List<DossierRowResponse> rows = dossierService.search(new DossierSearchRequest(date, eps, List.of(), null, 0, 50)).rows().content();
        assertThat(rows).hasSize(1);
        return rows.getFirst();
    }

    private static MockMultipartFile sheet(String[] headers, String[][] rows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Feuil1");
            Row head = sheet.createRow(0);
            for (int c = 0; c < headers.length; c++) head.createCell(c).setCellValue(headers[c]);
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < rows[r].length; c++) {
                    if (!rows[r][c].isEmpty()) row.createCell(c).setCellValue(rows[r][c]);
                }
            }
            wb.write(out);
            return new MockMultipartFile("file", "s.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());
        }
    }

    private static MockMultipartFile file(String[][] rows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Feuil1");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("Ordre de travail: ID Externe");
            h.createCell(1).setCellValue("Ordre de travail: Type de commande");
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r + 1);
                row.createCell(0).setCellValue(rows[r][0]);
                row.createCell(1).setCellValue(rows[r][1]);
            }
            wb.write(out);
            return new MockMultipartFile("file", "f.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());
        }
    }
}
