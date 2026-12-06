// The scroll list of the config screen. A header row shows a title. An option row shows the translated name of the
// option on the left, a row of dots, the control of the option and a Reset button on the right. The Reset button is
// always there. It is grayed out and does not react while the option has its default value.
package dev.satyrn.wolfarmor.client.config;

import dev.satyrn.wolfarmor.config.yaml.ConfigEditor;
import dev.satyrn.wolfarmor.config.yaml.ConfigSchema;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

final class ConfigList extends ContainerObjectSelectionList<ConfigList.Row> {
	static final int ROW_WIDTH = 340;
	private static final int ROW_HEIGHT = 25;
	private static final int BUTTON_HEIGHT = 20;
	private static final int RESET_WIDTH = 50;
	private static final int GAP = 4;
	private static final int TEXT_HEIGHT = 9;
	private static final int LABEL_COLOR = 0xFFFFFFFF;
	private static final int DOT_COLOR = 0xFF808080;

	private final Font font;

	ConfigList(Minecraft minecraft, int width, HeaderAndFooterLayout layout) {
		super(minecraft, width, layout.getContentHeight(), layout.getHeaderHeight(), ROW_HEIGHT);
		this.font = minecraft.font;
		this.centerListVertically = false;
	}

	@Override
	public int getRowWidth() {
		return ROW_WIDTH;
	}

	void addHeader(Component text) {
		this.addEntry(new HeaderRow(this.font, text));
	}

	/** Adds a row. The control sets its value in the editor, and the row sets the control on a reset. */
	void addOption(ConfigEditor editor, ConfigSchema.Option option, Component label, AbstractWidget control) {
		this.addEntry(new OptionRow(this.font, editor, option, label, control));
	}

	abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
	}

	private static final class HeaderRow extends Row {
		private final Font font;
		private final Component text;

		private HeaderRow(Font font, Component text) {
			this.font = font;
			this.text = text;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			graphics.centeredText(this.font, this.text, this.getContentXMiddle(), this.getContentYMiddle() - TEXT_HEIGHT / 2,
				LABEL_COLOR);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of();
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of();
		}
	}

	private static final class OptionRow extends Row {
		private final Font font;
		private final ConfigEditor editor;
		private final ConfigSchema.Option option;
		private final Component label;
		private final AbstractWidget control;
		private final Button reset;

		private OptionRow(Font font, ConfigEditor editor, ConfigSchema.Option option, Component label,
			AbstractWidget control) {
			this.font = font;
			this.editor = editor;
			this.option = option;
			this.label = label;
			this.control = control;
			this.reset = Button.builder(Component.translatable("wolfarmor.config.reset"), button -> this.reset())
				.bounds(0, 0, RESET_WIDTH, BUTTON_HEIGHT).build();
		}

		private boolean isDefault() {
			return Objects.equals(this.editor.get(this.option), this.option.defaultValue());
		}

		@SuppressWarnings("unchecked")
		private void reset() {
			Object value = this.option.defaultValue();
			this.editor.set(this.option, value);
			if (this.control instanceof CycleButton<?> cycle) {
				((CycleButton<Object>) cycle).setValue(value);
			} else if (this.control instanceof EditBox box) {
				// The responder of the box sends the text to the editor.
				box.setValue(this.option.display(value));
			}
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			int y = this.getContentY();
			int resetX = this.getContentRight() - RESET_WIDTH;
			int controlX = resetX - GAP - this.control.getWidth();
			this.reset.setPosition(resetX, y);
			this.reset.active = !this.isDefault();
			this.control.setPosition(controlX, y);
			int textY = this.getContentYMiddle() - TEXT_HEIGHT / 2;
			// A label that is longer than the space left of the control stops at the control.
			graphics.enableScissor(this.getContentX(), y, controlX - GAP, y + BUTTON_HEIGHT);
			graphics.text(this.font, this.label, this.getContentX(), textY, LABEL_COLOR);
			graphics.disableScissor();
			int dotsX = this.getContentX() + this.font.width(this.label) + GAP;
			int count = (controlX - GAP - dotsX) / Math.max(1, this.font.width("."));
			if (count > 0) {
				graphics.text(this.font, ".".repeat(count), dotsX, textY, DOT_COLOR);
			}
			this.control.extractRenderState(graphics, mouseX, mouseY, a);
			this.reset.extractRenderState(graphics, mouseX, mouseY, a);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.control, this.reset);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.control, this.reset);
		}
	}
}
