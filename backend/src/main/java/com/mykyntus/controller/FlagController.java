package com.mykyntus.controller;

import com.mykyntus.dto.flag.FlagCreateRequest;
import com.mykyntus.dto.flag.FlagResponse;
import com.mykyntus.security.CurrentUser;
import com.mykyntus.entity.Role;
import com.mykyntus.exception.ApiException;
import com.mykyntus.service.FlagRecomputeService;
import com.mykyntus.service.FlagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Flag definitions: the 11 predefined ones + custom flags (reusable and filterable everywhere). */
@RestController
@RequestMapping("/api/flags")
@RequiredArgsConstructor
public class FlagController {

    private final FlagService flagService;
    private final FlagRecomputeService recomputeService;

    @GetMapping
    public List<FlagResponse> list() {
        return flagService.definitions();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlagResponse create(@Valid @RequestBody FlagCreateRequest request, @AuthenticationPrincipal Jwt jwt) {
        return flagService.create(request, CurrentUser.from(jwt));
    }

    /** Checks every existing dossier again and updates its automatic flags (admins only). */
    @PostMapping("/recompute")
    public Map<String, Integer> recompute(@AuthenticationPrincipal Jwt jwt) {
        Role role = CurrentUser.from(jwt).role();
        if (role != Role.ADMIN && role != Role.ADMIN_SECURISATION) {
            throw ApiException.forbidden("Réservé aux administrateurs");
        }
        int[] result = recomputeService.recomputeAll();
        return Map.of("checked", result[0], "changed", result[1]);
    }
}
