package {{package}};

import io.joshuasalcedo.swaswa.app.SwaApplication;
import io.joshuasalcedo.swaswa.component.base.button.SwaButton;
import io.joshuasalcedo.swaswa.ffi.WindowOptions;
import io.joshuasalcedo.swaswa.html.Div;
import io.joshuasalcedo.swaswa.html.Text;

/** {{name}}. */
public class {{className}} extends SwaApplication {
    public static void main(String[] args) { launch(args); }

    @Override protected WindowOptions window() { return WindowOptions.html("").size(720, 480); }

    @Override protected void build() {
        setTitle("{{name}}");
        Text status = new Text("Ready");
        SwaButton save = new SwaButton("Save");
        save.onClick(event -> status.setText("Saved"));
        Div content = new Div(new Text("{{name}}"), save, status);
        content.getStyle().set("display", "flex").set("gap", "12px").set("padding", "24px");
        getMain().add(content);
    }
}
