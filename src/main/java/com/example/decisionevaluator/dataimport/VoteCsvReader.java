package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.decisionevaluator.domain.VoteValue;

/** Reads and validates votes.csv (format in doc/data-import.txt). */
public final class VoteCsvReader {

    static final List<String> HEADER = List.of("id", "resolution_id", "representative_id", "value");

    public record VoteRow(long id, long resolutionId, long representativeId, VoteValue value) {
    }

    private record ResolutionAndRepresentative(long resolutionId, long representativeId) {
    }

    private VoteCsvReader() {
    }

    /**
     * @param resolutionIds ids present in the resolution table; every vote must refer to one
     * @param representativeIds ids present in the representative table; every vote must refer to one
     */
    public static List<VoteRow> read(Reader reader, String source, Set<Long> resolutionIds, Set<Long> representativeIds) {
        Set<Long> ids = new HashSet<>();
        Set<ResolutionAndRepresentative> pairs = new HashSet<>();
        return CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            long resolutionId = row.id("resolution_id");
            long representativeId = row.id("representative_id");
            VoteValue value = row.enumValue("value", VoteValue.class);
            row.unique(ids, id, "id " + id);
            row.references(resolutionIds, resolutionId, "resolution_id", "resolutions");
            row.references(representativeIds, representativeId, "representative_id", "representatives");
            row.unique(pairs, new ResolutionAndRepresentative(resolutionId, representativeId),
                    "vote by representative " + representativeId + " on resolution " + resolutionId);
            return new VoteRow(id, resolutionId, representativeId, value);
        });
    }
}
