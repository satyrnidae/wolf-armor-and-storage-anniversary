// The config screen of the mod. It has one row for each option of the common section if the player is not in a remote
// world. The rows come from the schema, so a new option needs no code here. The name of each option comes from the
// lang key wolfarmor.config.option.<key>. The screen keeps the edits in a ConfigEditor. Done writes the file and sets
// the fields. Cancel discards the edits.
package dev.satyrn.wolfarmor.client.config;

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
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class WolfConfigScreen extends Screen {
	private static final String KEY = "wolfarmor.config.option.";
	private static final String CLIENT_KEY = "status_in_nameplate";
	private static final int TOGGLE_WIDTH = 50;
	private static final int CHOICE_WIDTH = 90;
	private static final int TEXT_WIDTH = 110;
	private static final int HALF = 150;
	private static final int ROW = 20;
	private static final int INVALID = 0xFFFF5555;
	private static final int VALID = 0xFFE0E0E0;

	private final Screen lastScreen;
	private final ConfigEditor editor = new ConfigEditor(WolfConfig.class);
	/** True in a remote world. The options of a remote server belong to that server. */
	private final boolean remote;
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
	private ConfigList list;
	private Button done;

	public WolfConfigScreen(Screen parent) {
		super(Component.translatable("wolfarmor.config.title"));
		this.lastScreen = parent;
		Minecraft minecraft = Minecraft.getInstance();
		this.remote = minecraft.level != null && !minecraft.hasSingleplayerServer();
	}

	@Override
	protected void init() {
		double scroll = this.list == null ? 0 : this.list.scrollAmount();
		this.layout.addTitleHeader(this.title, this.font);
		this.list = this.layout.addToContents(new ConfigList(this.minecraft, this.width, this.layout));
		this.addOptions();
		this.addFooter();
		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
		this.list.setScrollAmount(scroll);
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
		this.list.updateSize(this.width, this.layout);
	}

	private void addOptions() {
		this.list.addHeader(Component.translatable(this.remote ? "wolfarmor.config.remote" : "wolfarmor.config.common"));
		for (ConfigSchema schema : this.editor.schemas()) {
			for (ConfigSchema.Option option : schema.options()) {
				// The client uses its own copy of this option in a remote world. The other options belong to the server.
				if (this.remote && !option.key().equals(CLIENT_KEY)) {
					continue;
				}
				this.list.addOption(this.editor, option, label(option), this.control(option));
			}
		}
	}

	private void addFooter() {
		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		this.done = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> this.save()).width(HALF).build());
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(HALF).build());
		// A resize builds the screen again. The editor can still hold a text that is not valid.
		this.updateDone();
	}

	private void updateDone() {
		this.done.active = this.editor.valid();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.lastScreen);
	}

	private void save() {
		if (!this.editor.valid()) {
			return;
		}
		if (this.editor.apply(FabricLoader.getInstance().getConfigDir())) {
			this.onClose();
		} else {
			this.done.setMessage(Component.translatable("wolfarmor.config.failed"));
		}
	}

	private AbstractWidget control(ConfigSchema.Option option) {
		if (option.type() == boolean.class) {
			return this.toggle(option);
		}
		return option.type().isEnum() ? this.choice(option) : this.textBox(option);
	}

	private AbstractWidget toggle(ConfigSchema.Option option) {
		return CycleButton.onOffBuilder((Boolean) this.editor.get(option))
			.displayOnlyValue()
			.withTooltip(value -> tooltip(option))
			.create(0, 0, TOGGLE_WIDTH, ROW, Component.empty(), (button, value) -> this.editor.set(option, value));
	}

	private AbstractWidget choice(ConfigSchema.Option option) {
		List<Object> values = Arrays.asList(option.type().getEnumConstants());
		return CycleButton.builder((Object value) -> Component.literal(option.display(value)), this.editor.get(option))
			.withValues(values)
			.displayOnlyValue()
			.withTooltip(value -> tooltip(option))
			.create(0, 0, CHOICE_WIDTH, ROW, Component.empty(), (button, value) -> this.editor.set(option, value));
	}

	private AbstractWidget textBox(ConfigSchema.Option option) {
		EditBox box = new EditBox(this.font, TEXT_WIDTH, ROW, label(option));
		box.setMaxLength(256);
		box.setValue(this.editor.text(option));
		box.setTooltip(tooltip(option));
		box.setTextColor(this.editor.isValid(option) ? VALID : INVALID);
		box.setResponder(text -> {
			box.setTextColor(this.editor.setText(option, text) ? VALID : INVALID);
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
		return Tooltip.create(Language.getInstance().has(key) ? Component.translatable(key)
			: Component.literal(option.comment()));
	}
}
