package com.mykyntus.controller;

import com.mykyntus.dto.dossier.DossierSearchRequest;
import com.mykyntus.dto.sec.*;
import com.mykyntus.entity.Team;
import com.mykyntus.exception.ApiException;
import com.mykyntus.security.CurrentUser;
import com.mykyntus.service.DispatchService;
import com.mykyntus.service.PiloteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.List;

/**
 * Pilots of a team and dispatch of the teams that have one (SECURISATION, by the sécurisation admin).
 * The J pilots are not dispatched: they take their dossiers themselves.
 * Every connected user can read the members of a team (names shown in the tables).
 */
@RestController
@RequestMapping("/api/teams/{team}")
@RequiredArgsConstructor
public class TeamController {

    private final PiloteService piloteService;
    private final DispatchService dispatchService;

    @GetMapping("/pilotes")
    public List<PiloteResponse> pilotes(@PathVariable String team) {
        return piloteService.list(Team.parse(team));
    }

    @PostMapping("/dispatch/summary")
    public DispatchSummary summary(@PathVariable String team, @RequestBody DossierSearchRequest criteria, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.summary(managed(team, jwt), criteria);
    }

    @PostMapping("/dispatch")
    public DispatchResult dispatch(@PathVariable String team, @RequestBody DispatchRequest request, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.dispatch(managed(team, jwt), request, jwt.getSubject());
    }

    @PostMapping("/dispatch/assign")
    public DispatchResult assign(@PathVariable String team, @RequestBody AssignRequest request, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.assign(managed(team, jwt), request, jwt.getSubject());
    }

    /** What "Remettre en ordre" would do. */
    @PostMapping("/dispatch/repair/preview")
    public RepairResult repairPreview(@PathVariable String team, @RequestBody DossierSearchRequest criteria, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.repair(managed(team, jwt), criteria, false, jwt.getSubject());
    }

    /** Worked dossiers back to their pilot, untouched ones taken back. */
    @PostMapping("/dispatch/repair")
    public RepairResult repair(@PathVariable String team, @RequestBody DossierSearchRequest criteria, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.repair(managed(team, jwt), criteria, true, jwt.getSubject());
    }

    /** What "Rendre à chacun ses dossiers" would do. */
    @PostMapping("/dispatch/restore-owners/preview")
    public RestoreOwnersResult restoreOwnersPreview(@PathVariable String team, @RequestBody DossierSearchRequest criteria,
                                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime at,
                                                   @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.restoreOwners(managed(team, jwt), criteria, false, jwt.getSubject(), at);
    }

    /** Every dossier back to its pilot (as at "at", or as before the last cancellation): worked and untouched ones. */
    @PostMapping("/dispatch/restore-owners")
    public RestoreOwnersResult restoreOwners(@PathVariable String team, @RequestBody DossierSearchRequest criteria,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime at,
                                             @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.restoreOwners(managed(team, jwt), criteria, true, jwt.getSubject(), at);
    }

    /** The operations that changed the pilots of the scope, newest first. */
    @PostMapping("/dispatch/history")
    public List<DispatchMoment> history(@PathVariable String team, @RequestBody DossierSearchRequest criteria, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.history(managed(team, jwt), criteria);
    }

    /** Chosen dossiers shared out between chosen pilots. */
    @PostMapping("/dispatch/spread")
    public DispatchResult spread(@PathVariable String team, @RequestBody SpreadRequest request, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.spread(managed(team, jwt), request, jwt.getSubject());
    }

    @PostMapping("/dispatch/transfer")
    public DispatchResult transfer(@PathVariable String team, @RequestBody TransferRequest request, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.transfer(managed(team, jwt), request, jwt.getSubject());
    }

    @PostMapping("/dispatch/unassign")
    public DispatchResult unassign(@PathVariable String team, @RequestBody UnassignRequest request, @AuthenticationPrincipal Jwt jwt) {
        return dispatchService.unassign(managed(team, jwt), request, jwt.getSubject());
    }

    /** The team, if the connected user is the admin who dispatches it. */
    private static Team managed(String value, Jwt jwt) {
        Team team = Team.parse(value);
        if (!team.dispatched() || CurrentUser.from(jwt).role() != team.adminRole()) {
            throw ApiException.forbidden("Vous ne gérez pas le dispatch de l'équipe " + team.label());
        }
        return team;
    }
}
