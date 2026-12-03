package com.mykyntus.dto.sec;

/**
 * "Remettre en ordre" the dispatch of a scope (date...).
 *
 * @param returned dossiers given back to the pilot who worked on them
 * @param gathered untouched dossiers taken back from their pilot (now without pilot, ready to dispatch)
 * @param kept     dossiers already right (with the pilot who worked on them, or untouched and without pilot)
 * @param orphans  dossiers worked by a pilot whose account is deactivated (left as they are)
 * @param summary  the dispatch after the repair (null for a preview)
 */
public record RepairResult(long returned, long gathered, long kept, long orphans, DispatchSummary summary) {
}
