package com.mykyntus.service;

import com.mykyntus.dto.importing.BatchSummaryResponse;
import com.mykyntus.entity.*;
import com.mykyntus.exception.ApiException;
import com.mykyntus.repository.*;
import com.mykyntus.security.CurrentUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Undoes the cancellation of an imported file ("Fichiers injectés" → Annulés → Restaurer).
 * <p>
 * Cancelling never deleted anything: the dossiers it created only became "Annulé" (hidden from the work,
 * the dispatch and the pilots), their pilots were taken off them, and the pilots' values stayed in the
 * database. Restoring brings every one of them back:
 * <ul>
 *   <li>the dossier is no longer "Annulé" (back in the tables, the dispatch and the pilots' lists);</li>
 *   <li>its pilots come back exactly as they were just before the cancellation (dispatch, lead, pilots who
 *       had joined), rebuilt from its life cycle (every dispatch / take / join / leave is written there) —
 *       unless someone was put on it since, who is never replaced;</li>
 *   <li>the file's columns come back when the cancellation recorded them (files cancelled before that
 *       record existed: inject the file again, it completes the same dossiers without erasing anything).</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BatchRestoreService {

    private static final int CHUNK = 500;
    /** The cancellation writes its events right before it marks the file cancelled. */
    private static final int WINDOW_MINUTES = 15;

    private final ImportBatchRepository batchRepository;
    private final ImportRowRepository rowRepository;
    private final DossierRepository dossierRepository;
    private final DossierEventRepository eventRepository;
    private final DossierWorkerRepository workerRepository;
    private final DossierFieldValueRepository valueRepository;
    private final AppUserRepository userRepository;
    private final FlagService flagService;
    private final DossierProgressService progressService;

    @PersistenceContext
    private EntityManager em;

    /** What a restore would do (shown before confirming). */
    @Transactional(readOnly = true)
    public BatchSummaryResponse.RestorePreview preview(Long batchId, CurrentUser user) {
        ImportBatch batch = cancelledBatch(batchId, user);
        return run(batch, false, user.username());
    }

    @Transactional
    public BatchSummaryResponse.RestorePreview restore(Long batchId, CurrentUser user) {
        ImportBatch batch = cancelledBatch(batchId, user);
        BatchSummaryResponse.RestorePreview result = run(batch, true, user.username());
        batch.setRolledBack(false);
        batch.setRolledBackAt(null);
        batch.setRolledBackBy(null);
        log.warn("Import {} ({}) restored by {}: {} dossier(s), {} back in the work, {} pilot(s) given back",
                batch.getFileName(), batch.getId(), user.username(), result.dossiers(), result.revived(), result.pilots());
        return result;
    }

    // ------------------------------------------------------------------ restore

    private BatchSummaryResponse.RestorePreview run(ImportBatch batch, boolean write, String actor) {
        Map<Long, ImportRow> lines = new HashMap<>();
        rowRepository.findByBatch(batch.getId()).forEach(r -> lines.put(r.getDossier().getId(), r));
        Map<Long, DossierEvent> cancels = cancelEvents(batch);
        // only the dossiers of THIS file (another file of the same name may have been cancelled at the same time)
        if (!lines.isEmpty()) {
            cancels.keySet().retainAll(lines.keySet());
        }
        List<Long> ids = new ArrayList<>(cancels.keySet());
        Map<String, String> usernames = usernamesByName();

        long revived = 0;
        long pilots = 0;
        long columns = 0;
        long missing = 0;
        long worked = 0;
        String detail = "Import « " + batch.getFileName() + " » rétabli";
        LocalDateTime now = LocalDateTime.now();
        List<Dossier> touched = new ArrayList<>();
        List<DossierEvent> events = new ArrayList<>();

        for (int i = 0; i < ids.size(); i += CHUNK) {
            List<Long> part = ids.subList(i, Math.min(i + CHUNK, ids.size()));
            worked += valueRepository.dossiersWorked(part).size();
            for (Dossier d : dossierRepository.findWithRawData(part)) {
                List<String> notes = new ArrayList<>();
                if (d.isCancelled()) {
                    revived++;
                    if (write) d.setCancelled(null);
                }
                // pilots: as they were right before the cancellation
                DossierEvent cancel = cancels.get(d.getId());
                List<DossierEvent> history = eventRepository.findByDossierIdOrderByAtAscIdAsc(d.getId()).stream()
                        .filter(e -> e.getAt().isBefore(cancel.getAt()) || (e.getAt().isEqual(cancel.getAt()) && e.getId() < cancel.getId()))
                        .toList();
                for (Team team : Team.values()) {
                    Crew crew = replay(history, team, usernames);
                    boolean taken = team.assignee(d) != null || !workerRepository.findByDossierAndTeam(d.getId(), team).isEmpty();
                    if (taken || (crew.lead == null && crew.workers.isEmpty())) {
                        continue;
                    }
                    pilots += crew.workers.size() + (crew.lead != null && !crew.workers.containsKey(crew.lead) ? 1 : 0);
                    if (write) {
                        if (crew.lead != null) team.assign(d, crew.lead, crew.since.getOrDefault(crew.lead, now));
                        crew.workers.forEach((u, at) -> workerRepository.save(DossierWorker.builder().dossier(d).team(team).username(u).joinedAt(at).build()));
                    }
                    List<String> names = new ArrayList<>();
                    if (crew.lead != null) names.add(crew.lead);
                    crew.workers.keySet().stream().filter(u -> !u.equals(crew.lead)).forEach(names::add);
                    notes.add(team.label() + " : " + String.join(", ", names));
                }
                // the file's columns, when the cancellation recorded them
                ImportRow line = lines.get(d.getId());
                Map<String, String> undone = line == null ? Map.of() : line.decodeUndone();
                // columns removed by a cancellation that did not record them (done before this version):
                // created by the file and none of its columns left, or values of the file reverted
                DataSource source = DataSource.orMain(batch.getSource());
                boolean lostColumns = line == null || line.isCreated()
                        ? d.getRawData().keySet().stream().noneMatch(k -> sourceOf(k) == source)
                        : !line.decodePrevious().isEmpty();
                if (!undone.isEmpty()) {
                    columns++;
                    if (write) {
                        undone.forEach((key, value) -> {
                            if (value == null) d.getRawData().remove(key);
                            else d.getRawData().put(key, value);
                        });
                        line.setUndone(null);
                    }
                } else if (lostColumns) {
                    missing++;
                }
                if (write) {
                    flagService.applyAutomatic(d);
                    d.setUpdatedAt(now);
                    touched.add(d);
                    events.add(DossierEvent.builder().dossier(d).type(EventType.IMPORT_RESTORED)
                            .detail(detail + (notes.isEmpty() ? "" : "\n" + String.join("\n", notes))).actor(actor).build());
                }
            }
        }
        if (write) {
            dossierRepository.saveAll(touched);
            eventRepository.saveAll(events);
            valueRepository.flush();
            progressService.refresh(touched);
        }
        return new BatchSummaryResponse.RestorePreview(batch.getId(), batch.getFileName(), ids.size(), revived, pilots, worked, columns, missing);
    }

    /** dossier id -> the "Import « … » annulé" event the cancellation of this file wrote on it. */
    private Map<Long, DossierEvent> cancelEvents(ImportBatch batch) {
        LocalDateTime at = batch.getRolledBackAt();
        String by = batch.getRolledBackBy();
        String jpql = "select e from DossierEvent e join fetch e.dossier"
                + " where e.type = com.mykyntus.entity.EventType.IMPORT_CANCELLED and e.detail = :detail"
                + " and e.at between :from and :to"
                + (by == null ? "" : " and e.actor = :by")
                + " order by e.at asc, e.id asc";
        var query = em.createQuery(jpql, DossierEvent.class)
                .setParameter("detail", "Import « " + batch.getFileName() + " » annulé")
                .setParameter("from", at == null ? LocalDateTime.of(2000, 1, 1, 0, 0) : at.minusMinutes(WINDOW_MINUTES))
                .setParameter("to", at == null ? LocalDateTime.now() : at.plusMinutes(1));
        if (by != null) {
            query.setParameter("by", by);
        }
        Map<Long, DossierEvent> byDossier = new LinkedHashMap<>();
        for (DossierEvent e : query.getResultList()) {
            byDossier.put(e.getDossier().getId(), e);
        }
        return byDossier;
    }

    /** Pilots of one team on a dossier at the end of the history: lead + pilots working on it (with since when). */
    private static final class Crew {
        String lead;
        final LinkedHashMap<String, LocalDateTime> workers = new LinkedHashMap<>();
        final Map<String, LocalDateTime> since = new HashMap<>();
    }

    /** Replays the dispatch / take / join / leave events of one team. */
    private static Crew replay(List<DossierEvent> history, Team team, Map<String, String> usernames) {
        Crew crew = new Crew();
        for (DossierEvent e : history) {
            if (e.getSection() != team.section() || !team.label().equals(e.getFieldLabel())) {
                continue;
            }
            switch (e.getType()) {
                case ASSIGNED -> {
                    // dispatch: the previous lead no longer works on it
                    String old = user(e.getOldValue(), usernames);
                    if (old != null) crew.workers.remove(old);
                    crew.lead = user(e.getNewValue(), usernames);
                    if (crew.lead != null) crew.since.put(crew.lead, e.getAt());
                }
                case JOINED -> {
                    String u = user(e.getNewValue() != null ? e.getNewValue() : e.getActor(), usernames);
                    if (u == null) continue;
                    crew.workers.putIfAbsent(u, e.getAt());
                    crew.since.putIfAbsent(u, e.getAt());
                    if (crew.lead == null) crew.lead = u;
                }
                case LEFT -> {
                    String u = user(e.getOldValue() != null ? e.getOldValue() : e.getActor(), usernames);
                    if (u == null) continue;
                    crew.workers.remove(u);
                    if (u.equals(crew.lead) && !team.dispatched()) {
                        crew.lead = crew.workers.keySet().stream().findFirst().orElse(null);
                    }
                }
                default -> {
                    // not about the pilots
                }
            }
        }
        return crew;
    }

    /** The life cycle writes display names: back to the username (unknown name = nobody). */
    private static String user(String name, Map<String, String> usernames) {
        return name == null || name.isBlank() ? null : usernames.get(name.trim());
    }

    private Map<String, String> usernamesByName() {
        Map<String, String> map = new HashMap<>();
        for (AppUser u : userRepository.findAll()) {
            map.putIfAbsent(PiloteService.displayName(u).trim(), u.getUsername());
        }
        for (AppUser u : userRepository.findAll()) {
            map.put(u.getUsername(), u.getUsername());
        }
        return map;
    }

    /** Kind of file a raw key comes from ("S1::Statut" = file 1, no prefix = admin's file). */
    private static DataSource sourceOf(String key) {
        for (DataSource s : DataSource.values()) {
            if (s != DataSource.MAIN && key.startsWith(s.getPrefix())) {
                return s;
            }
        }
        return DataSource.MAIN;
    }

    private ImportBatch cancelledBatch(Long batchId, CurrentUser user) {
        ImportBatch batch = batchRepository.findById(batchId).orElseThrow(() -> ApiException.notFound("Fichier introuvable"));
        if (!user.role().canConfigure(DataSource.orMain(batch.getSource()))) {
            throw ApiException.forbidden("Vous ne gérez pas ce type de fichier");
        }
        if (!batch.isRolledBack()) {
            throw ApiException.badRequest("Ce fichier n'est pas annulé");
        }
        return batch;
    }
}
