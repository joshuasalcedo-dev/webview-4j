package io.joshuasalcedo.swaswa.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import java.nio.file.Path;

/** Generic build adapter for JSON-encoded JavaClassModel values; the library API itself remains String-returning. */
public final class JavaModelRenderMain {
    private JavaModelRenderMain() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("usage: JavaModelRenderMain <plan.json>");
        JavaSourcePlan plan = new ObjectMapper().readValue(Path.of(args[0]).toFile(), JavaSourcePlan.class);
        System.out.print(new ObjectMapper().writeValueAsString(new JavaTemplateRenderer().renderPlan(plan)));
    }
}
