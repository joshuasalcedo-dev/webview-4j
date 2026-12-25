package io.joshuasalcedo.swaswa.ui.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.joshuasalcedo.swaswa.generator.JavaSourcePlanner;
import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import io.joshuasalcedo.swaswa.ui.button.Button;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CardCompositionTest {

    @Test
    void generatedCardUsesItsFamilyPackageAndTypedButtonField() throws IOException {
        Path root = Path.of("target/generated-sources/swa-ui");
        Path cardSource = root.resolve("io/joshuasalcedo/swaswa/ui/card/Card.java");
        assertTrue(Files.isRegularFile(cardSource));
        assertTrue(Files.readString(cardSource).contains("private Button button = new Button();"));
        assertTrue(Files.readString(cardSource).contains("import io.joshuasalcedo.swaswa.ui.button.Button;"));
    }

    @Test
    void generatedCardContainsAndRendersItsTypedButtonChild() {
        Button child = new Button("Save");
        Card card = new Card(child);
        assertEquals(Button.class, Card.class.getDeclaredFields()[0].getType());
        assertEquals(child, card.getButton());
        assertEquals(card, child.getParent());
        assertTrue(card.getComponents().contains(child));
        assertTrue(card.toHtml().contains("data-swaswa-react=\"Button\""));
        assertTrue(card.toHtml().contains("Save"));

        Button replacement = new Button("Cancel");
        card.setButton(replacement);
        assertEquals(replacement, card.button());
        assertEquals(card, replacement.getParent());
        assertEquals(null, child.getParent());
        assertTrue(card.toHtml().contains("Cancel"));
    }

    @Test
    void cardGenerationDeclaresItsPreviouslyCompletedButtonDependency() throws IOException {
        JavaSourcePlan plan = new ObjectMapper().readValue(Path.of("target/generated-java-plan.json").toFile(), JavaSourcePlan.class);
        var order = new JavaSourcePlanner().order(plan).stream().map(unit -> unit.qualifiedName()).toList();
        int cardIndex = order.indexOf("io.joshuasalcedo.swaswa.ui.card.Card");
        assertTrue(cardIndex >= 0);
        if (order.size() == 1) {
            assertEquals(java.util.List.of("io.joshuasalcedo.swaswa.ui.button.Button"), plan.externalDependencies());
        } else {
            assertTrue(order.indexOf("io.joshuasalcedo.swaswa.ui.button.Button") < cardIndex, order.toString());
        }
    }
}
