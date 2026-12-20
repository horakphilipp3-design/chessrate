package com.chessrate.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Das Menue, das mit der Taste J aufgeht. */
final class FxScreen extends Screen {
	private final Button[] effectButtons = new Button[KillFx.COUNT];
	private Button killFxButton;
	private Button chessButton;

	FxScreen() {
		super(Component.literal("Kill-Effekte"));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int top = this.height / 2 - 100;

		Button title = this.addRenderableWidget(Button.builder(Component.literal("Kill-Effekte waehlen (Taste J)"), b -> {
		}).pos(cx - 155, top).size(310, 20).build());
		title.active = false;

		for (int i = 0; i < KillFx.COUNT; i++) {
			final int index = i;
			int col = i % 2;
			int row = i / 2;

			this.effectButtons[i] = this.addRenderableWidget(Button.builder(Component.literal(KillFx.NAMES[i]), b -> {
				Config.effect = index;
				Config.save();
				this.refresh();
			}).pos(cx - 155 + col * 160, top + 28 + row * 24).size(150, 20).build());
		}

		int y = top + 28 + 3 * 24 + 6;

		this.addRenderableWidget(Button.builder(Component.literal("Vorschau (4 Bloecke vor dir)"), b -> KillFx.preview())
				.pos(cx - 155, y).size(310, 20).build());

		this.killFxButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
			Config.killEffects = !Config.killEffects;
			Config.save();
			this.refresh();
		}).pos(cx - 155, y + 28).size(150, 20).build());

		this.chessButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
			Config.chessIcons = !Config.chessIcons;
			Config.save();
			this.refresh();
		}).pos(cx + 5, y + 28).size(150, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Schliessen"), b -> this.onClose())
				.pos(cx - 155, y + 56).size(310, 20).build());

		this.refresh();
	}

	private void refresh() {
		for (int i = 0; i < KillFx.COUNT; i++) {
			if (i == Config.effect) {
				this.effectButtons[i].setMessage(Component.literal("> " + KillFx.NAMES[i] + " <").withStyle(ChatFormatting.GREEN));
			} else {
				this.effectButtons[i].setMessage(Component.literal(KillFx.NAMES[i]));
			}
		}

		this.killFxButton.setMessage(Component.literal("Kill-Effekte: " + (Config.killEffects ? "AN" : "AUS")));
		this.chessButton.setMessage(Component.literal("Schach-Icons: " + (Config.chessIcons ? "AN" : "AUS")));
	}

	/** Das Spiel soll im Hintergrund weiterlaufen, damit du die Vorschau siehst. */
	public boolean isPauseScreen() {
		return false;
	}
}
