package com.mykyntus.config;

import com.mykyntus.entity.Dossier;
import com.mykyntus.repository.DossierRepository;
import com.mykyntus.service.FlagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Creates the 11 predefined flags and computes the flags of the dossiers imported before flags existed.
 * When the detection rules change ({@link FlagService#RULES_VERSION}), the automatic flags of every dossier
 * are recomputed once (flags changed by hand are kept).
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class FlagBootstrap implements ApplicationRunner {

    private static final int CHUNK = 500;

    private final FlagService flagService;
    private final DossierRepository dossierRepository;
    private final TransactionTemplate transactionTemplate;
    private final JdbcTemplate jdbc;

    private static final String VERSION_KEY = "flag_rules_version";

    @Override
    public void run(ApplicationArguments args) {
        flagService.seedBuiltins();
        jdbc.execute("CREATE TABLE IF NOT EXISTS app_setting (setting_key VARCHAR(100) PRIMARY KEY, setting_value VARCHAR(255))");
        List<String> stored = jdbc.queryForList("SELECT setting_value FROM app_setting WHERE setting_key = ?", String.class, VERSION_KEY);
        boolean rulesChanged = stored.isEmpty() || !FlagService.RULES_VERSION.equals(stored.getFirst());
        List<Long> ids = rulesChanged ? dossierRepository.findIdsWithAutomaticFlags() : dossierRepository.findIdsWithoutFlags();
        for (int i = 0; i < ids.size(); i += CHUNK) {
            List<Long> chunk = ids.subList(i, Math.min(i + CHUNK, ids.size()));
            transactionTemplate.executeWithoutResult(status -> {
                for (Dossier d : dossierRepository.findWithRawData(chunk)) {
                    flagService.applyAutomatic(d);
                }
            });
        }
        if (!ids.isEmpty()) {
            log.info("Flags computed for {} existing dossiers{}", ids.size(), rulesChanged ? " (new detection rules)" : "");
        }
        if (rulesChanged) {
            if (stored.isEmpty()) {
                jdbc.update("INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?)", VERSION_KEY, FlagService.RULES_VERSION);
            } else {
                jdbc.update("UPDATE app_setting SET setting_value = ? WHERE setting_key = ?", FlagService.RULES_VERSION, VERSION_KEY);
            }
        }
    }
}
