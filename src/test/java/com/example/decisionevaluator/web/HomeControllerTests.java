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
        // The description is the card's heading, with its keywords in bold in place of a title.
        Element description = first.selectFirst("legend.resolution-description");
        assertThat(description.text())
                .isEqualTo("Approve the municipal budget for 2026, including the new school renovation fund.");
        assertThat(description.select("strong.resolution-keywords").text()).isEqualTo("municipal budget for 2026");
        assertThat(first.select(".resolution-title")).isEmpty();
        assertThat(first.select("input[type=radio][name=1]").eachAttr("value")).containsExactly("YES", "NO", "IGNORE");
        assertThat(first.select("input[name=1][checked]").attr("value")).isEqualTo("IGNORE");
        assertThat(resolutions.get(2).select("strong.resolution-keywords").text()).isEqualTo("main library opening hours");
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

        List<Element> parties = scores.select("ol.party-scores > li.party");
        // Same ranking as the query for resolution 1 alone (see VotingQueryServiceTests).
        assertThat(parties).extracting(p -> p.attr("data-party-id")).containsExactly("1", "5", "2", "3", "4", "6");
        assertThat(parties.get(2).select(".party-name").text()).isEqualTo("Green Horizon");
        assertThat(parties.get(2).attr("data-score")).isEqualTo("0.5");
        assertThat(scores.select("ol.party-scores").attr("data-preference-count")).isEqualTo("1");
    }

    @Test
    void severalChoicesAreAllIncluded() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").param("3", "IGNORE"), 200);

        assertThat(scores.select("li.party")).extracting(p -> p.attr("data-party-id"))
                .containsExactly("5", "1", "2", "3", "4", "6");
        assertThat(scores.select("ol.party-scores").attr("data-preference-count")).isEqualTo("2");
        // The ranking list is named by the "Parties" heading.
        assertThat(scores.select("ol.party-scores").attr("aria-labelledby")).isEqualTo("parties-heading");
    }

    @Test
    void onlyIgnoredResolutionsShowTheHint() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "IGNORE").param("2", "IGNORE"), 200);

        assertThat(scores.select(".scores-hint")).hasSize(1);
        assertThat(scores.select("ol.party-scores")).isEmpty();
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

    /**
     * The ranking is an ordered list with one card per party: rank, name and score. Per-resolution
     * results and vote counts are not shown.
     */
    @Test
    void eachPartyIsOneCardWithRankNameAndScore() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").param("3", "IGNORE"), 200);

        List<Element> parties = scores.select("ol.party-scores > li.party");
        assertThat(parties).hasSize(6).allSatisfy(party -> assertThat(party.children()).extracting(Element::className)
                .containsExactly("party-rank", "party-name", "score"));
        assertThat(parties).extracting(p -> p.selectFirst(".party-rank").text()).containsExactly("1", "2", "3", "4", "5", "6");
        // The rank is decorative (the list itself is ordered); screen readers skip it.
        assertThat(parties.get(0).selectFirst(".party-rank").attr("aria-hidden")).isEqualTo("true");
        assertThat(scores.select("table, thead, tbody")).isEmpty();
        Element greenHorizon = scores.selectFirst("li.party[data-party-id=2]");
        assertThat(greenHorizon.select(".party-name").text()).isEqualTo("Green Horizon");
        assertThat(greenHorizon.select(".score-value")).hasSize(1);
        assertThat(scores.select("[data-resolution-id], .resolution-name, .vote-count")).isEmpty();
        assertThat(scores.select(".representative, [data-representative-id]")).isEmpty();
    }
}
