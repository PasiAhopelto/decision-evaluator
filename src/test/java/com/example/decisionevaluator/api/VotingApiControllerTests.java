package com.example.decisionevaluator.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Runs the REST interface against the sample data imported from src/main/resources/data. Expected
 * scores are worked out by hand from those files; the comments show the relevant rows.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class VotingApiControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsResolutionsByDate() throws Exception {
        mockMvc.perform(get("/api/resolutions"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Municipal budget 2026"))
                .andExpect(jsonPath("$[0].description").value(containsString("school renovation")))
                .andExpect(jsonPath("$[0].date").value("2026-01-15"))
                .andExpect(jsonPath("$[2].description").value(nullValue()));
    }

    /*
     * Resolution 1 (2026-01-15), members on that date and their votes:
     * party 1: rep 2 YES | party 2: rep 1 YES (joined 2025-06-30), rep 5 ABSTAIN | party 3: rep 3 NO
     * (rep 7 left 2025-12-31) | party 4: nobody (rep 4 left 2024-03-15) | party 5: rep 4 YES | party 6: rep 6 NO
     */
    @Test
    void scoresPartiesForOneResolution() throws Exception {
        mockMvc.perform(get("/api/parties/scores").param("1", "YES"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].partyId", contains(1, 5, 2, 3, 4, 6)))
                .andExpect(jsonPath("$[0].score").value(1.0))
                .andExpect(jsonPath("$[2].partyName").value("Green Horizon"))
                .andExpect(jsonPath("$[2].score").value(0.5))
                .andExpect(jsonPath("$[2].yes").value(1))
                .andExpect(jsonPath("$[2].abstain").value(1))
                .andExpect(jsonPath("$[3].score").value(0.0))
                // Party 4 has no members: score 0, ordered among the other zero scores by id.
                .andExpect(jsonPath("$[4].partyId").value(4))
                .andExpect(jsonPath("$[4].score").value(0.0))
                .andExpect(jsonPath("$[4].resolutions[0].score").value(0.0))
                .andExpect(jsonPath("$[4].yes").value(0))
                .andExpect(jsonPath("$[4].absent").value(0));
    }

    /*
     * Adds resolution 2 (2026-02-03) with preference NO. Rep 6 (party 6) has no vote on it: ABSENT.
     * Party 1: rep 2 voted YES on resolution 2, so 1 match of 2.
     */
    @Test
    void scoresPartiesOverSeveralResolutionsCountingAbsentVotes() throws Exception {
        mockMvc.perform(get("/api/parties/scores").param("1", "YES").param("2", "no"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].partyId", contains(5, 1, 2, 3, 4, 6)))
                .andExpect(jsonPath("$[1].score").value(0.5))
                .andExpect(jsonPath("$[1].resolutions[*].resolutionId", contains(1, 2)))
                .andExpect(jsonPath("$[1].resolutions[*].score", contains(1.0, 0.0)))
                .andExpect(jsonPath("$[5].partyId").value(6))
                .andExpect(jsonPath("$[5].score").value(0.0))
                .andExpect(jsonPath("$[5].no").value(1))
                .andExpect(jsonPath("$[5].absent").value(1))
                .andExpect(jsonPath("$[5].resolutions[1].absent").value(1))
                .andExpect(jsonPath("$[5].resolutions[1].partyId").value(6));
    }

    @Test
    void rejectsInvalidPreferences() throws Exception {
        mockMvc.perform(get("/api/parties/scores"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("at least one preference")));
        mockMvc.perform(get("/api/parties/scores").param("1", "ABSTAIN"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Preference for resolution 1 must be YES or NO but was 'ABSTAIN'"));
        mockMvc.perform(get("/api/parties/scores").param("abc", "YES"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("must be a resolution id")));
        mockMvc.perform(get("/api/parties/scores").param("1", "YES", "NO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("give exactly one")));
        mockMvc.perform(get("/api/parties/scores").param("99", "YES"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unknown resolution id(s): [99]"));
    }

    @Test
    void showsPartyMembersAndTheirVotesOnAResolution() throws Exception {
        mockMvc.perform(get("/api/resolutions/1/parties/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution.id").value(1))
                .andExpect(jsonPath("$.party.name").value("Green Horizon"))
                .andExpect(jsonPath("$.yes").value(1))
                .andExpect(jsonPath("$.abstain").value(1))
                .andExpect(jsonPath("$.members[*].representativeId", contains(1, 5)))
                .andExpect(jsonPath("$.members[*].vote", contains("YES", "ABSTAIN")))
                .andExpect(jsonPath("$.members[0].name").value("Aino Virtanen"));
    }

    @Test
    void detailsShowAbsentMembersAndEmptyParties() throws Exception {
        mockMvc.perform(get("/api/resolutions/2/parties/6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].vote").value("ABSENT"))
                .andExpect(jsonPath("$.absent").value(1));
        mockMvc.perform(get("/api/resolutions/1/parties/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members", hasSize(0)));
    }

    @Test
    void errorsAreWrittenToTheErrorLog(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/api/parties/scores").param("1", "MAYBE")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/parties/scores").param("98", "YES")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/resolutions/97/parties/1")).andExpect(status().isNotFound());

        assertThat(output.getOut())
                .containsPattern("ERROR .*ApiErrors\\s*: 400 Bad Request: Preference for resolution 1 must be YES or NO but was 'MAYBE'")
                .containsPattern("ERROR .*: 400 Bad Request: Unknown resolution id\\(s\\): \\[98\\]")
                .containsPattern("ERROR .*: 404 Not Found: Resolution 97 not found");
    }

    @Test
    void detailsReturn404ForUnknownIds() throws Exception {
        mockMvc.perform(get("/api/resolutions/99/parties/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Resolution 99 not found"));
        mockMvc.perform(get("/api/resolutions/1/parties/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Party 99 not found"));
    }
}
