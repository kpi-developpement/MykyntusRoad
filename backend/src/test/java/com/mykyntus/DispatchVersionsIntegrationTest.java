package com.mykyntus;

import com.mykyntus.dto.dossier.DossierRowResponse;
import com.mykyntus.dto.dossier.DossierSearchRequest;
import com.mykyntus.dto.sec.DispatchRequest;
import com.mykyntus.dto.sec.DispatchResult;
import com.mykyntus.dto.sec.PiloteCreateRequest;
import com.mykyntus.dto.sec.SpreadRequest;
import com.mykyntus.dto.sec.AssignRequest;
import com.mykyntus.dto.sec.RepairResult;
import com.mykyntus.dto.sec.RestoreOwnersResult;
import com.mykyntus.dto.sec.DispatchMoment;
import com.mykyntus.dto.importing.ImportResultResponse;
import com.mykyntus.service.BatchService;
import com.mykyntus.entity.Role;
import com.mykyntus.security.CurrentUser;
import com.mykyntus.service.DossierValueService;
import com.mykyntus.dto.dossier.ColumnFilter;
import com.mykyntus.entity.Team;
import com.mykyntus.service.DispatchService;
import com.mykyntus.service.DossierService;
import com.mykyntus.service.ImportService;
import com.mykyntus.service.PiloteService;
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
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** A new file brings yesterday's EPS again: "Compléter" gives each one back to the pilot who already has it. */
@SpringBootTest
@ActiveProfiles("test")
class DispatchVersionsIntegrationTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 7, 1);
    private static final LocalDate DAY2 = LocalDate.of(2026, 7, 2);
    private static final List<String> PILOTS = List.of("vx", "vy", "vz");

    @Autowired
    ImportService importService;
    @Autowired
    DossierService dossierService;
    @Autowired
    PiloteService piloteService;
    @Autowired
    DispatchService dispatchService;
    @Autowired
    DossierValueService valueService;
    @Autowired
    BatchService batchService;

    @Test
    void newVersionsStayWithTheirPilot() throws Exception {
        for (String p : PILOTS) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        importService.importSecurisation(0, file("EPS-ST-0001", "EPS-ST-0002", "EPS-ST-0003", "EPS-ST-0004", "EPS-ST-0005", "EPS-ST-0006"), DAY1, "admin.secu");
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(criteria(DAY1), PILOTS, true), "admin.secu");
        Map<String, String> day1 = owners(DAY1);
        assertThat(day1.values()).doesNotContainNull();

        // today's file: yesterday's dossiers again (new versions) + new ones
        importService.importSecurisation(0, file("EPS-ST-0001", "EPS-ST-0002", "EPS-ST-0003", "EPS-ST-0004", "EPS-ST-0005", "EPS-ST-0006",
                "EPS-ST-0007", "EPS-ST-0008", "EPS-ST-0009"), DAY2, "admin.secu");
        DispatchResult result = dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(criteria(DAY2), PILOTS, true), "admin.secu");
        assertThat(result.moved()).isEqualTo(9);
        assertThat(result.followed()).isEqualTo(6);

        Map<String, String> day2 = owners(DAY2);
        day1.forEach((eps, pilot) -> assertThat(day2.get(eps)).as(eps).isEqualTo(pilot));
        assertThat(day2.get("EPS-ST-0007")).isNotNull();
        // yesterday untouched
        assertThat(owners(DAY1)).isEqualTo(day1);
        // the 3 new ones are shared out between the pilots
        assertThat(day2.values().stream().distinct().count()).isEqualTo(3);
    }

    /** Gather the untouched dossiers of a pilot and share them out again (several pilots, then one). */
    @Test
    void gatherAndSpreadAgain() throws Exception {
        LocalDate day = LocalDate.of(2026, 7, 9);
        for (String p : List.of("sa", "sb", "sc")) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        importService.importSecurisation(0, file("EPS-SP-0001", "EPS-SP-0002", "EPS-SP-0003", "EPS-SP-0004", "EPS-SP-0005", "EPS-SP-0006"), day, "admin.secu");
        DossierSearchRequest scope = new DossierSearchRequest(day, "EPS-SP", List.of(), null, 0, 50);
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("sa"), true), "admin.secu");

        // the untouched dossiers of "sa" (all of them here) go to sb and sc, half each
        List<Long> untouched = dossierService.search(new DossierSearchRequest(day, "EPS-SP",
                List.of(new ColumnFilter("status:SECURISATION", List.of("UNTOUCHED"), null)), null, 0, 50)).rows().content().stream()
                .filter(r -> "sa".equals(r.assignedTo())).map(DossierRowResponse::id).toList();
        assertThat(untouched).hasSize(6);
        DispatchResult result = dispatchService.spread(Team.SECURISATION, new SpreadRequest(scope, untouched, List.of("sb", "sc")), "admin.secu");
        assertThat(result.moved()).isEqualTo(6);
        Map<String, Long> loads = dossierService.search(scope).rows().content().stream()
                .collect(Collectors.groupingBy(r -> String.valueOf(r.assignedTo()), Collectors.counting()));
        assertThat(loads).containsEntry("sb", 3L).containsEntry("sc", 3L).doesNotContainKey("sa");

        // then two of them to one pilot
        dispatchService.spread(Team.SECURISATION, new SpreadRequest(scope, untouched.subList(0, 2), List.of("sa")), "admin.secu");
        assertThat(dossierService.search(scope).rows().content().stream().filter(r -> "sa".equals(r.assignedTo())).count()).isEqualTo(2);
    }

    /** A scrambled dispatch put back in order: worked dossiers to whoever worked them, the others gathered. */
    @Test
    void repairAScrambledDispatch() throws Exception {
        LocalDate day = LocalDate.of(2026, 7, 15);
        for (String p : List.of("ra", "rb")) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        importService.importSecurisation(0, file("EPS-RP-0001", "EPS-RP-0002", "EPS-RP-0003", "EPS-RP-0004"), day, "admin.secu");
        DossierSearchRequest scope = new DossierSearchRequest(day, "EPS-RP", List.of(), null, 0, 50);
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("ra"), true), "admin.secu");
        List<DossierRowResponse> rows = dossierService.search(scope).rows().content();
        Long comment = dossierService.search(scope).fields().stream().filter(f -> f.code().equals("sec_commentaire")).findFirst().orElseThrow().id();
        CurrentUser ra = new CurrentUser("ra", Role.PILOTE_SECURISATION);
        Map<String, Long> id = rows.stream().collect(Collectors.toMap(DossierRowResponse::idExterne, DossierRowResponse::id));
        valueService.updateValue(id.get("EPS-RP-0001"), comment, "rappelé", ra);
        valueService.updateValue(id.get("EPS-RP-0002"), comment, "messagerie", ra);
        // scrambled: everything given to rb
        dispatchService.assign(Team.SECURISATION, new AssignRequest(List.copyOf(id.values()), "rb"), "admin.secu");

        RepairResult preview = dispatchService.repair(Team.SECURISATION, scope, false, "admin.secu");
        assertThat(preview.returned()).isEqualTo(2);
        assertThat(preview.gathered()).isEqualTo(2);
        assertThat(owners(day, "EPS-RP")).containsEntry("EPS-RP-0001", "rb");

        dispatchService.repair(Team.SECURISATION, scope, true, "admin.secu");
        Map<String, String> after = owners(day, "EPS-RP");
        assertThat(after).containsEntry("EPS-RP-0001", "ra").containsEntry("EPS-RP-0002", "ra")
                .containsEntry("EPS-RP-0003", "null").containsEntry("EPS-RP-0004", "null");
        // nothing left to repair
        RepairResult again = dispatchService.repair(Team.SECURISATION, scope, false, "admin.secu");
        assertThat(again.returned() + again.gathered()).isZero();
    }

    /** Every dispatch is shared out in equal parts; a new pilot gets his part of the untouched ones; chosen parts. */
    @Test
    void equalPartsNewPilotAndChosenParts() throws Exception {
        LocalDate day = LocalDate.of(2026, 7, 20);
        for (String p : List.of("qa", "qb", "qc")) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        String[] first = {"EPS-EQ-0001", "EPS-EQ-0002", "EPS-EQ-0003", "EPS-EQ-0004", "EPS-EQ-0005", "EPS-EQ-0006", "EPS-EQ-0007", "EPS-EQ-0008"};
        importService.importSecurisation(0, file(first), day, "admin.secu");
        DossierSearchRequest scope = new DossierSearchRequest(day, "EPS-EQ", List.of(), null, 0, 50);
        // qa already holds 8 dossiers
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("qa"), true), "admin.secu");
        Long comment = dossierService.search(scope).fields().stream().filter(f -> f.code().equals("sec_commentaire")).findFirst().orElseThrow().id();
        Long worked = dossierService.search(scope).rows().content().getFirst().id();
        valueService.updateValue(worked, comment, "fait", new CurrentUser("qa", Role.PILOTE_SECURISATION));

        // a small file: still equal parts between qa and qb (qa's 8 do not count)
        importService.importSecurisation(0, file("EPS-EQ-0101", "EPS-EQ-0102", "EPS-EQ-0103", "EPS-EQ-0104"), day, "admin.secu");
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("qa", "qb"), true), "admin.secu");
        assertThat(loads(scope)).containsEntry("qa", 10L).containsEntry("qb", 2L);

        // a new pilot qc: the untouched ones are shared out again between qa, qb and qc (11 untouched -> 4/4/3)
        assertThat(dispatchService.summary(Team.SECURISATION, scope).pilotes().stream()
                .filter(l -> l.username().equals("qa")).findFirst().orElseThrow().untouched()).isEqualTo(9);
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("qa", "qb", "qc"), true, true, null), "admin.secu");
        Map<String, Long> after = loads(scope);
        assertThat(after.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(12);
        assertThat(after.get("qc")).isBetween(3L, 4L);
        assertThat(dossierService.search(scope).rows().content().stream().filter(r -> r.id().equals(worked)).findFirst().orElseThrow().assignedTo()).isEqualTo("qa");

        // chosen parts: 3 new dossiers, all to qb
        importService.importSecurisation(0, file("EPS-EQ-0201", "EPS-EQ-0202", "EPS-EQ-0203"), day, "admin.secu");
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("qa", "qb", "qc"), true, false, Map.of("qa", 0, "qb", 3, "qc", 0)), "admin.secu");
        assertThat(loads(scope).get("qb")).isEqualTo(after.get("qb") + 3);
    }

    /** File cancelled by mistake, injected again, dispatched wrong: everyone gets his dossiers back, touched or not. */
    @Test
    void giveEveryoneHisDossiersBack() throws Exception {
        LocalDate day = LocalDate.of(2026, 7, 25);
        for (String p : List.of("oa", "ob", "oc")) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        String[] eps = {"EPS-OW-0001", "EPS-OW-0002", "EPS-OW-0003", "EPS-OW-0004", "EPS-OW-0005", "EPS-OW-0006", "EPS-OW-0007", "EPS-OW-0008"};
        ImportResultResponse file = importService.importSecurisation(0, file(eps), day, "admin.secu");
        DossierSearchRequest scope = new DossierSearchRequest(day, "EPS-OW", List.of(), null, 0, 50);
        Map<String, Long> id = dossierService.search(scope).rows().content().stream()
                .collect(Collectors.toMap(DossierRowResponse::idExterne, DossierRowResponse::id));
        dispatchService.assign(Team.SECURISATION, new AssignRequest(List.of(id.get(eps[0]), id.get(eps[1]), id.get(eps[2]), id.get(eps[3])), "oa"), "admin.secu");
        dispatchService.assign(Team.SECURISATION, new AssignRequest(List.of(id.get(eps[4]), id.get(eps[5]), id.get(eps[6]), id.get(eps[7])), "ob"), "admin.secu");
        Long comment = dossierService.search(scope).fields().stream().filter(f -> f.code().equals("sec_commentaire")).findFirst().orElseThrow().id();
        valueService.updateValue(id.get(eps[0]), comment, "fait", new CurrentUser("oa", Role.PILOTE_SECURISATION));
        valueService.updateValue(id.get(eps[1]), comment, "fait", new CurrentUser("oa", Role.PILOTE_SECURISATION));

        // cancelled by mistake, injected again, then dispatched wrong (everything to oc)
        batchService.rollback(file.batchId(), new CurrentUser("admin.secu", Role.ADMIN_SECURISATION));
        importService.importSecurisation(0, file(eps), day, "admin.secu");
        dispatchService.assign(Team.SECURISATION, new AssignRequest(List.copyOf(id.values()), "oc"), "admin.secu");

        RestoreOwnersResult preview = dispatchService.restoreOwners(Team.SECURISATION, scope, false, "admin.secu");
        assertThat(preview.worked()).isEqualTo(2);
        assertThat(preview.untouched()).isEqualTo(6);
        dispatchService.restoreOwners(Team.SECURISATION, scope, true, "admin.secu");
        Map<String, String> after = owners(day, "EPS-OW");
        for (int i = 0; i < 4; i++) assertThat(after.get(eps[i])).as(eps[i]).isEqualTo("oa");
        for (int i = 4; i < 8; i++) assertThat(after.get(eps[i])).as(eps[i]).isEqualTo("ob");
    }

    /** The same file again changes nothing (pilots kept); only its new dossiers wait for the dispatch. */
    @Test
    void sameFileAgainChangesNothing() throws Exception {
        LocalDate day = LocalDate.of(2026, 7, 28);
        for (String p : List.of("ua", "ub")) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        String[] eps = {"EPS-SF-0001", "EPS-SF-0002", "EPS-SF-0003", "EPS-SF-0004"};
        importService.importSecurisation(0, file(eps), day, "admin.secu");
        DossierSearchRequest scope = new DossierSearchRequest(day, "EPS-SF", List.of(), null, 0, 50);
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("ua", "ub"), true), "admin.secu");
        Map<String, String> before = owners(day, "EPS-SF");

        ImportResultResponse again = importService.importSecurisation(0, file(eps), day, "admin.secu");
        assertThat(again.createdRows()).isZero();
        assertThat(again.unchangedRows()).isEqualTo(4);
        assertThat(again.warnings().getFirst()).contains("rien n'a changé");
        assertThat(owners(day, "EPS-SF")).isEqualTo(before);

        // the same file with one more dossier: only that one is without pilot
        importService.importSecurisation(0, file("EPS-SF-0001", "EPS-SF-0002", "EPS-SF-0003", "EPS-SF-0004", "EPS-SF-0005"), day, "admin.secu");
        Map<String, String> after = owners(day, "EPS-SF");
        assertThat(after).containsEntry("EPS-SF-0005", "null");
        before.forEach((k, v) -> assertThat(after.get(k)).isEqualTo(v));
    }

    /** A dispatch spoilt afterwards is put back as it was right after it. */
    @Test
    void putTheDispatchBackAsItWas() throws Exception {
        LocalDate day = LocalDate.of(2026, 7, 29);
        for (String p : List.of("ta", "tb", "tc")) {
            piloteService.create(new PiloteCreateRequest(p, "secret1", "Pilote " + p));
        }
        importService.importSecurisation(0, file("EPS-TM-0001", "EPS-TM-0002", "EPS-TM-0003", "EPS-TM-0004"), day, "admin.secu");
        DossierSearchRequest scope = new DossierSearchRequest(day, "EPS-TM", List.of(), null, 0, 50);
        dispatchService.dispatch(Team.SECURISATION, new DispatchRequest(scope, List.of("ta", "tb"), true), "admin.secu");
        Map<String, String> good = owners(day, "EPS-TM");
        // spoilt: everything given to tc by hand
        List<Long> ids = dossierService.search(scope).rows().content().stream().map(DossierRowResponse::id).toList();
        dispatchService.assign(Team.SECURISATION, new AssignRequest(ids, "tc"), "admin.secu");

        List<DispatchMoment> history = dispatchService.history(Team.SECURISATION, scope);
        assertThat(history).hasSize(2);
        DispatchMoment dispatch = history.get(1);
        assertThat(dispatch.how()).isEqualTo("dispatch");
        assertThat(dispatch.count()).isEqualTo(4);

        RestoreOwnersResult preview = dispatchService.restoreOwners(Team.SECURISATION, scope, false, "admin.secu", dispatch.at());
        assertThat(preview.untouched()).isEqualTo(4);
        dispatchService.restoreOwners(Team.SECURISATION, scope, true, "admin.secu", dispatch.at());
        assertThat(owners(day, "EPS-TM")).isEqualTo(good);
    }

    private Map<String, Long> loads(DossierSearchRequest scope) {
        return dossierService.search(scope).rows().content().stream()
                .collect(Collectors.groupingBy(r -> String.valueOf(r.assignedTo()), Collectors.counting()));
    }

    private Map<String, String> owners(LocalDate day, String search) {
        return dossierService.search(new DossierSearchRequest(day, search, List.of(), null, 0, 50)).rows().content().stream()
                .collect(Collectors.toMap(DossierRowResponse::idExterne, r -> String.valueOf(r.assignedTo())));
    }

    private Map<String, String> owners(LocalDate day) {
        return dossierService.search(criteria(day)).rows().content().stream()
                .collect(Collectors.toMap(DossierRowResponse::idExterne, r -> String.valueOf(r.assignedTo())));
    }

    private static DossierSearchRequest criteria(LocalDate day) {
        return new DossierSearchRequest(day, "EPS-ST", List.of(), null, 0, 50);
    }

    private static MockMultipartFile file(String... ids) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Feuil1");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("EPS");
            h.createCell(1).setCellValue("Motif de sécurisation");
            for (int r = 0; r < ids.length; r++) {
                Row row = sheet.createRow(r + 1);
                row.createCell(0).setCellValue(ids[r]);
                row.createCell(1).setCellValue(r % 2 == 0 ? "P1" : "GRE");
            }
            wb.write(out);
            return new MockMultipartFile("file", "st.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", out.toByteArray());
        }
    }
}
