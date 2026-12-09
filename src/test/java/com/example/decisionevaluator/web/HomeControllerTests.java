package com.example.decisionevaluator.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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

        List<Element> rows = scores.select("tr.party-score");
        // Same ranking as the query for resolution 1 alone (see VotingQueryServiceTests).
        assertThat(rows).extracting(r -> r.attr("data-party-id")).containsExactly("1", "5", "2", "3", "4", "6");
        assertThat(rows.get(2).select(".party-name").text()).isEqualTo("Green Horizon");
        assertThat(rows.get(2).select(".score").text()).isEqualTo("50%");
        assertThat(rows.get(2).select(".vote-count-abstain").text()).isEqualTo("1");
        assertThat(scores.select(".preference-count").text()).isEqualTo("1");
    }

    @Test
    void severalChoicesAreAllIncluded() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").param("3", "IGNORE"), 200);

        assertThat(scores.select("tr.party-score")).extracting(r -> r.attr("data-party-id"))
                .containsExactly("5", "1", "2", "3", "4", "6");
        assertThat(scores.select(".preference-count").text()).isEqualTo("2");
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
        Document invalidValue = html(get("/ui/scores").param("1", "MAYBE"), 400);
        assertThat(invalidValue.select(".scores-error").text())
                .isEqualTo("Preference for resolution 1 must be YES or NO but was 'MAYBE'");

        Document unknownResolution = html(get("/ui/scores").param("99", "YES"), 400);
        assertThat(unknownResolution.select(".scores-error").text()).isEqualTo("Unknown resolution id(s): [99]");

        assertThat(output.getOut())
                .containsPattern("ERROR .*RequestErrors\\s*: 400 Bad Request: Preference for resolution 1 must be YES or NO")
                .containsPattern("ERROR .*RequestErrors\\s*: 400 Bad Request: Unknown resolution id\\(s\\): \\[99\\]");
    }
}
