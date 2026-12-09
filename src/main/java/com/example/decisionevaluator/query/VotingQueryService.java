package com.example.decisionevaluator.query;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.decisionevaluator.query.QueryResults.PartyScore;
import com.example.decisionevaluator.query.QueryResults.ResolutionScore;
import com.example.decisionevaluator.query.QueryResults.ResolutionSummary;
import com.example.decisionevaluator.domain.Party;
import com.example.decisionevaluator.domain.PartyMembership;
import com.example.decisionevaluator.domain.PartyRepository;
import com.example.decisionevaluator.domain.Representative;
import com.example.decisionevaluator.domain.Resolution;
import com.example.decisionevaluator.domain.ResolutionRepository;
import com.example.decisionevaluator.domain.VoteValue;

import lombok.RequiredArgsConstructor;

/** Voting queries and party scoring as defined in doc/data-queries.txt, used by the htmx UI. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class VotingQueryService {

    private static final Comparator<PartyScore> BY_SCORE_DESCENDING = Comparator
            .comparingDouble(PartyScore::score).reversed()
            .thenComparingLong(PartyScore::partyId);

    private final PartyRepository parties;
    private final ResolutionRepository resolutions;

    public List<ResolutionSummary> listResolutions() {
        return resolutions.findAllByOrderByDateAscIdAsc().stream().map(VotingQueryService::summary).toList();
    }

    /**
     * Scores every party against the user's preference (resolution id to YES or NO), best match first.
     *
     * @throws ResponseStatusException 400 if a resolution id does not exist
     */
    public List<PartyScore> scoreParties(Map<Long, VoteValue> preference) {
        Map<Long, Resolution> preferred = resolutions.findAllByIdIn(preference.keySet()).stream()
                .collect(Collectors.toMap(Resolution::getId, Function.identity()));
        Set<Long> unknown = new TreeSet<>(preference.keySet());
        unknown.removeAll(preferred.keySet());
        if (!unknown.isEmpty()) {
            throw RequestErrors.badRequest("Unknown resolution id(s): " + unknown);
        }

        // Same order as the resolutions are listed to the user.
        List<Resolution> inDateOrder = preferred.values().stream()
                .sorted(Comparator.comparing(Resolution::getDate).thenComparing(Resolution::getId))
                .toList();

        List<PartyScore> scores = new ArrayList<>();
        for (Party party : parties.findAllByOrderByIdAsc()) {
            VoteTally overall = new VoteTally();
            List<ResolutionScore> perResolution = new ArrayList<>();
            for (Resolution resolution : inDateOrder) {
                VoteValue wanted = preference.get(resolution.getId());
                VoteTally tally = new VoteTally();
                for (Representative member : membersOn(party, resolution.getDate())) {
                    MemberVote vote = MemberVote.of(resolution.voteOf(member));
                    tally.add(vote, vote.name().equals(wanted.name()));
                }
                overall.addAll(tally);
                perResolution.add(new ResolutionScore(resolution.getId(), resolution.getTitle(), party.getId(),
                        tally.score(), tally.yes, tally.no, tally.abstain, tally.absent));
            }
            scores.add(new PartyScore(party.getId(), party.getName(), overall.score(),
                    overall.yes, overall.no, overall.abstain, overall.absent, perResolution));
        }
        scores.sort(BY_SCORE_DESCENDING);
        return scores;
    }

    /** Representatives whose membership in {@code party} was in effect on {@code date}, by id. */
    private static List<Representative> membersOn(Party party, LocalDate date) {
        return party.getMemberships().stream()
                .filter(m -> m.isActiveOn(date))
                .map(PartyMembership::getRepresentative)
                .distinct()
                .sorted(Comparator.comparing(Representative::getId))
                .toList();
    }

    private static ResolutionSummary summary(Resolution resolution) {
        return new ResolutionSummary(resolution.getId(), resolution.getTitle(), resolution.getDescription(),
                resolution.getDate());
    }
}
