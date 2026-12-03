package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Reads and validates party_memberships.csv (format in doc/data-import.txt). */
public final class PartyMembershipCsvReader {

    static final List<String> HEADER = List.of("id", "representative_id", "party_id", "start_date", "end_date");

    /** {@code endDate} is {@code null} for a current membership. */
    public record PartyMembershipRow(long id, long representativeId, long partyId, LocalDate startDate, LocalDate endDate) {
    }

    private record LocatedRow(PartyMembershipRow row, String location) {
    }

    private PartyMembershipCsvReader() {
    }

    /**
     * Besides the per-row checks, a representative's memberships must not overlap. Resigning from one
     * party and joining another on the same date is allowed; any other overlap, or a membership after
     * one that has not ended, is an error.
     *
     * @param representativeIds ids present in the representative table
     * @param partyIds ids present in the party table
     */
    public static List<PartyMembershipRow> read(Reader reader, String source, Set<Long> representativeIds,
            Set<Long> partyIds) {
        Set<Long> ids = new HashSet<>();
        List<LocatedRow> located = CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            long representativeId = row.id("representative_id");
            long partyId = row.id("party_id");
            LocalDate startDate = row.date("start_date");
            LocalDate endDate = row.optionalDate("end_date");
            row.unique(ids, id, "id " + id);
            row.references(representativeIds, representativeId, "representative_id", "representatives");
            row.references(partyIds, partyId, "party_id", "parties");
            if (endDate != null && endDate.isBefore(startDate)) {
                throw row.error("end_date " + endDate + " is before start_date " + startDate);
            }
            return new LocatedRow(new PartyMembershipRow(id, representativeId, partyId, startDate, endDate),
                    row.location());
        });
        checkNoOverlaps(located);
        return located.stream().map(LocatedRow::row).toList();
    }

    private static void checkNoOverlaps(List<LocatedRow> rows) {
        Map<Long, List<LocatedRow>> byRepresentative = rows.stream()
                .collect(Collectors.groupingBy(r -> r.row().representativeId()));
        for (List<LocatedRow> memberships : byRepresentative.values()) {
            List<LocatedRow> sorted = memberships.stream()
                    .sorted(Comparator.comparing((LocatedRow r) -> r.row().startDate()))
                    .toList();
            for (int i = 1; i < sorted.size(); i++) {
                PartyMembershipRow previous = sorted.get(i - 1).row();
                LocatedRow current = sorted.get(i);
                if (previous.endDate() == null || current.row().startDate().isBefore(previous.endDate())) {
                    throw new CsvImportException(current.location() + ": membership " + current.row().id()
                            + " starting " + current.row().startDate() + " overlaps membership " + previous.id()
                            + " of representative " + previous.representativeId() + " ("
                            + previous.startDate() + " to " + (previous.endDate() == null ? "current" : previous.endDate())
                            + ")");
                }
            }
        }
    }
}
