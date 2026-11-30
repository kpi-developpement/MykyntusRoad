package com.mykyntus.service;

import com.mykyntus.entity.Dossier;
import com.mykyntus.repository.DossierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Objects;

/** Recomputes the automatic flags of existing dossiers, by chunks (flags changed by hand are kept). */
@Service
@RequiredArgsConstructor
public class FlagRecomputeService {

    private static final int CHUNK = 500;

    private final FlagService flagService;
    private final DossierRepository dossierRepository;
    private final TransactionTemplate transactionTemplate;

    /** @return [dossiers checked, dossiers whose flags changed] */
    public int[] recompute(List<Long> ids) {
        int changed = 0;
        for (int i = 0; i < ids.size(); i += CHUNK) {
            List<Long> chunk = ids.subList(i, Math.min(i + CHUNK, ids.size()));
            Integer n = transactionTemplate.execute(status -> {
                int c = 0;
                for (Dossier d : dossierRepository.findWithRawData(chunk)) {
                    String before = d.getFlags();
                    flagService.applyAutomatic(d);
                    if (!Objects.equals(before, d.getFlags())) {
                        c++;
                    }
                }
                return c;
            });
            changed += n == null ? 0 : n;
        }
        return new int[]{ids.size(), changed};
    }

    /** Every dossier whose flags are still automatic. */
    public int[] recomputeAll() {
        return recompute(dossierRepository.findIdsWithAutomaticFlags());
    }
}
