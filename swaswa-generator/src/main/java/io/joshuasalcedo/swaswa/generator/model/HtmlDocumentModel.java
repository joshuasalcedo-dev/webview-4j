package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record HtmlDocumentModel(String doctype, String language, String title, List<HtmlNodeModel> head,
                                List<HtmlNodeModel> body) {
    public HtmlDocumentModel { head = List.copyOf(head); body = List.copyOf(body); }
}
