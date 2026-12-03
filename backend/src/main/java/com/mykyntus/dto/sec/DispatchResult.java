package com.mykyntus.dto.sec;

/** @param moved number of dossiers whose pilot changed */
/**
 * @param moved    dossiers whose pilot changed
 * @param followed of them, new versions (same EPS, another date) given to the pilot who already has the EPS
 */
public record DispatchResult(int moved, DispatchSummary summary, int followed) {

    public DispatchResult(int moved, DispatchSummary summary) {
        this(moved, summary, 0);
    }
}
