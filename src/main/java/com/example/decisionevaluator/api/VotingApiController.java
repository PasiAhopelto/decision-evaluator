package com.example.decisionevaluator.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.decisionevaluator.api.ApiDtos.PartyScore;
import com.example.decisionevaluator.api.ApiDtos.PartyVoteDetails;
import com.example.decisionevaluator.api.ApiDtos.ResolutionSummary;
import com.example.decisionevaluator.domain.VoteValue;

import lombok.RequiredArgsConstructor;

/**
 * JSON REST interface described in doc/data-queries.txt; example requests are in doc/api-examples.txt.
 * Errors are returned as RFC 9457 problem details.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class VotingApiController {

    private final VotingQueryService queries;

    @GetMapping("/resolutions")
    public List<ResolutionSummary> resolutions() {
        return queries.listResolutions();
    }

    /**
     * The user's preference is given as query parameters: resolution id = YES or NO, e.g.
     * {@code /api/parties/scores?1=YES&2=NO}.
     */
    @GetMapping("/parties/scores")
    public List<PartyScore> scoreParties(@RequestParam MultiValueMap<String, String> preference) {
        return queries.scoreParties(parsePreference(preference));
    }

    @GetMapping("/resolutions/{resolutionId}/parties/{partyId}")
    public PartyVoteDetails partyVoteDetails(@PathVariable long resolutionId, @PathVariable long partyId) {
        return queries.partyVoteDetails(resolutionId, partyId);
    }

    private static Map<Long, VoteValue> parsePreference(MultiValueMap<String, String> parameters) {
        if (parameters.isEmpty()) {
            throw badRequest("Give at least one preference as <resolution id>=YES|NO, e.g. ?1=YES&2=NO");
        }
        Map<Long, VoteValue> preference = new LinkedHashMap<>();
        parameters.forEach((key, values) -> {
            long resolutionId;
            try {
                resolutionId = Long.parseLong(key);
            } catch (NumberFormatException e) {
                throw badRequest("Parameter name must be a resolution id but was '" + key + "'");
            }
            if (values.size() != 1) {
                throw badRequest("Resolution " + resolutionId + " has " + values.size() + " values; give exactly one");
            }
            String value = values.get(0).strip().toUpperCase(Locale.ROOT);
            if (!value.equals("YES") && !value.equals("NO")) {
                throw badRequest("Preference for resolution " + resolutionId + " must be YES or NO but was '"
                        + values.get(0) + "'");
            }
            preference.put(resolutionId, VoteValue.valueOf(value));
        });
        return preference;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
