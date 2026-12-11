package com.mykyntus.dto.sec;

/**
 * "Rendre à chacun ses dossiers": every dossier back to the pilot it belonged to.
 *
 * @param worked    dossiers given back to the pilot who worked on them
 * @param untouched dossiers nobody touched, given back to the pilot who had them (before the last cancellation)
 * @param kept      dossiers already with the right pilot
 * @param unknown   dossiers that never had an (active) pilot: left as they are
 * @param summary   the dispatch after the operation (null for a preview)
 * @param freed     back to "without pilot" (they had none at the chosen time and nobody worked on them)
 */
public record RestoreOwnersResult(long worked, long untouched, long kept, long unknown, DispatchSummary summary, long freed) {
}
