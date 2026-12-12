package com.example.decisionevaluator.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import jakarta.servlet.http.Cookie;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The htmx UI (doc/ui-specification-phase-1.txt) against the imported sample data. */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class HomeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    private Document html(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        String body = mockMvc.perform(request).andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return Jsoup.parse(body);
    }

    @Test
    void pageListsResolutionsWithYesNoIgnoreChoices() throws Exception {
        Document page = html(get("/"), 200);

        List<Element> resolutions = page.select("li.resolution");
        assertThat(resolutions).hasSize(3);
        Element first = resolutions.get(0);
        assertThat(first.select(".resolution-title").text()).isEqualTo("Municipal budget 2026");
        assertThat(first.select(".resolution-description").text()).contains("school renovation");
        assertThat(first.select("input[type=radio][name=1]").eachAttr("value")).containsExactly("YES", "NO", "IGNORE");
        assertThat(first.select("input[name=1][checked]").attr("value")).isEqualTo("IGNORE");
        // Resolution 3 has no description.
        assertThat(resolutions.get(2).select(".resolution-description")).isEmpty();
    }

    @Test
    void formFetchesScoresOnEveryChange() throws Exception {
        Document page = html(get("/"), 200);

        Element form = page.selectFirst("form#preference-form");
        assertThat(form.attr("hx-get")).isEqualTo("/ui/scores");
        assertThat(form.attr("hx-trigger")).isEqualTo("change");
        assertThat(form.attr("hx-target")).isEqualTo("#scores");
        assertThat(page.select("#scores .scores-hint")).hasSize(1);
        assertThat(page.select("script[src*=htmx.min.js]")).hasSize(1);
    }

    @Test
    void scoresAreShownBestMatchFirstAndIgnoredResolutionsAreLeftOut() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "IGNORE").param("3", "IGNORE"), 200);

        List<Element> parties = scores.select("tbody.party");
        // Same ranking as the query for resolution 1 alone (see VotingQueryServiceTests).
        assertThat(parties).extracting(p -> p.attr("data-party-id")).containsExactly("1", "5", "2", "3", "4", "6");
        assertThat(parties.get(2).select(".party-name").text()).isEqualTo("Green Horizon");
        assertThat(parties.get(2).attr("data-score")).isEqualTo("0.5");
        assertThat(parties.get(2).select(".vote-count-abstain").text()).isEqualTo("1");
        assertThat(scores.select("table").attr("data-preference-count")).isEqualTo("1");
    }

    @Test
    void severalChoicesAreAllIncluded() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").param("3", "IGNORE"), 200);

        assertThat(scores.select("tbody.party")).extracting(p -> p.attr("data-party-id"))
                .containsExactly("5", "1", "2", "3", "4", "6");
        assertThat(scores.select("table").attr("data-preference-count")).isEqualTo("2");
    }

    @Test
    void onlyIgnoredResolutionsShowTheHint() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "IGNORE").param("2", "IGNORE"), 200);

        assertThat(scores.select(".scores-hint")).hasSize(1);
        assertThat(scores.select("table")).isEmpty();
        assertThat(html(get("/ui/scores"), 200).select(".scores-hint")).hasSize(1);
    }

    @Test
    void invalidRequestsGetAnHtmlErrorAndAreLogged(CapturedOutput output) throws Exception {
        // Shown in the user's language (English via the lang cookie); logged in English.
        Document invalidValue = html(get("/ui/scores").param("1", "MAYBE").cookie(new Cookie("lang", "en")), 400);
        assertThat(invalidValue.select(".scores-error").text())
                .isEqualTo("Preference for resolution 1 must be YES or NO but was 'MAYBE'");

        Document unknownResolution = html(get("/ui/scores").param("99", "YES").cookie(new Cookie("lang", "en")), 400);
        assertThat(unknownResolution.select(".scores-error").text()).isEqualTo("Unknown resolution id(s): [99]");

        assertThat(output.getOut())
                .containsPattern("ERROR .*RequestErrors\\s*: 400 Bad Request: Preference for resolution 1 must be YES or NO")
                .containsPattern("ERROR .*RequestErrors\\s*: 400 Bad Request: Unknown resolution id\\(s\\): \\[99\\]");
    }

    /*
     * Green Horizon (party 2) members: rep 1 and rep 5. Resolution 1: rep 1 YES, rep 5 ABSTAIN.
     * Resolution 2: rep 1 NO, rep 5 YES. Representatives themselves are not listed.
     */
    @Test
    void eachPartyShowsItsVotesOnEveryChosenResolution() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").param("3", "IGNORE"), 200);

        Element greenHorizon = scores.selectFirst("tbody.party[data-party-id=2]");
        List<Element> votes = greenHorizon.select("tr.party-resolution-votes");
        // Name and score appear once, spanning the party's resolution rows; no separate summary row.
        assertThat(greenHorizon.select("tr")).hasSize(2);
        assertThat(greenHorizon.select(".party-name").eachText()).containsExactly("Green Horizon");
        assertThat(greenHorizon.selectFirst(".party-name").attr("rowspan")).isEqualTo("2");
        assertThat(greenHorizon.select(".score")).hasSize(1);
        assertThat(votes).extracting(r -> r.select(".resolution-name").text())
                .containsExactly("Municipal budget 2026", "Extend tram line 4");
        assertThat(votes).extracting(r -> r.select(".vote-count").eachText())
                .containsExactly(List.of("1", "0", "1", "0"), List.of("1", "1", "0", "0"));
        // Ignored resolution 3 is not shown; every party has one row per chosen resolution.
        assertThat(scores.select("tr.party-resolution-votes[data-resolution-id=3]")).isEmpty();
        assertThat(scores.select("tr.party-resolution-votes")).hasSize(6 * 2);
        assertThat(scores.select(".representative, [data-representative-id]")).isEmpty();
    }

    /** Party 6's member has no vote on resolution 2: it shows as absent. */
    @Test
    void absentVotesAreShownPerResolution() throws Exception {
        Document scores = html(get("/ui/scores").param("2", "NO"), 200);

        Element row = scores.selectFirst("tr.party-resolution-votes[data-party-id=6][data-resolution-id=2]");
        assertThat(row.select(".vote-count-absent").text()).isEqualTo("1");
        assertThat(row.select(".vote-count-yes, .vote-count-no, .vote-count-abstain").eachText())
                .containsExactly("0", "0", "0");
    }
}
