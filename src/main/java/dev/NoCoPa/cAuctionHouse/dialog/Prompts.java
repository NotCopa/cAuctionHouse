package dev.NoCoPa.cAuctionHouse.dialog;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class Prompts {

    private static final String INPUT_KEY = "value";

    private final CAuctionHouse plugin;

    public Prompts(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    public void ask(Player player, String key, Ph ph, Consumer<String> onConfirm, Runnable onCancel) {
        ConfigurationSection s = plugin.configs().dialogs().getConfigurationSection(key);
        if (s == null) {
            return;
        }
        Component title = Text.parse(s.getString("title", ""), ph);
        List<DialogBody> body = new ArrayList<>();
        for (String line : s.getStringList("body")) {
            body.add(DialogBody.plainMessage(Text.parse(line, ph)));
        }
        DialogInput input = DialogInput.text(INPUT_KEY, Text.parse(s.getString("label", ""), ph))
                .width(Math.max(1, Math.min(1024, s.getInt("input-width", 250))))
                .labelVisible(s.getBoolean("label-visible", true))
                .initial(s.getString("initial", ""))
                .maxLength(Math.max(1, s.getInt("max-length", 32)))
                .build();
        int buttonWidth = Math.max(1, Math.min(1024, s.getInt("button-width", 120)));
        ClickCallback.Options options = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(Duration.ofMinutes(Math.max(1, s.getInt("lifetime-minutes", 5))))
                .build();

        ActionButton confirm = ActionButton.create(
                Text.parse(s.getString("confirm.text", "<#00ff04>Confirm"), ph),
                tooltip(s.getString("confirm.tooltip", ""), ph),
                buttonWidth,
                DialogAction.customClick((view, audience) -> {
                    String value = view.getText(INPUT_KEY);
                    Bukkit.getScheduler().runTask(plugin, () -> onConfirm.accept(value == null ? "" : value));
                }, options));
        ActionButton cancel = ActionButton.create(
                Text.parse(s.getString("cancel.text", "<#ff0000>Cancel"), ph),
                tooltip(s.getString("cancel.tooltip", ""), ph),
                buttonWidth,
                DialogAction.customClick((view, audience) ->
                        Bukkit.getScheduler().runTask(plugin, onCancel), options));

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(title)
                        .canCloseWithEscape(s.getBoolean("can-close-with-escape", true))
                        .body(body)
                        .inputs(List.of(input))
                        .build())
                .type(DialogType.confirmation(confirm, cancel)));

        Bukkit.getScheduler().runTask(plugin, () -> {
            player.closeInventory();
            player.showDialog(dialog);
        });
    }

    private Component tooltip(String text, Ph ph) {
        return text == null || text.isBlank() ? null : Text.parse(text, ph);
    }
}
