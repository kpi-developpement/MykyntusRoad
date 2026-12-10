package com.mykyntus.dto.sec;

import com.mykyntus.dto.dossier.DossierSearchRequest;

import java.util.List;
import java.util.Map;

/**
 * @param criteria         the scope (date, file, flags)
 * @param pilotes          who receives
 * @param onlyUnassigned   always true now (what is given stays given)
 * @param includeUntouched also share out again the dossiers already given but that nobody touched yet
 *                         (e.g. a pilot joins the team)
 * @param quotas           how many each pilot receives (null = equal parts)
 */
public record DispatchRequest(DossierSearchRequest criteria, List<String> pilotes, boolean onlyUnassigned,
                              Boolean includeUntouched, Map<String, Integer> quotas) {

    public DispatchRequest(DossierSearchRequest criteria, List<String> pilotes, boolean onlyUnassigned) {
        this(criteria, pilotes, onlyUnassigned, false, null);
    }

    public boolean untouchedToo() {
        return Boolean.TRUE.equals(includeUntouched);
    }
}
