package com.example.decisionevaluator.api;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.decisionevaluator.api.ApiDtos.MemberVoteDetail;
import com.example.decisionevaluator.api.ApiDtos.PartyRef;
import com.example.decisionevaluator.api.ApiDtos.PartyScore;
import com.example.decisionevaluator.api.ApiDtos.PartyVoteDetails;
import com.example.decisionevaluator.api.ApiDtos.ResolutionScore;
import com.example.decisionevaluator.api.ApiDtos.ResolutionSummary;
import com.example.decisionevaluator.domain.Party;
import com.example.decisionevaluator.domain.PartyMembership;
import com.example.decisionevaluator.domain.PartyRepository;
import com.example.decisionevaluator.domain.Representative;
import com.example.decisionevaluator.domain.Resolution;
import com.example.decisionevaluator.domain.ResolutionRepository;
import com.example.decisionevaluator.domain.VoteValue;

import lombok.RequiredArgsConstructor;

/** The queries behind the REST interface (doc/data-queries.txt). */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class VotingQueryService {

    private static final Comparator<PartyScore> BY_SCORE_DESCENDING = Comparator
            .comparing(PartyScore::score, Comparator.nullsLast(Comparator.reverseOrder()))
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown resolution id(s): " + unknown);
        }

        List<PartyScore> scores = new ArrayList<>();
        for (Party party : parties.findAllByOrderByIdAsc()) {
            VoteTally overall = new VoteTally();
            List<ResolutionScore> perResolution = new ArrayList<>();
            for (Long resolutionId : new TreeSet<>(preference.keySet())) {
                Resolution resolution = preferred.get(resolutionId);
                VoteValue wanted = preference.get(resolutionId);
                VoteTally tally = new VoteTally();
                for (Representative member : membersOn(party, resolution.getDate())) {
                    MemberVote vote = MemberVote.of(resolution.voteOf(member));
                    tally.add(vote, vote.name().equals(wanted.name()));
                }
                overall.addAll(tally);
                perResolution.add(new ResolutionScore(resolutionId, party.getId(), tally.score(),
                        tally.yes, tally.no, tally.abstain, tally.absent));
            }
            scores.add(new PartyScore(party.getId(), party.getName(), overall.score(),
                    overall.yes, overall.no, overall.abstain, overall.absent, perResolution));
        }
        scores.sort(BY_SCORE_DESCENDING);
        return scores;
    }

    /**
     * The party's members on the resolution's date and how each voted.
     *
     * @throws ResponseStatusException 404 if the resolution or party does not exist
     */
    public PartyVoteDetails partyVoteDetails(long resolutionId, long partyId) {
        Resolution resolution = resolutions.findById(resolutionId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resolution " + resolutionId + " not found"));
        Party party = parties.findById(partyId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Party " + partyId + " not found"));

        VoteTally tally = new VoteTally();
        List<MemberVoteDetail> members = new ArrayList<>();
        for (Representative member : membersOn(party, resolution.getDate())) {
            MemberVote vote = MemberVote.of(resolution.voteOf(member));
            tally.add(vote, false);
            members.add(new MemberVoteDetail(member.getId(), member.getName(), vote));
        }
        return new PartyVoteDetails(summary(resolution), new PartyRef(party.getId(), party.getName()),
                tally.yes, tally.no, tally.abstain, tally.absent, members);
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
