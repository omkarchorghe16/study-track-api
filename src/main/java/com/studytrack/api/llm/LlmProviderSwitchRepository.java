package com.studytrack.api.llm;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.EnumSet;
import java.util.Set;

/** The providers switched off in {@code llm_provider_switches}; a provider without a row is on. */
@Repository
class LlmProviderSwitchRepository {
    private final JdbcTemplate jdbcTemplate;

    LlmProviderSwitchRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    Set<LlmProvider> findSwitchedOff() {
        Set<LlmProvider> off = EnumSet.noneOf(LlmProvider.class);
        jdbcTemplate.queryForList("SELECT provider FROM study_track.llm_provider_switches WHERE NOT enabled",
                String.class).forEach(name -> off.add(LlmProvider.valueOf(name)));
        return off;
    }

    void save(LlmProvider provider, boolean enabled) {
        int updated = jdbcTemplate.update("UPDATE study_track.llm_provider_switches SET enabled = ? WHERE provider = ?",
                enabled, provider.name());
        if (updated == 0) {
            jdbcTemplate.update("INSERT INTO study_track.llm_provider_switches (provider, enabled) VALUES (?, ?)",
                    provider.name(), enabled);
        }
    }
}
