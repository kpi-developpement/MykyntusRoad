package com.mykyntus.service;

import com.mykyntus.dto.dossier.DossierSearchRequest;
import com.mykyntus.dto.sec.*;
import com.mykyntus.entity.AppUser;
import com.mykyntus.entity.DossierEvent;
import com.mykyntus.entity.EventType;
import com.mykyntus.entity.FieldSection;
import com.mykyntus.entity.Team;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.mykyntus.exception.ApiException;
import com.mykyntus.repository.DossierEventRepository;
import com.mykyntus.repository.DossierRepository;
import com.mykyntus.repository.search.ColumnKey;
import com.mykyntus.repository.search.DossierSearchRepository;
import com.mykyntus.repository.search.DossierSearchRepository.ScopeRow;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Dispatch of the sécurisation work between its pilots (the J pilots take their dossiers themselves).
 * <p>
 * Equitable on two levels: every pilot ends with the same number of dossiers to treat (± 1, current
 * loads included), and each kind of dossier (P1, P2, GEM, TH...) is spread evenly, so nobody gets all the
 * urgent ones. Dossiers already treated never move unless explicitly asked.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DispatchService {

    /** Priority of the flags: a dossier belongs to the first group it matches. */
    private static final List<String> PRIORITY = List.of("P1", "P2", "GEM", "TH", "RTI", "R1", "R2", "R3&+", "MIG", "GRE", "SECU");
    private static final int CHUNK = 1000;

    private final DossierSearchRepository searchRepository;
    private final DossierRepository dossierRepository;
    private final DossierEventRepository eventRepository;
    private final PiloteService piloteService;
    private final DossierProgressService progressService;
    private final com.mykyntus.repository.DossierWorkerRepository workerRepository;

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ summary

    @Transactional(readOnly = true)
    public DispatchSummary summary(Team team, DossierSearchRequest criteria) {
        return summarize(team, scope(team, criteria));
    }

    // ------------------------------------------------------------------ dispatch

    @Transactional
    public DispatchResult dispatch(Team team, DispatchRequest request, String actor) {
        Map<String, AppUser> active = piloteService.activePilotes(team);
        List<String> pilotes = validPilotes(request.pilotes(), active);
        List<ScopeRow> scope = scope(team, request.criteria());

        // what is shared out: dossiers without (active) pilot, and on demand the given ones nobody touched yet
        Set<Long> touched = request.untouchedToo()
                ? lastWriters(team, scope.stream().filter(r -> r.assignedTo() != null && !r.treated()).map(ScopeRow::id).toList(),
                        piloteService.allPilotes(team).stream().map(AppUser::getUsername).collect(Collectors.toSet())).keySet()
                : Set.of();
        List<ScopeRow> targets = new ArrayList<>();
        for (ScopeRow row : scope) {
            if (row.treated()) {
                continue;
            }
            boolean held = row.assignedTo() != null && active.containsKey(row.assignedTo());
            boolean again = held && request.untouchedToo() && !touched.contains(row.id());
            if (!held || again || !request.onlyUnassigned()) {
                targets.add(row);
            }
        }

        // an EPS already followed by a pilot of the dispatch (another date) goes back to him
        Map<String, Integer> base = new LinkedHashMap<>();
        pilotes.forEach(p -> base.put(p, 0));
        Map<String, List<Long>> followed = new LinkedHashMap<>();
        List<ScopeRow> spread = new ArrayList<>();
        Map<Long, String> owners = targets.isEmpty() ? Map.of() : ownersOfOtherVersions(team, targets.stream().map(ScopeRow::id).toList());
        for (ScopeRow row : targets) {
            String owner = owners.get(row.id());
            if (owner != null && base.containsKey(owner)) {
                followed.computeIfAbsent(owner, k -> new ArrayList<>()).add(row.id());
                base.merge(owner, 1, Integer::sum);
            } else {
                spread.add(row);
            }
        }
        int kept = followed.isEmpty() ? 0 : apply(team, followed, targets, active, actor, "dispatch, même pilote que l'autre version de l'EPS");
        // equal parts of THIS dispatch (or the parts chosen by the admin); the other dossiers of the pilots do not count
        Map<String, List<Long>> plan = plan(spread, base, scope, pilotes, request.quotas());
        int moved = kept + apply(team, plan, spread, active, actor, request.quotas() == null ? "dispatch" : "dispatch (parts choisies)");
        log.info("Dispatch {} by {}: {} dossiers between {} pilots ({} with the pilot of another version)", team, actor, moved, pilotes.size(), kept);
        return new DispatchResult(moved, summarize(team, scope(team, request.criteria())), kept);
    }

    /**
     * dossier id -> the pilot of the team who has another version of its EPS (another date), the latest
     * date first. Cancelled versions and the dossier itself are left out.
     */
    private Map<Long, String> ownersOfOtherVersions(Team team, List<Long> ids) {
        Map<Long, String> epsById = new HashMap<>();
        for (int i = 0; i < ids.size(); i += CHUNK) {
            em.createQuery("select d.id, upper(d.idExterne) from Dossier d where d.id in :ids", Object[].class)
                    .setParameter("ids", ids.subList(i, Math.min(i + CHUNK, ids.size())))
                    .getResultList()
                    .forEach(r -> epsById.put((Long) r[0], (String) r[1]));
        }
        List<String> eps = new ArrayList<>(new HashSet<>(epsById.values()));
        Map<String, List<Object[]>> versions = new HashMap<>();
        for (int i = 0; i < eps.size(); i += CHUNK) {
            em.createQuery("select d.id, upper(d.idExterne), d." + team.property() + " from Dossier d"
                            + " where upper(d.idExterne) in :eps and d." + team.property() + " is not null"
                            + " and (d.cancelled is null or d.cancelled = false)"
                            + " order by d.dossierDate desc, d.id desc", Object[].class)
                    .setParameter("eps", eps.subList(i, Math.min(i + CHUNK, eps.size())))
                    .getResultList()
                    .forEach(r -> versions.computeIfAbsent((String) r[1], k -> new ArrayList<>()).add(r));
        }
        Map<Long, String> owners = new HashMap<>();
        epsById.forEach((id, key) -> versions.getOrDefault(key, List.of()).stream()
                .filter(r -> !id.equals(r[0]))
                .findFirst()
                .ifPresent(r -> owners.put(id, (String) r[2])));
        return owners;
    }

    /** Manual change: these dossiers go to one pilot (or back to "not dispatched"). */
    @Transactional
    public DispatchResult assign(Team team, AssignRequest request, String actor) {
        if (request.dossierIds() == null || request.dossierIds().isEmpty()) {
            throw ApiException.badRequest("Aucun dossier sélectionné");
        }
        Map<String, AppUser> active = piloteService.activePilotes(team);
        String pilote = request.pilote() == null || request.pilote().isBlank() ? null : request.pilote().trim();
        if (pilote != null && !active.containsKey(pilote)) {
            throw ApiException.badRequest("Pilote inconnu ou désactivé : " + pilote);
        }
        Map<String, List<Long>> plan = new HashMap<>();
        plan.put(pilote, new ArrayList<>(new LinkedHashSet<>(request.dossierIds())));
        int moved = apply(team, plan, null, active, actor, "modification manuelle");
        return new DispatchResult(moved, null);
    }

    /**
     * Chosen dossiers (e.g. the untouched ones gathered from every pilot) shared out between chosen pilots:
     * equal remaining work (their other dossiers of the scope count), each kind of dossier spread evenly.
     */
    @Transactional
    public DispatchResult spread(Team team, SpreadRequest request, String actor) {
        if (request.dossierIds() == null || request.dossierIds().isEmpty()) {
            throw ApiException.badRequest("Aucun dossier sélectionné");
        }
        Map<String, AppUser> active = piloteService.activePilotes(team);
        List<String> pilotes = validPilotes(request.pilotes(), active);
        List<ScopeRow> scope = scope(team, request.criteria());
        Set<Long> wanted = new HashSet<>(request.dossierIds());
        List<ScopeRow> targets = scope.stream().filter(r -> wanted.contains(r.id())).toList();
        if (targets.isEmpty()) {
            throw ApiException.badRequest("Ces dossiers ne sont plus dans la date choisie");
        }
        // equal parts of the chosen dossiers
        Map<String, Integer> base = new LinkedHashMap<>();
        pilotes.forEach(p -> base.put(p, 0));
        Map<String, List<Long>> plan = plan(targets, base, scope, pilotes);
        int moved = apply(team, plan, targets, active, actor, "nouvelle répartition");
        log.info("Spread {} by {}: {} of {} chosen dossiers between {} pilots", team, actor, moved, targets.size(), pilotes.size());
        return new DispatchResult(moved, summarize(team, scope(team, request.criteria())));
    }

    /**
     * Puts the dispatch of a scope back in order, whatever happened to it: every dossier on which a pilot of
     * the team entered something goes back to that pilot (the last one who wrote in the team's section),
     * every untouched dossier is taken back (without pilot, ready to be dispatched again).
     *
     * @param write false = what would be done (preview)
     */
    @Transactional
    public RepairResult repair(Team team, DossierSearchRequest criteria, boolean write, String actor) {
        Map<String, AppUser> active = piloteService.activePilotes(team);
        Set<String> teamPilots = piloteService.allPilotes(team).stream().map(AppUser::getUsername).collect(Collectors.toSet());
        List<ScopeRow> scope = scope(team, criteria);
        Map<Long, String> worker = lastWriters(team, scope.stream().map(ScopeRow::id).toList(), teamPilots);

        Map<String, List<Long>> plan = new HashMap<>();
        long returned = 0;
        long gathered = 0;
        long kept = 0;
        long orphans = 0;
        for (ScopeRow row : scope) {
            String who = worker.get(row.id());
            if (who == null) {
                if (row.assignedTo() == null) {
                    kept++;
                } else {
                    plan.computeIfAbsent(null, k -> new ArrayList<>()).add(row.id());
                    gathered++;
                }
            } else if (!active.containsKey(who)) {
                orphans++;
            } else if (who.equals(row.assignedTo())) {
                kept++;
            } else {
                plan.computeIfAbsent(who, k -> new ArrayList<>()).add(row.id());
                returned++;
            }
        }
        if (!write) {
            return new RepairResult(returned, gathered, kept, orphans, null);
        }
        apply(team, plan, scope, active, actor, "remise en ordre (rendu à qui l'a traité / repris s'il n'était pas touché)");
        log.info("Repair {} by {}: {} returned, {} gathered", team, actor, returned, gathered);
        return new RepairResult(returned, gathered, kept, orphans, summarize(team, scope(team, criteria)));
    }

    /**
     * Gives every dossier of the scope back to its pilot, as before a cancellation / a wrong dispatch:
     * a worked dossier to the pilot who worked on it, an untouched one to the pilot who had it (the last
     * one before the latest cancellation of the dossier, otherwise its last pilot). Dossiers that never had
     * an active pilot are left as they are.
     *
     * @param write false = what would be done (preview)
     */
    @Transactional
    public RestoreOwnersResult restoreOwners(Team team, DossierSearchRequest criteria, boolean write, String actor) {
        return restoreOwners(team, criteria, write, actor, null);
    }

    /** The operations that changed the pilots of the scope, newest first (to put the dispatch back as after one of them). */
    @Transactional(readOnly = true)
    public List<DispatchMoment> history(Team team, DossierSearchRequest criteria) {
        List<Long> ids = scope(team, criteria).stream().map(ScopeRow::id).toList();
        record Key(LocalDateTime minute, String actor, String how) {
        }
        Map<Key, long[]> counts = new LinkedHashMap<>();
        Map<Key, LocalDateTime> last = new HashMap<>();
        for (com.mykyntus.entity.DossierEvent e : assignedEvents(team, ids, null)) {
            String detail = e.getDetail() == null ? "" : e.getDetail();
            int open = detail.lastIndexOf('(');
            String how = open >= 0 && detail.endsWith(")") ? detail.substring(open + 1, detail.length() - 1) : "modification";
            Key key = new Key(e.getAt().withSecond(0).withNano(0), e.getActor(), how);
            counts.computeIfAbsent(key, k -> new long[1])[0]++;
            last.merge(key, e.getAt(), (a, b) -> a.isAfter(b) ? a : b);
        }
        return counts.entrySet().stream()
                .map(en -> new DispatchMoment(last.get(en.getKey()), en.getKey().actor(), en.getKey().how(), en.getValue()[0]))
                .sorted(Comparator.comparing(DispatchMoment::at).reversed())
                .limit(40)
                .toList();
    }

    /** ASSIGNED events of the team on these dossiers (up to a time if given), oldest first. */
    private List<com.mykyntus.entity.DossierEvent> assignedEvents(Team team, List<Long> ids, LocalDateTime upTo) {
        List<com.mykyntus.entity.DossierEvent> all = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += CHUNK) {
            all.addAll(em.createQuery("select e from DossierEvent e join fetch e.dossier where e.dossier.id in :ids and e.type = :assigned"
                            + " and e.section = :section and e.fieldLabel = :label and e.at <= :upTo order by e.at asc, e.id asc",
                            com.mykyntus.entity.DossierEvent.class)
                    .setParameter("ids", ids.subList(i, Math.min(i + CHUNK, ids.size())))
                    .setParameter("assigned", com.mykyntus.entity.EventType.ASSIGNED)
                    .setParameter("section", team.section())
                    .setParameter("label", team.label())
                    .setParameter("upTo", upTo == null ? LocalDateTime.now().plusYears(1) : upTo)
                    .getResultList());
        }
        all.sort(Comparator.comparing(com.mykyntus.entity.DossierEvent::getAt).thenComparing(com.mykyntus.entity.DossierEvent::getId));
        return all;
    }

    /**
     * @param at the dispatch is put back as it was at this time (each dossier to the pilot it had then);
     *           null = as before the latest cancellation of each dossier, otherwise its last pilot
     */
    @Transactional
    public RestoreOwnersResult restoreOwners(Team team, DossierSearchRequest criteria, boolean write, String actor, LocalDateTime at) {
        Map<String, AppUser> active = piloteService.activePilotes(team);
        List<AppUser> all = piloteService.allPilotes(team);
        Set<String> teamPilots = all.stream().map(AppUser::getUsername).collect(Collectors.toSet());
        // the life cycle writes display names
        Map<String, String> usernames = new HashMap<>();
        all.forEach(u -> usernames.putIfAbsent(PiloteService.displayName(u).trim(), u.getUsername()));
        all.forEach(u -> usernames.put(u.getUsername(), u.getUsername()));

        List<ScopeRow> scope = scope(team, criteria);
        List<Long> ids = scope.stream().map(ScopeRow::id).toList();
        Map<Long, String> worker = lastWriters(team, ids, teamPilots);
        Map<Long, String> owner = at == null ? formerOwners(team, ids, usernames) : ownersAt(team, ids, usernames, at);

        Map<String, List<Long>> plan = new HashMap<>();
        long worked = 0;
        long untouched = 0;
        long kept = 0;
        long unknown = 0;
        long freed = 0;
        for (ScopeRow row : scope) {
            String w = worker.get(row.id());
            String target = w != null && active.containsKey(w) ? w : null;
            boolean touched = target != null;
            if (target == null && w == null) {
                String o = owner.get(row.id());
                target = o != null && active.containsKey(o) ? o : null;
            }
            if (target == null && at != null && w == null && row.assignedTo() != null) {
                // no pilot at that time and nobody worked on it since: back to "without pilot"
                plan.computeIfAbsent(null, k -> new ArrayList<>()).add(row.id());
                freed++;
            } else if (target == null) {
                unknown++;
            } else if (target.equals(row.assignedTo())) {
                kept++;
            } else {
                plan.computeIfAbsent(target, k -> new ArrayList<>()).add(row.id());
                if (touched) worked++;
                else untouched++;
            }
        }
        if (!write) {
            return new RestoreOwnersResult(worked, untouched, kept, unknown, null, freed);
        }
        apply(team, plan, scope, active, actor, "rendu à son pilote d'avant");
        log.info("Restore owners {} by {}: {} worked + {} untouched given back", team, actor, worked, untouched);
        return new RestoreOwnersResult(worked, untouched, kept, unknown, summarize(team, scope(team, criteria)), freed);
    }

    /** dossier id -> its pilot at that time (dossiers without pilot then are left out). */
    private Map<Long, String> ownersAt(Team team, List<Long> ids, Map<String, String> usernames, LocalDateTime at) {
        Map<Long, String> owners = new HashMap<>();
        for (com.mykyntus.entity.DossierEvent e : assignedEvents(team, ids, at)) {
            String u = e.getNewValue() == null ? null : usernames.get(e.getNewValue().trim());
            if (u == null) {
                owners.remove(e.getDossier().getId());
            } else {
                owners.put(e.getDossier().getId(), u);
            }
        }
        return owners;
    }

    /**
     * dossier id -> the pilot who had it: the last one given by the dispatch before the latest cancellation
     * of the dossier (its file cancelled by mistake), or its last pilot ever when it was never cancelled.
     */
    private Map<Long, String> formerOwners(Team team, List<Long> ids, Map<String, String> usernames) {
        Map<Long, String> owners = new HashMap<>();
        Map<Long, Boolean> frozen = new HashMap<>();
        for (int i = 0; i < ids.size(); i += CHUNK) {
            List<com.mykyntus.entity.DossierEvent> events = em.createQuery(
                            "select e from DossierEvent e where e.dossier.id in :ids and (e.type = :cancelled"
                                    + " or (e.type = :assigned and e.section = :section and e.fieldLabel = :label))"
                                    + " order by e.at desc, e.id desc", com.mykyntus.entity.DossierEvent.class)
                    .setParameter("ids", ids.subList(i, Math.min(i + CHUNK, ids.size())))
                    .setParameter("cancelled", com.mykyntus.entity.EventType.IMPORT_CANCELLED)
                    .setParameter("assigned", com.mykyntus.entity.EventType.ASSIGNED)
                    .setParameter("section", team.section())
                    .setParameter("label", team.label())
                    .getResultList();
            // newest first: before a cancellation, the first non-empty assignment is the owner of that time
            Map<Long, String> lastEver = new HashMap<>();
            Map<Long, Boolean> afterCancel = new HashMap<>();
            for (com.mykyntus.entity.DossierEvent e : events) {
                Long id = e.getDossier().getId();
                if (e.getType() == com.mykyntus.entity.EventType.IMPORT_CANCELLED) {
                    afterCancel.putIfAbsent(id, true);
                    continue;
                }
                String u = e.getNewValue() == null ? null : usernames.get(e.getNewValue().trim());
                if (u == null) {
                    continue;
                }
                lastEver.putIfAbsent(id, u);
                if (Boolean.TRUE.equals(afterCancel.get(id)) && !Boolean.TRUE.equals(frozen.get(id))) {
                    owners.put(id, u);
                    frozen.put(id, true);
                }
            }
            lastEver.forEach(owners::putIfAbsent);
        }
        return owners;
    }

    /** dossier id -> the pilot of the team who last wrote a value in the team's section (import defaults left out). */
    private Map<Long, String> lastWriters(Team team, List<Long> ids, Set<String> teamPilots) {
        Map<Long, String> writers = new HashMap<>();
        for (int i = 0; i < ids.size(); i += CHUNK) {
            em.createQuery("select v.dossier.id, v.updatedBy from DossierFieldValue v"
                            + " where v.dossier.id in :ids and v.field.section = :section and v.updatedBy is not null"
                            + " order by v.updatedAt desc", Object[].class)
                    .setParameter("ids", ids.subList(i, Math.min(i + CHUNK, ids.size())))
                    .setParameter("section", team.section())
                    .getResultList()
                    .forEach(r -> {
                        String user = (String) r[1];
                        if (teamPilots.contains(user)) {
                            writers.putIfAbsent((Long) r[0], user);
                        }
                    });
        }
        return writers;
    }

    /** Moves (part of) the dossiers of a pilot to other pilots, spread equitably. */
    @Transactional
    public DispatchResult transfer(Team team, TransferRequest request, String actor) {
        Map<String, AppUser> active = piloteService.activePilotes(team);
        if (request.from() == null || request.from().isBlank()) {
            throw ApiException.badRequest("Pilote d'origine manquant");
        }
        List<String> to = validPilotes(request.to(), active).stream().filter(p -> !p.equals(request.from())).toList();
        if (to.isEmpty()) {
            throw ApiException.badRequest("Choisissez au moins un autre pilote");
        }
        List<ScopeRow> scope = scope(team, request.criteria());
        List<ScopeRow> owned = scope.stream()
                .filter(r -> request.from().equals(r.assignedTo()) && (request.includeTreated() || !r.treated()))
                .sorted(byPriority())
                .toList();
        int count = request.count() == null ? owned.size() : Math.max(0, Math.min(request.count(), owned.size()));
        List<ScopeRow> targets = evenSample(owned, count);

        Map<String, Integer> base = new LinkedHashMap<>();
        to.forEach(p -> base.put(p, 0));
        for (ScopeRow row : scope) {
            if (!row.treated() && row.assignedTo() != null) {
                base.computeIfPresent(row.assignedTo(), (k, v) -> v + 1);
            }
        }
        Map<String, List<Long>> plan = plan(targets, base, scope, to);
        int moved = apply(team, plan, targets, active, actor, "transfert depuis " + request.from());
        return new DispatchResult(moved, summarize(team, scope(team, request.criteria())));
    }

    /** Removes the pilot of the dossiers in scope. */
    @Transactional
    public DispatchResult unassign(Team team, UnassignRequest request, String actor) {
        List<ScopeRow> scope = scope(team, request.criteria());
        List<Long> ids = scope.stream()
                .filter(r -> r.assignedTo() != null)
                .filter(r -> request.pilote() == null || request.pilote().equals(r.assignedTo()))
                .filter(r -> request.includeTreated() || !r.treated())
                .map(ScopeRow::id)
                .toList();
        Map<String, List<Long>> plan = new HashMap<>();
        plan.put(null, ids);
        int moved = apply(team, plan, null, piloteService.activePilotes(team), actor, "retrait du dispatch");
        return new DispatchResult(moved, summarize(team, scope(team, request.criteria())));
    }

    // ------------------------------------------------------------------ algorithm

    /**
     * Equal final loads (water filling on the current loads), then each dossier, by flag priority,
     * goes to the pilot with remaining room who has the fewest dossiers of that kind.
     */
    private Map<String, List<Long>> plan(List<ScopeRow> targets, Map<String, Integer> base, List<ScopeRow> scope, List<String> pilotes) {
        return plan(targets, base, scope, pilotes, null);
    }

    /**
     * @param quotas how many dossiers each pilot receives in total in this operation (base included);
     *               null = equal final loads. What does not fit in the quotas is left where it is.
     */
    private Map<String, List<Long>> plan(List<ScopeRow> targets, Map<String, Integer> base, List<ScopeRow> scope, List<String> pilotes,
                                         Map<String, Integer> quotas) {
        Map<String, List<Long>> plan = new LinkedHashMap<>();
        pilotes.forEach(p -> plan.put(p, new ArrayList<>()));
        if (targets.isEmpty()) {
            return plan;
        }
        // 1. room of each pilot: the chosen parts, or one dossier at a time to the least loaded
        Map<String, Integer> room = new HashMap<>();
        if (quotas != null) {
            int left = targets.size();
            for (String p : pilotes) {
                int r = Math.max(0, Math.min(left, quotas.getOrDefault(p, 0) - base.getOrDefault(p, 0)));
                room.put(p, r);
                left -= r;
            }
        } else {
            PriorityQueue<String> queue = new PriorityQueue<>(Comparator
                    .comparingInt((String p) -> base.get(p) + room.getOrDefault(p, 0))
                    .thenComparingInt(pilotes::indexOf));
            queue.addAll(pilotes);
            for (int i = 0; i < targets.size(); i++) {
                String p = queue.poll();
                room.merge(p, 1, Integer::sum);
                queue.add(p);
            }
        }
        // 2. kind mix: the dossiers already held count too
        Map<String, Map<String, Integer>> kinds = new HashMap<>();
        Set<Long> moving = targets.stream().map(ScopeRow::id).collect(Collectors.toSet());
        for (ScopeRow row : scope) {
            if (row.assignedTo() != null && base.containsKey(row.assignedTo()) && !row.treated() && !moving.contains(row.id())) {
                kinds.computeIfAbsent(row.assignedTo(), k -> new HashMap<>()).merge(kind(row.flags()), 1, Integer::sum);
            }
        }
        List<ScopeRow> ordered = new ArrayList<>(targets);
        ordered.sort(byPriority());
        int turn = 0;
        for (ScopeRow row : ordered) {
            String kind = kind(row.flags());
            String best = null;
            for (int i = 0; i < pilotes.size(); i++) {
                String p = pilotes.get((turn + i) % pilotes.size());
                if (room.getOrDefault(p, 0) <= 0) {
                    continue;
                }
                if (best == null) {
                    best = p;
                    continue;
                }
                int a = kinds.getOrDefault(p, Map.of()).getOrDefault(kind, 0);
                int b = kinds.getOrDefault(best, Map.of()).getOrDefault(kind, 0);
                if (a < b || (a == b && room.get(p) > room.get(best))) {
                    best = p;
                }
            }
            if (best == null) {
                // the chosen parts are full: the rest stays where it is
                break;
            }
            plan.get(best).add(row.id());
            room.merge(best, -1, Integer::sum);
            kinds.computeIfAbsent(best, k -> new HashMap<>()).merge(kind, 1, Integer::sum);
            turn++;
        }
        return plan;
    }

    /** Writes the plan (bulk updates) and one life-cycle event per dossier whose pilot changed. */
    private int apply(Team team, Map<String, List<Long>> plan, List<ScopeRow> known, Map<String, AppUser> active, String actor, String how) {
        Map<Long, String> before = new HashMap<>();
        if (known != null) {
            known.forEach(r -> before.put(r.id(), r.assignedTo()));
        } else {
            List<Long> all = plan.values().stream().flatMap(List::stream).toList();
            for (int i = 0; i < all.size(); i += CHUNK) {
                dossierRepository.findAllById(all.subList(i, Math.min(i + CHUNK, all.size())))
                        .forEach(d -> before.put(d.getId(), team.assignee(d)));
            }
        }
        LocalDateTime now = LocalDateTime.now();
        int moved = 0;
        List<DossierEvent> events = new ArrayList<>();
        for (Map.Entry<String, List<Long>> entry : plan.entrySet()) {
            String pilote = entry.getKey();
            List<Long> ids = entry.getValue().stream()
                    .filter(id -> before.containsKey(id) && !Objects.equals(before.get(id), pilote))
                    .toList();
            for (int i = 0; i < ids.size(); i += CHUNK) {
                assign(team, ids.subList(i, Math.min(i + CHUNK, ids.size())), pilote, pilote == null ? null : now);
            }
            for (Long id : ids) {
                String old = before.get(id);
                events.add(DossierEvent.builder()
                        .dossier(dossierRepository.getReferenceById(id))
                        .type(EventType.ASSIGNED)
                        .section(team.section())
                        .fieldLabel(team.label())
                        .oldValue(old == null ? null : name(old, active))
                        .newValue(pilote == null ? null : name(pilote, active))
                        .detail(pilote == null ? "Retiré du dispatch (" + how + ")" : "Attribué à " + name(pilote, active) + " (" + how + ")")
                        .actor(actor)
                        .build());
            }
            moved += ids.size();
            // the previous lead no longer works on the moved dossiers
            Map<String, List<Long>> byOld = new HashMap<>();
            for (Long id : ids) {
                String old = before.get(id);
                if (old != null) {
                    byOld.computeIfAbsent(old, k -> new ArrayList<>()).add(id);
                }
            }
            byOld.forEach((old, list) -> {
                for (int i = 0; i < list.size(); i += CHUNK) {
                    workerRepository.deleteWorker(team, old, list.subList(i, Math.min(i + CHUNK, list.size())));
                }
            });
        }
        for (int i = 0; i < events.size(); i += CHUNK) {
            eventRepository.saveAll(events.subList(i, Math.min(i + CHUNK, events.size())));
        }
        return moved;
    }

    // ------------------------------------------------------------------ helpers

    /** Bulk update of the team's assignment (property names come from the {@link Team} enum). */
    private void assign(Team team, List<Long> ids, String pilote, LocalDateTime at) {
        em.flush();
        em.createQuery("update Dossier d set d." + team.property() + " = :pilote, d." + team.dateProperty() + " = :at where d.id in :ids")
                .setParameter("pilote", pilote)
                .setParameter("at", at)
                .setParameter("ids", ids)
                .executeUpdate();
        em.clear();
    }

    private List<ScopeRow> scope(Team team, DossierSearchRequest criteria) {
        DossierSearchRequest c = criteria == null ? DossierSearchRequest.empty() : criteria;
        c.filtersOrEmpty().stream().filter(Objects::nonNull).forEach(f -> ColumnKey.parse(f.key()));
        return searchRepository.scope(c, team, progressService.treatedFields(team));
    }

    private DispatchSummary summarize(Team team, List<ScopeRow> scope) {
        Map<String, AppUser> all = piloteService.allPilotes(team).stream()
                .collect(Collectors.toMap(AppUser::getUsername, u -> u));
        // given but nobody touched yet (can be shared out again)
        Set<Long> touched = lastWriters(team, scope.stream().filter(r -> r.assignedTo() != null && !r.treated()).map(ScopeRow::id).toList(),
                all.keySet()).keySet();
        Map<String, Long> untouched = new HashMap<>();
        scope.stream().filter(r -> r.assignedTo() != null && !r.treated() && !touched.contains(r.id()))
                .forEach(r -> untouched.merge(r.assignedTo(), 1L, Long::sum));
        Map<String, long[]> counts = new LinkedHashMap<>();
        Map<String, Map<String, Long>> flags = new HashMap<>();
        Map<String, Long> unassignedFlags = new TreeMap<>(Comparator.comparingInt(DispatchService::rank).thenComparing(c -> c));
        long treated = 0;
        long unassigned = 0;
        for (ScopeRow row : scope) {
            if (row.treated()) {
                treated++;
            }
            if (row.assignedTo() == null) {
                unassigned++;
                FlagService.decode(row.flags()).forEach(f -> unassignedFlags.merge(f, 1L, Long::sum));
                continue;
            }
            long[] c = counts.computeIfAbsent(row.assignedTo(), k -> new long[2]);
            c[0]++;
            if (row.treated()) {
                c[1]++;
            }
            Map<String, Long> f = flags.computeIfAbsent(row.assignedTo(), k -> new TreeMap<>(Comparator.comparingInt(DispatchService::rank).thenComparing(x -> x)));
            FlagService.decode(row.flags()).forEach(code -> f.merge(code, 1L, Long::sum));
        }
        // every active pilot is listed, even without dossier
        all.values().stream().filter(AppUser::isActive).forEach(u -> counts.putIfAbsent(u.getUsername(), new long[2]));

        List<DispatchSummary.PiloteLoad> loads = counts.entrySet().stream()
                .map(e -> {
                    AppUser u = all.get(e.getKey());
                    return new DispatchSummary.PiloteLoad(e.getKey(), u == null ? null : u.getFullName(),
                            u != null && u.isActive(), e.getValue()[0], e.getValue()[1], flags.getOrDefault(e.getKey(), Map.of()),
                            untouched.getOrDefault(e.getKey(), 0L));
                })
                .sorted(Comparator.comparing((DispatchSummary.PiloteLoad l) -> !l.active())
                        .thenComparing(l -> (l.fullName() != null ? l.fullName() : l.username()).toLowerCase()))
                .toList();
        return new DispatchSummary(scope.size(), treated, unassigned, unassignedFlags, loads);
    }

    private static List<String> validPilotes(List<String> requested, Map<String, AppUser> active) {
        List<String> pilotes = requested == null ? List.of()
                : requested.stream().filter(Objects::nonNull).map(String::trim).distinct().toList();
        if (pilotes.isEmpty()) {
            throw ApiException.badRequest("Sélectionnez au moins un pilote");
        }
        for (String p : pilotes) {
            if (!active.containsKey(p)) {
                throw ApiException.badRequest("Pilote inconnu ou désactivé : " + p);
            }
        }
        return pilotes;
    }

    /** First flag of the dossier in priority order ("" = no flag). */
    private static String kind(String flags) {
        List<String> codes = FlagService.decode(flags);
        for (String p : PRIORITY) {
            if (codes.contains(p)) {
                return p;
            }
        }
        return codes.isEmpty() ? "" : codes.getFirst();
    }

    private static int rank(String code) {
        int i = PRIORITY.indexOf(code);
        return i < 0 ? PRIORITY.size() : i;
    }

    private static Comparator<ScopeRow> byPriority() {
        return Comparator.comparingInt((ScopeRow r) -> {
            String k = kind(r.flags());
            return k.isEmpty() ? PRIORITY.size() + 1 : rank(k);
        }).thenComparing(ScopeRow::id);
    }

    /** {@code count} rows spread over the whole (priority sorted) list, so the moved part keeps the same mix. */
    private static List<ScopeRow> evenSample(List<ScopeRow> rows, int count) {
        if (count >= rows.size()) {
            return rows;
        }
        List<ScopeRow> result = new ArrayList<>(count);
        double step = (double) rows.size() / count;
        for (int i = 0; i < count; i++) {
            result.add(rows.get((int) Math.floor(i * step)));
        }
        return result;
    }

    private static String name(String username, Map<String, AppUser> users) {
        AppUser u = users.get(username);
        return u == null ? username : PiloteService.displayName(u);
    }
}
