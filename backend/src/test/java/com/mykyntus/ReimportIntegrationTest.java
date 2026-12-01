package com.mykyntus;

import com.mykyntus.dto.dossier.DossierRowResponse;
import com.mykyntus.dto.dossier.DossierSearchRequest;
import com.mykyntus.dto.importing.ImportResultResponse;
import com.mykyntus.service.DossierService;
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
