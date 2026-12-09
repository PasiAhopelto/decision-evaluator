package com.example.decisionevaluator.web;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.example.decisionevaluator.query.PreferenceParser;
import com.example.decisionevaluator.query.VotingQueryService;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * htmx UI, phase 1 (doc/ui-specification-phase-1.txt). The page lists the resolutions with a
 * Yes / No / Ignore choice each; every change asks {@code /ui/scores} for the party ranking as an HTML
 * fragment. Data comes from {@link VotingQueryService}.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    /** Value of the "Ignore" choice; such resolutions are left out of the preference. */
    static final String IGNORE = "IGNORE";

    private final VotingQueryService queries;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("resolutions", queries.listResolutions());
        return "index";
    }

    /**
     * Party scores for the choices in the form (resolution id = YES, NO or IGNORE). Without any YES or NO
     * choice the fragment asks the user to make one.
     */
    @GetMapping("/ui/scores")
    public String scores(@RequestParam MultiValueMap<String, String> choices, Model model) {
        MultiValueMap<String, String> preference = new LinkedMultiValueMap<>();
        choices.forEach((resolutionId, values) -> {
            if (!(values.size() == 1 && IGNORE.equalsIgnoreCase(values.get(0).strip()))) {
                preference.put(resolutionId, values);
            }
        });
        if (!preference.isEmpty()) {
            model.addAttribute("parties", queries.scoreParties(PreferenceParser.parse(preference)));
            model.addAttribute("preferenceCount", preference.size());
        }
        return "fragments/scores :: scores";
    }

    /**
     * Invalid requests get an HTML error fragment rather than JSON, since htmx swaps error responses into
     * the page. The error itself is already logged where it was thrown.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public String error(ResponseStatusException e, Model model, HttpServletResponse response) {
        HttpStatusCode status = e.getStatusCode();
        response.setStatus(status.value());
        model.addAttribute("errorMessage", e.getReason());
        return "fragments/scores :: error";
    }
}
