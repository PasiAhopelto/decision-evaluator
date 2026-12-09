package com.example.decisionevaluator.query;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

import com.example.decisionevaluator.domain.VoteValue;

/**
 * Parses the user's preference from request parameters of the form {@code <resolution id>=YES|NO}.
 * Used by the htmx UI's score request.
 */
public final class PreferenceParser {

    private PreferenceParser() {
    }

    /**
     * @throws ResponseStatusException 400 if there are no parameters, a name is not a resolution id, a
     *         resolution has several values, or a value is not YES or NO (case-insensitive)
     */
    public static Map<Long, VoteValue> parse(MultiValueMap<String, String> parameters) {
        if (parameters.isEmpty()) {
            throw RequestErrors.badRequest("Give at least one preference as <resolution id>=YES|NO, e.g. ?1=YES&2=NO");
        }
        Map<Long, VoteValue> preference = new LinkedHashMap<>();
        parameters.forEach((key, values) -> {
            long resolutionId;
            try {
                resolutionId = Long.parseLong(key);
            } catch (NumberFormatException e) {
                throw RequestErrors.badRequest("Parameter name must be a resolution id but was '" + key + "'");
            }
            if (values.size() != 1) {
                throw RequestErrors.badRequest("Resolution " + resolutionId + " has " + values.size() + " values; give exactly one");
            }
            String value = values.get(0).strip().toUpperCase(Locale.ROOT);
            if (!value.equals("YES") && !value.equals("NO")) {
                throw RequestErrors.badRequest("Preference for resolution " + resolutionId + " must be YES or NO but was '"
                        + values.get(0) + "'");
            }
            preference.put(resolutionId, VoteValue.valueOf(value));
        });
        return preference;
    }
}
