package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;
import java.util.Map;

/** One HTML element or text node. A null tag denotes escaped text. */
public record HtmlNodeModel(String tag, String text, Map<String, String> attributes, List<HtmlNodeModel> children) {
    public HtmlNodeModel { attributes = Map.copyOf(attributes); children = List.copyOf(children); }
    public static HtmlNodeModel textNode(String text) { return new HtmlNodeModel(null, text, Map.of(), List.of()); }
    public static HtmlNodeModel element(String tag, Map<String, String> attributes, List<HtmlNodeModel> children) {
        return new HtmlNodeModel(tag, null, attributes, children);
    }
}
