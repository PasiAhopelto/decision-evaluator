package com.example.decisionevaluator.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Finnish by default; ?lang= switches to English or Swedish and the lang cookie remembers it. */
@SpringBootTest
@AutoConfigureMockMvc
class LocalizationTests {

    @Autowired
    private MockMvc mockMvc;

    private Document html(MockHttpServletRequestBuilder request) throws Exception {
        return Jsoup.parse(mockMvc.perform(request).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    void finnishIsTheDefaultWhateverTheBrowserPrefers() throws Exception {
        Document page = html(get("/").header("Accept-Language", "en-US,en;q=0.9"));

        assertThat(page.selectFirst("html").attr("lang")).isEqualTo("fi");
        assertThat(page.title()).isEqualTo("Päätösvertailija");
        assertThat(page.select("#resolutions .section-title").text()).isEqualTo("Päätökset");
        assertThat(page.select("#resolution-1 .vote-option span").eachText()).containsExactly("Kyllä", "Ei", "Ohita");
        assertThat(page.select(".language-option.is-current").text()).isEqualTo("Suomi");
        assertThat(page.select(".language-option[aria-current=page]").attr("hreflang")).isEqualTo("fi");
    }

    @Test
    void langParameterSwitchesToSwedishAndSetsTheCookie() throws Exception {
        mockMvc.perform(get("/").param("lang", "sv")).andExpect(cookie().value("lang", "sv"));
        Document page = html(get("/").param("lang", "sv"));

        assertThat(page.selectFirst("html").attr("lang")).isEqualTo("sv");
        assertThat(page.select(".site-title").text()).isEqualTo("Beslutsjämföraren");
        assertThat(page.select("#resolution-1 .vote-option span").eachText()).containsExactly("Ja", "Nej", "Hoppa över");
        assertThat(page.select("#results .section-title").text()).isEqualTo("Partier");
        assertThat(page.select(".language-option.is-current").text()).isEqualTo("Svenska");
    }

    @Test
    void cookieKeepsEnglishForPagesAndScoreFragments() throws Exception {
        Cookie english = new Cookie("lang", "en");
        Document page = html(get("/").cookie(english));
        assertThat(page.select(".tagline").text()).isEqualTo("Which party votes like you?");
        assertThat(page.select(".scores-hint").text()).startsWith("Choose Yes or No");

        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").cookie(english));
        assertThat(scores.select("thead th").eachText())
                .containsExactly("Party", "Score", "Resolution", "Yes", "No", "Abstain", "Absent");
        assertThat(scores.select(".preference-summary").text()).isEqualTo("2 resolutions compared");
        assertThat(scores.select("tbody.party[data-party-id=2] .score-value").text()).isEqualTo("50%");
    }

    @Test
    void scoreFragmentIsFinnishByDefault() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES"));

        assertThat(scores.select("thead th").eachText())
                .containsExactly("Puolue", "Vastaavuus", "Päätös", "Kyllä", "Ei", "Tyhjä", "Poissa");
        assertThat(scores.select(".preference-summary").text()).isEqualTo("1 päätös verrattu");
        // Finnish percent format has a (non-breaking) space before %.
        assertThat(scores.select("tbody.party[data-party-id=2] .score-value").text()).matches("50\\s%");
    }

    @Test
    void swedishScoreFragmentAndErrors() throws Exception {
        Cookie swedish = new Cookie("lang", "sv");
        Document scores = html(get("/ui/scores").param("1", "YES").param("2", "NO").cookie(swedish));
        assertThat(scores.select(".preference-summary").text()).isEqualTo("2 beslut jämförda");
        // Contains a soft hyphen so the word can break in the narrow column.
        assertThat(scores.select("thead th.vote-count-absent").text().replace("\u00AD", "")).isEqualTo("Frånvarande");

        String error = mockMvc.perform(get("/ui/scores").param("1", "MAYBE").cookie(swedish))
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        assertThat(Jsoup.parse(error).select(".scores-error").text())
                .isEqualTo("Valet för beslut 1 måste vara YES eller NO men var 'MAYBE'");
    }

    @Test
    void finnishErrorMessages() throws Exception {
        String error = mockMvc.perform(get("/ui/scores").param("99", "YES"))
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        assertThat(Jsoup.parse(error).select(".scores-error").text()).isEqualTo("Tuntemattomat päätösten tunnukset: [99]");
    }

    @Test
    void unsupportedLanguagesAreIgnored() throws Exception {
        assertThat(html(get("/").param("lang", "de")).selectFirst("html").attr("lang")).isEqualTo("fi");
        assertThat(html(get("/").cookie(new Cookie("lang", "de"))).selectFirst("html").attr("lang")).isEqualTo("fi");
    }

    @Test
    void langParameterIsNotTreatedAsAResolutionChoice() throws Exception {
        Document scores = html(get("/ui/scores").param("1", "YES").param("lang", "en"));
        assertThat(scores.select("table").attr("data-preference-count")).isEqualTo("1");
    }
}
