package com.mykyntus.dto.sec;

import com.mykyntus.dto.dossier.DossierSearchRequest;

import java.util.List;

/**
 * Chosen dossiers shared out between chosen pilots (one pilot = all to him).
 *
 * @param criteria   the dispatch scope (date, file...): the loads of the pilots are counted in it
 * @param dossierIds the dossiers to give out (taken back from their pilot if they have one)
 * @param pilotes    who receives them
 */
public record SpreadRequest(DossierSearchRequest criteria, List<Long> dossierIds, List<String> pilotes) {
}
