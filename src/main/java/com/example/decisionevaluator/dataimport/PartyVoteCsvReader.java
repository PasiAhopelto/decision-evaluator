package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and validates party_votes.csv (format in doc/data-import.txt). */
public final class PartyVoteCsvReader {

    static final List<String> HEADER = List.of("id", "resolution_id", "party_id", "yes", "no", "abstain", "absent");

    /** How many YES, NO, ABSTAIN and ABSENT votes a party gave on a resolution. */
    public record PartyVoteRow(long id, long resolutionId, long partyId, int yes, int no, int abstain, int absent) {
    }

    private record ResolutionAndParty(long resolutionId, long partyId) {
    }

    private PartyVoteCsvReader() {
    }

    /**
     * @param resolutionIds ids present in the resolution table; every row must refer to one
     * @param partyIds ids present in the party table; every row must refer to one
     * @throws CsvImportException if the content does not follow the format; the message names the line
     */
    public static List<PartyVoteRow> read(Reader reader, String source, Set<Long> resolutionIds, Set<Long> partyIds) {
        Set<Long> ids = new HashSet<>();
        Set<ResolutionAndParty> pairs = new HashSet<>();
        return CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            long resolutionId = row.id("resolution_id");
            long partyId = row.id("party_id");
            PartyVoteRow votes = new PartyVoteRow(id, resolutionId, partyId,
                    row.count("yes"), row.count("no"), row.count("abstain"), row.count("absent"));
            row.unique(ids, id, "id " + id);
            row.references(resolutionIds, resolutionId, "resolution_id", "resolutions");
            row.references(partyIds, partyId, "party_id", "parties");
            row.unique(pairs, new ResolutionAndParty(resolutionId, partyId),
                    "votes of party " + partyId + " on resolution " + resolutionId);
            return votes;
        });
    }
}
