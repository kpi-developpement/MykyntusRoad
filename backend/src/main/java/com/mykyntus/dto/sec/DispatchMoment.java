package com.mykyntus.dto.sec;

import java.time.LocalDateTime;

/**
 * One operation that changed the pilots of the scope (a dispatch, a manual change...): the dispatch can
 * be put back as it was right after it.
 *
 * @param at     time of its last change (the state to restore is the one at that time)
 * @param actor  who did it
 * @param how    what it was ("dispatch", "modification manuelle", "remise en ordre"...)
 * @param count  dossiers it changed
 */
public record DispatchMoment(LocalDateTime at, String actor, String how, long count) {
}
