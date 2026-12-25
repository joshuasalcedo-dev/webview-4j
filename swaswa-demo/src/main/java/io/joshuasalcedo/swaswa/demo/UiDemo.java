package io.joshuasalcedo.swaswa.demo;

import io.joshuasalcedo.swaswa.app.SwaApplication;
import io.joshuasalcedo.swaswa.ffi.WindowOptions;
import io.joshuasalcedo.swaswa.html.Div;
import io.joshuasalcedo.swaswa.state.Store;
import io.joshuasalcedo.swaswa.component.base.button.SwaButton;
import io.joshuasalcedo.swaswa.component.codeeditor.SwaCodeEditor;
import io.joshuasalcedo.swaswa.component.base.progressbar.SwaProgressBar;
import io.joshuasalcedo.swaswa.component.base.statusbar.SwaStatusBar;
import io.joshuasalcedo.swaswa.component.base.statusbar.SwaStatusItem;
import io.joshuasalcedo.swaswa.component.base.switch_.SwaSwitch;
import io.joshuasalcedo.swaswa.component.base.text.SwaText;
import io.joshuasalcedo.swaswa.component.base.text.SwaTextField;
import io.joshuasalcedo.swaswa.component.base.toolbar.SwaToolbar;
import io.joshuasalcedo.swaswa.component.base.toolbar.SwaToolbarButton;
import io.joshuasalcedo.swaswa.component.base.toolbar.SwaToolbarSpacer;

/**
 * swaswa-ui's demo: desktop controls that look like the system's own (Windows 11 here, macOS on a Mac), made like a
 * Swing window: create each one, set it up, add it. The code editor is Monaco, loaded from the jar when first shown.
 * Not deployed (swaswa-demo). {@code just ui-demo}.
 */
public class UiDemo extends SwaApplication {

    public static void main(String[] args) {
        launch(args);
    }

    /** Whether the person wants to be told when an order ships: the app's own state. */
    static final Store<Boolean> NOTIFY = Store.of("notify", Boolean.class, () -> true);

    // ---- the parts that change ----

    private final SwaTextField customer = new SwaTextField();
    private final SwaProgressBar progress = new SwaProgressBar();
    private final SwaStatusItem status = new SwaStatusItem("Ready");
    private int saved;

    @Override
    protected WindowOptions window() {
        return WindowOptions.html("").size(900, 720);
    }

    @Override
    protected void build() {
        setTitle("swaswa-ui");
        buildToolbar();
        buildForm();
        buildEditor();
        buildStatusBar();
    }

    // ---- the window, part by part ----

    private void buildToolbar() {
        SwaToolbarButton save = new SwaToolbarButton();
        save.setLabel("Save");
        save.onClick(e -> saveOrder());

        SwaToolbarButton clear = new SwaToolbarButton();
        clear.setLabel("Clear");
        clear.onClick(e -> clearOrder());

        SwaToolbar toolbar = new SwaToolbar(new SwaText("Orders"), new SwaToolbarSpacer(), save, clear);
        getHeader().add(toolbar);
    }

    private void buildForm() {
        SwaText title = new SwaText("New order");
        title.setVariant(SwaText.Variant.TITLE);

        customer.setLabel("Customer");
        customer.setPlaceholder("Ana Reyes");

        SwaSwitch notify = new SwaSwitch();
        Div notifyOption = new Div(new SwaText("Tell me when it ships"), notify);
        notify.checkedProperty().bindBidirectional(state(NOTIFY));

        SwaButton send = new SwaButton("Save order");
        send.setVariant(SwaButton.Variant.DEFAULT);
        send.onClick(e -> saveOrder());

        progress.setValue(0);

        Div form = new Div(title, customer, notifyOption, progress, send);
        form.getStyle().set(io.joshuasalcedo.swaswa.css.CssProperty.DISPLAY, "grid");
        form.getStyle().set(io.joshuasalcedo.swaswa.css.CssProperty.GAP, "12px");
        form.getStyle().set(io.joshuasalcedo.swaswa.css.CssProperty.PADDING, "20px");
        form.getStyle().set(io.joshuasalcedo.swaswa.css.CssProperty.MAX_WIDTH, "520px");
        getMain().add(form);
    }

    private void buildEditor() {
        SwaCodeEditor notes = new SwaCodeEditor();
        notes.setFileName("order.json");
        notes.setValue("{\n  \"customer\": \"Ana Reyes\",\n  \"items\": 3\n}\n");
        notes.setHeight("220px");

        Div box = new Div(notes);
        box.getStyle().set(io.joshuasalcedo.swaswa.css.CssProperty.PADDING, "0 20px 20px");
        getMain().add(box);
    }

    private void buildStatusBar() {
        getFooter().add(new SwaStatusBar(status));
    }

    // ---- what the buttons do ----

    private void saveOrder() {
        saved++;
        progress.setValue(Math.min(100, saved * 25));
        status.setText(saved + " saved, the last for " + customer.valueProperty().get());
    }

    private void clearOrder() {
        saved = 0;
        progress.setValue(0);
        customer.valueProperty().set("");
        status.setText("Ready");
    }
}



