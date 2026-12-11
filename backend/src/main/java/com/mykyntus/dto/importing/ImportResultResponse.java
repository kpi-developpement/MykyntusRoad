package com.mykyntus.dto.importing;

import java.util.List;

/**
 * @param updatedRows   dossiers already known (same EPS, same date): their pilots and work are kept
 * @param unchangedRows of them, the ones the file did not change at all
 */
public record ImportResultResponse(Long batchId, String fileName, int totalRows, int createdRows,
                                   int updatedRows, int skippedRows, List<String> columns,
                                   List<String> newColumns, List<String> warnings, int unchangedRows) {
}
