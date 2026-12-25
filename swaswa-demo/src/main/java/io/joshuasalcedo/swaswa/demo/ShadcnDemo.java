package io.joshuasalcedo.swaswa.demo;

import io.joshuasalcedo.swaswa.app.SwaApplication;
import io.joshuasalcedo.swaswa.component.Property;
import io.joshuasalcedo.swaswa.ffi.Theme;
import io.joshuasalcedo.swaswa.html.Div;
import io.joshuasalcedo.swaswa.html.H1;
import io.joshuasalcedo.swaswa.html.P;
import io.joshuasalcedo.swaswa.component.base.badge.SwaBadge;
import io.joshuasalcedo.swaswa.component.base.button.SwaButton;
import io.joshuasalcedo.swaswa.component.base.card.SwaCard;
import io.joshuasalcedo.swaswa.component.base.card.SwaCardContent;
import io.joshuasalcedo.swaswa.component.base.card.SwaCardDescription;
import io.joshuasalcedo.swaswa.component.base.card.SwaCardFooter;
import io.joshuasalcedo.swaswa.component.base.card.SwaCardHeader;
import io.joshuasalcedo.swaswa.component.base.card.SwaCardTitle;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialog;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogContent;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogDescription;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogFooter;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogHeader;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogTitle;
import io.joshuasalcedo.swaswa.component.base.input.SwaInput;
import io.joshuasalcedo.swaswa.component.base.label.SwaLabel;
import io.joshuasalcedo.swaswa.component.base.progress.SwaProgress;
import io.joshuasalcedo.swaswa.component.base.switch_.SwaSwitch;
import io.joshuasalcedo.swaswa.component.base.tabs.SwaTabs;
import io.joshuasalcedo.swaswa.component.base.tabs.SwaTabsContent;
import io.joshuasalcedo.swaswa.component.base.tabs.SwaTabsList;
import io.joshuasalcedo.swaswa.component.base.tabs.SwaTabsTrigger;
import io.joshuasalcedo.swaswa.state.Store;
import io.joshuasalcedo.swaswa.tailwind.Tw;

/**
 * swaswa-shadcn's demo: shadcn/ui's real components, made like a Swing window: create each one, set it up, add it.
 * Its state is the app's own (a {@link Store}, live): the dark switch is bound to it. Not deployed (swaswa-demo).
 * {@code just shadcn-demo}.
 */
public class ShadcnDemo extends SwaApplication {

    public static void main(String[] args) {
        launch(args);
    }

    /** The app's state: dark or not, kept in its session. */
    static final Store<Boolean> DARK = Store.of("dark", Boolean.class, () -> false);

    // ---- the parts that change ----

    private final SwaInput name = new SwaInput();
    private final SwaBadge saved = new SwaBadge("0 saved");
    private final SwaProgress progress = new SwaProgress();
    private final SwaDialog confirm = new SwaDialog();
    private int count;

    @Override
    protected void build() {
        setTitle("swaswa-shadcn");
        getMain().cssClass(Tw.Max.MAX_W_2XL, Tw.Mx.MX_AUTO, Tw.P.P_8, Tw.Flex.FLEX, Tw.Flex.FLEX_COL, Tw.Gap.GAP_6);

        buildHeader();
        buildOrderCard();
        buildTabs();
        buildConfirm();
    }

    // ---- the page, part by part ----

    private void buildHeader() {
        H1 title = new H1("shadcn/ui, from Java");
        title.cssClass(Tw.Text.TEXT_2XL, Tw.Font.FONT_SEMIBOLD);

        SwaSwitch dark = new SwaSwitch();
        dark.checkedProperty().bindBidirectional(state(DARK));
        state(DARK).addListener((was, now) -> setTheme(now ? Theme.DARK : Theme.LIGHT));

        SwaLabel darkLabel = new SwaLabel("Dark");

        Div themes = new Div(darkLabel, dark);
        themes.cssClass(Tw.Flex.FLEX, Tw.Items.ITEMS_CENTER, Tw.Gap.GAP_2);

        Div header = new Div(title, themes);
        header.cssClass(Tw.Flex.FLEX, Tw.Items.ITEMS_CENTER, Tw.Justify.JUSTIFY_BETWEEN);
        getMain().add(header);
    }

    private void buildOrderCard() {
        SwaCardHeader header = new SwaCardHeader(new SwaCardTitle("New order"), new SwaCardDescription("Who is it for?"));

        SwaLabel label = new SwaLabel("Customer");
        name.setPlaceholder("Ana Reyes");

        Div field = new Div(label, name);
        field.cssClass(Tw.Flex.FLEX, Tw.Flex.FLEX_COL, Tw.Gap.GAP_2);

        progress.setValue(0);
        SwaCardContent content = new SwaCardContent(field, progress);
        content.cssClass(Tw.Flex.FLEX, Tw.Flex.FLEX_COL, Tw.Gap.GAP_4);

        SwaButton save = new SwaButton("Save");
        save.onClick(e -> saveOrder());

        SwaButton delete = new SwaButton("Delete…");
        delete.setVariant(SwaButton.Variant.OUTLINE);
        delete.onClick(e -> confirm.openProperty().set(true));

        SwaCardFooter footer = new SwaCardFooter(save, delete, saved);
        footer.cssClass(Tw.Gap.GAP_2);

        getMain().add(new SwaCard(header, content, footer));
    }

    private void buildTabs() {
        SwaTabsList list = new SwaTabsList(open("open", "Open"), open("shipped", "Shipped"));

        SwaTabs tabs = new SwaTabs(list, panel("open", "Three orders wait to be shipped."), panel("shipped", "Ten went out this week."));
        tabs.setValue("open");
        getMain().add(tabs);
    }

    private SwaTabsTrigger open(String value, String text) {
        SwaTabsTrigger trigger = new SwaTabsTrigger(text);
        trigger.setValue(value);
        return trigger;
    }

    private SwaTabsContent panel(String value, String text) {
        SwaTabsContent panel = new SwaTabsContent(new P(text));
        panel.setValue(value);
        return panel;
    }

    private void buildConfirm() {
        SwaDialogHeader header = new SwaDialogHeader(new SwaDialogTitle("Delete the order?"), new SwaDialogDescription("It cannot be undone."));

        SwaButton cancel = new SwaButton("Cancel");
        cancel.setVariant(SwaButton.Variant.OUTLINE);
        cancel.onClick(e -> confirm.openProperty().set(false));

        SwaButton delete = new SwaButton("Delete");
        delete.setVariant(SwaButton.Variant.DESTRUCTIVE);
        delete.onClick(e -> deleteOrder());

        confirm.add(new SwaDialogContent(header, new SwaDialogFooter(cancel, delete)));
        getMain().add(confirm);
    }

    // ---- what the buttons do ----

    private void saveOrder() {
        count++;
        saved.setText(count + " saved");
        progress.setValue(Math.min(100, count * 20));
        Property<String> customer = name.valueProperty();
        System.out.println("saved an order for " + customer.get());
    }

    private void deleteOrder() {
        count = 0;
        saved.setText("0 saved");
        progress.setValue(0);
        name.valueProperty().set("");
        confirm.openProperty().set(false);
    }
}


