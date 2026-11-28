package com.ethica.marketplace.util;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

// Applied to free-text fields that get shown to OTHER users — product
// descriptions, review comments, seller business names. Strips ALL markup
// (Safelist.none()), leaving plain text only; this is deliberately not a
// "allow some safe tags" sanitizer, since none of these fields need any
// formatting.
//
// This is defense-in-depth, not the primary XSS defense. The primary
// defense is the frontend auto-escaping values on render — React, Vue, and
// most modern frameworks do this by default for anything not explicitly
// rendered as raw HTML (React's dangerouslySetInnerHTML, Vue's v-html).
// This class means a stored value can never contain a working <script>
// tag or event handler attribute in the first place, which helps if a
// frontend ever uses one of those raw-HTML escape hatches on this data
// without sanitizing it again itself — but it is not a substitute for that
// frontend-side discipline.
@Component
public class HtmlSanitizer {

    public String stripTags(String input) {
        if (input == null) {
            return null;
        }
        return Jsoup.clean(input, Safelist.none()).trim();
    }
}
