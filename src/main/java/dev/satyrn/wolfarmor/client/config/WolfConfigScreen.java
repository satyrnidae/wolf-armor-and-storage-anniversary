// The config screen of the mod. It has one row for each option of the client config and, if the player is not in a
// remote world, one row for each option of the server config. The rows come from the schema, so a new option needs no
// code here. The screen keeps the edits in a ConfigEditor. Done writes the files and sets the fields. Cancel discards
// the edits.
package dev.satyrn.wolfarmor.client.config;

import dev.satyrn.wolfarmor.client.WolfClientConfig;
import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.config.yaml.ConfigEditor;
import dev.satyrn.wolfarmor.config.yaml.ConfigSchema;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class WolfConfigScreen extends OptionsSubScreen {
	private static final String KEY = "wolfarmor.config.option.";
	private static final int WIDTH = 310;
	private static final int HALF = 150;
	private static final int ROW = 20;
	private static final int INVALID = 0xFFFF5555;
	private static final int VALID = 0xFFE0E0E0;

	private final ConfigEditor client = new ConfigEditor(WolfClientConfig.class);
	/** Null in a remote world. The options of a remote server belong to that server. */
	private final ConfigEditor server;
	private Button done;

	public WolfConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable("wolfarmor.config.title"));
		Minecraft minecraft = Minecraft.getInstance();
		this.server = minecraft.level == null || minecraft.hasSingleplayerServer()
			? new ConfigEditor(WolfConfig.class) : null;
	}

	@Override
	protected void addOptions() {
		this.list.addHeader(Component.translatable("wolfarmor.config.client"));
		this.addRows(this.list, this.client);
		this.list.addHeader(Component.translatable(this.server == null
			? "wolfarmor.config.remote" : "wolfarmor.config.server"));
		if (this.server != null) {
			this.addRows(this.list, this.server);
		}
	}

	@Override
	protected void addFooter() {
		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		this.done = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> this.save()).width(HALF).build());
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(HALF).build());
		// A resize builds the screen again. The editor can still hold a text that is not valid.
		this.updateDone();
	}

	private void updateDone() {
		this.done.active = this.client.valid() && (this.server == null || this.server.valid());
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.lastScreen);
	}

	private void save() {
		if (!this.client.valid() || this.server != null && !this.server.valid()) {
			return;
		}
		var directory = FabricLoader.getInstance().getConfigDir();
		this.client.apply(directory);
		if (this.server != null) {
			this.server.apply(directory);
		}
		this.onClose();
	}

	private void addRows(OptionsList list, ConfigEditor editor) {
		for (ConfigSchema.Option option : editor.schema().options()) {
			Component label = label(option);
			if (option.type() == boolean.class) {
				list.addBig(this.toggle(editor, option, label));
			} else if (option.type().isEnum()) {
				list.addBig(this.choice(editor, option, label));
			} else {
				StringWidget name = new StringWidget(HALF, ROW, label, this.font);
				list.addSmall(name, this.textBox(editor, option, label));
			}
		}
	}

	private AbstractWidget toggle(ConfigEditor editor, ConfigSchema.Option option, Component label) {
		return CycleButton.onOffBuilder((Boolean) editor.get(option))
			.withTooltip(value -> tooltip(option))
			.create(0, 0, WIDTH, ROW, label, (button, value) -> editor.set(option, value));
	}

	private AbstractWidget choice(ConfigEditor editor, ConfigSchema.Option option, Component label) {
		List<Object> values = Arrays.asList(option.type().getEnumConstants());
		return CycleButton.builder((Object value) -> Component.literal(option.display(value)), editor.get(option))
			.withValues(values)
			.withTooltip(value -> tooltip(option))
			.create(0, 0, WIDTH, ROW, label, (button, value) -> editor.set(option, value));
	}

	private AbstractWidget textBox(ConfigEditor editor, ConfigSchema.Option option, Component label) {
		EditBox box = new EditBox(this.font, HALF, ROW, label);
		box.setMaxLength(256);
		box.setValue(editor.text(option));
		box.setTooltip(tooltip(option));
		box.setTextColor(editor.isValid(option) ? VALID : INVALID);
		box.setResponder(text -> {
			box.setTextColor(editor.setText(option, text) ? VALID : INVALID);
			this.updateDone();
		});
		return box;
	}

	/** The label comes from the lang file. If the lang file has no text for the option, the label is the key. */
	private static Component label(ConfigSchema.Option option) {
		String key = KEY + option.key();
		return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(option.key());
	}

	/** The tooltip comes from the lang file. If the lang file has no text, the tooltip is the comment of the option. */
	private static Tooltip tooltip(ConfigSchema.Option option) {
		String key = KEY + option.key() + ".tooltip";
		return Tooltip.create(Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(option.comment()));
	}
}
