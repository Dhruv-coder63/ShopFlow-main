package com.shopflow.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Controller
public class SeoController {

    private final String publicUrl;
    private final String googleSiteVerification;

    public SeoController(
            @Value("${shopflow.public-url:http://localhost:8080}") String publicUrl,
            @Value("${shopflow.google-site-verification:}") String googleSiteVerification
    ) {
        this.publicUrl = publicUrl.replaceAll("/+$", "");
        this.googleSiteVerification = googleSiteVerification;
    }

    @GetMapping(value = {"/", "/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> homePage() throws IOException {
        String html = new ClassPathResource("static/index.html")
                .getContentAsString(StandardCharsets.UTF_8);
        if (googleSiteVerification.isBlank()) {
            html = html.replaceAll("(?m)^\\h*<meta name=\"google-site-verification\" content=\"__GOOGLE_SITE_VERIFICATION__\">\\R?", "");
        } else {
            html = html.replace("__GOOGLE_SITE_VERIFICATION__", escapeHtml(googleSiteVerification));
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String robots() {
        return "User-agent: *\nAllow: /\nSitemap: " + publicUrl + "/sitemap.xml\n";
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    public String sitemap() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">"
                + "<url><loc>" + escapeXml(publicUrl) + "/</loc></url></urlset>";
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private String escapeXml(String value) {
        return escapeHtml(value).replace("'", "&apos;");
    }
}
