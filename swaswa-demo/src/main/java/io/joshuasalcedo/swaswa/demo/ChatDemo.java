package io.joshuasalcedo.swaswa.demo;

import io.joshuasalcedo.swaswa.component.chat.ChatEvent;
import io.joshuasalcedo.swaswa.component.chat.ChatService;
import io.joshuasalcedo.swaswa.component.chat.ChatTypes.ChatMessage;
import io.joshuasalcedo.swaswa.component.chat.ChatTypes.ChatPage;
import io.joshuasalcedo.swaswa.component.chat.ChatTypes.ChatPerson;
import io.joshuasalcedo.swaswa.component.chat.ChatTypes.Conversation;
import io.joshuasalcedo.swaswa.component.chat.ChatTypes.LastMessage;
import io.joshuasalcedo.swaswa.component.chat.ChatTypes.OutgoingMessage;
import io.joshuasalcedo.swaswa.component.chat.SwaChatWindow;
import io.joshuasalcedo.swaswa.component.base.button.SwaButton;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialog;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogContent;
import io.joshuasalcedo.swaswa.component.base.dialog.SwaDialogTitle;
import io.joshuasalcedo.swaswa.component.design.ColorMode;
import io.joshuasalcedo.swaswa.component.design.DesignStyle;
import io.joshuasalcedo.swaswa.component.design.SwaDesignApplication;
import io.joshuasalcedo.swaswa.ffi.WindowOptions;
import io.joshuasalcedo.swaswa.html.HtmlElement;
import io.joshuasalcedo.swaswa.html.Node;
import io.joshuasalcedo.swaswa.html.Text;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Chat feature demo, built from the migrated SwaChatWindow and Swa base controls. */
public class ChatDemo extends SwaDesignApplication {
    private final Conversations conversations = new Conversations();
    private final SwaChatWindow chat = new SwaChatWindow();
    private final SwaDialog settings = new SwaDialog();

    public static void main(String[] args) { launch(args); }

    @Override protected WindowOptions window() { return WindowOptions.html("").size(1100, 760); }

    @Override protected void build() {
        setTitle("swaswa chat");
        chat.setAdapter(conversations.asAdapter()).setDefaultOpenId("ana").setTitleProp("Swa Chat Demo");
        SwaButton settingsButton = new SwaButton("Settings").setType(SwaButton.Type.BUTTON).setVariant(SwaButton.Variant.OUTLINE);
        settingsButton.onClick(event -> settings.setOpen(true));
        HtmlElement<?> toolbar = new Box("header");
        toolbar.getStyle().set("display", "flex").set("justify-content", "flex-end").set("padding", "10px 16px");
        toolbar.add(settingsButton);
        getMain().getStyle().set("margin", "0").set("height", "100vh").set("display", "flex").set("flex-direction", "column");
        chat.getStyle().set("flex", "1").set("min-height", "0");
        getMain().add(toolbar, chat, settings());
    }

    private Node settings() {
        SwaDialogContent content = new SwaDialogContent();
        content.add(new SwaDialogTitle("Appearance settings"));
        content.add(new Text("Design style"));
        HtmlElement<?> styles = new Box("div");
        styles.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "8px").set("margin", "12px 0 20px");
        for (DesignStyle style : DesignStyle.values()) {
            SwaButton choice = new SwaButton(styleLabel(style)).setType(SwaButton.Type.BUTTON).setVariant(SwaButton.Variant.OUTLINE);
            choice.onClick(event -> setDesignStyle(style));
            styles.add(choice);
        }
        content.add(styles, new Text("Color mode"));
        HtmlElement<?> modes = new Box("div");
        modes.getStyle().set("display", "flex").set("gap", "8px").set("margin", "12px 0 22px");
        for (ColorMode mode : ColorMode.values()) {
            SwaButton choice = new SwaButton(title(mode.name())).setType(SwaButton.Type.BUTTON).setVariant(SwaButton.Variant.OUTLINE);
            choice.onClick(event -> setColorMode(mode));
            modes.add(choice);
        }
        content.add(modes);
        SwaButton close = new SwaButton("Close").setType(SwaButton.Type.BUTTON).setVariant(SwaButton.Variant.SECONDARY);
        close.onClick(event -> settings.setOpen(false));
        HtmlElement<?> footer = new Box("footer");
        footer.getStyle().set("display", "flex").set("justify-content", "flex-end").set("margin-top", "20px");
        footer.add(close);
        content.add(footer);
        settings.setModal(true).add(content);
        return settings;
    }

    private static String title(String text) { return text.charAt(0) + text.substring(1).toLowerCase(); }
    private static String styleLabel(DesignStyle style) {
        return switch (style) {
            case NATIVE -> "Native";
            case MICROSOFT -> "Microsoft";
            case MAC_IOS -> "Mac / iOS";
            case WEB_SHADCN -> "Web (shadcn)";
        };
    }
    /** Two in-memory conversations. Ana replies after a short typing delay. */
    static final class Conversations implements ChatService {
        private final Map<String, List<ChatMessage>> messages = new ConcurrentHashMap<>();
        private final List<Consumer<ChatEvent>> windows = new CopyOnWriteArrayList<>();
        private int next = 100;
        Conversations() {
            messages.put("ana", new CopyOnWriteArrayList<>(List.of(ChatMessage.text("a1", "ana", "Hi! Is the order ready?"), ChatMessage.text("a2", "me", "Almost: it ships this afternoon."))));
            messages.put("team", new CopyOnWriteArrayList<>(List.of(ChatMessage.text("t1", "bo", "Standup in 5"))));
        }
        String preview(String id) { List<ChatMessage> list = messages.get(id); return list.getLast().text(); }
        @Override public CompletableFuture<ChatPage<Conversation>> loadConversations(String cursor, String category) {
            return CompletableFuture.completedFuture(ChatPage.of(List.of(conversation("ana", "Ana Reyes"), conversation("team", "Team"))));
        }
        private Conversation conversation(String id, String title) { ChatMessage last = messages.get(id).getLast(); return new Conversation(id, title, new LastMessage(last.text(), last.senderId().equals("me"), last.sentAt()), 0); }
        @Override public CompletableFuture<ChatPage<ChatMessage>> loadMessages(String id, String cursor) { return CompletableFuture.completedFuture(ChatPage.of(new ArrayList<>(messages.getOrDefault(id, List.of())))); }
        @Override public CompletableFuture<ChatMessage> sendMessage(OutgoingMessage out) {
            ChatMessage stored = new ChatMessage("m" + next++, "me", null, out.text(), Instant.now(), "sent", null, out.replyTo(), null, null, null, out.clientId());
            messages.computeIfAbsent(out.conversationId(), k -> new CopyOnWriteArrayList<>()).add(stored);
            if (out.conversationId().equals("ana")) answer(out.text());
            return CompletableFuture.completedFuture(stored);
        }
        private void answer(String what) {
            ChatPerson ana = new ChatPerson("ana", "Ana Reyes"); windows.forEach(w -> w.accept(new ChatEvent.Typing("ana", ana, true)));
            CompletableFuture.delayedExecutor(1200, TimeUnit.MILLISECONDS).execute(() -> {
                ChatMessage reply = ChatMessage.text("m" + next++, "ana", "You said \"" + what + "\". Thanks!");
                messages.get("ana").add(reply); windows.forEach(w -> w.accept(new ChatEvent.MessageReceived("ana", reply)));
            });
        }
        @Override public void events(Consumer<ChatEvent> emit) { windows.add(emit); }
    }
    private static final class Box extends HtmlElement<Box> {
        Box(String tag) { super(tag, false); }
    }

}


