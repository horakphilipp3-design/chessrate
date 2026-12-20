package com.chessrate.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The cosmetics menu (opens with the # key). */
final class CosScreen extends Screen {
	private static final String[] CATS = {"Pets", "Wings", "Boots", "Bandana", "Auras"};
	private static final String[] KEYS = {"pets", "wings", "boots", "bandana", "aura"};
	private static final String[][] NAMES = {
			{"Ember", "Ghosty", "Blobby"},
			{"Angel Wings", "Demon Wings", "Crystal Wings"},
			{"Ember Boots", "Frost Boots", "Royal Boots"},
			{"Ninja Band", "Skull Band", "Neon Band"},
			{"Inferno", "Frost", "Void"}
	};
	private static final String[][] SUBS = {
			{"Baby red dragon", "Floating ghost", "Slime buddy"},
			{"White feathers", "Bat wings", "Glowing shards"},
			{"Burning soles", "Icy steps", "Pure gold"},
			{"Red ninja", "Pirate skull", "Cyber glow"},
			{"Flames", "Snowfall", "Dark magic"}
	};

	private static final int PW = 380;
	private static final int PH = 252;
	private static final int R = 4;

	private static final int ACCENT = 0xFFFF7854;
	private static final int PANEL = 0xFF121218;
	private static final int PANEL_EDGE = 0xFF2A2A36;
	private static final int SIDEBAR = 0xFF1A1A23;
	private static final int CARD = 0xFF20202B;
	private static final int CARD_HOVER = 0xFF2A2A38;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFF9AA0B4;

	private int px;
	private int py;
	private int cat = 0;
	private final Button[] catButtons = new Button[5];
	private final Button[][] itemButtons = new Button[5][3];
	private Button closeButton;

	CosScreen() {
		super(Component.literal("Cosmetics"));
	}

	// ---- Positionen
	private int slotX() {
		return px + 14;
	}

	private int slotY(int i) {
		return py + 40 + i * 42;
	}

	private int cardX(int i) {
		return px + 72 + i * 102;
	}

	private int cardY() {
		return py + 64;
	}

	private static final int CARD_W = 92;
	private static final int CARD_H = 156;

	@Override
	protected void init() {
		this.px = (this.width - PW) / 2;
		this.py = (this.height - PH) / 2;

		// Unsichtbare Buttons: sie kuemmern sich nur um die Klicks. Gezeichnet wird alles selbst.
		for (int i = 0; i < 5; i++) {
			final int index = i;
			this.catButtons[i] = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
				this.cat = index;
				this.refresh();
			}).pos(slotX() + 4, slotY(i) + 4).size(28, 28).build());

			for (int k = 0; k < 3; k++) {
				final int item = k;
				this.itemButtons[i][k] = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
					Config.equipped[index] = Config.equipped[index] == item ? -1 : item;
					Config.save();
				}).pos(cardX(k) + 4, cardY() + 4).size(CARD_W - 8, CARD_H - 8).build());
			}
		}

		this.closeButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> this.onClose())
				.pos(px + PW - 28 + 3, py + 8 + 3).size(14, 14).build());

		this.refresh();
	}

	private void refresh() {
		for (int c = 0; c < 5; c++) {
			for (int k = 0; k < 3; k++) {
				this.itemButtons[c][k].visible = c == this.cat;
			}
		}
	}

	// ---- Zeichnen
	private static boolean hit(int mx, int my, int x0, int y0, int x1, int y1) {
		return mx >= x0 && mx < x1 && my >= y0 && my < y1;
	}

	/** Rechteck mit leicht abgerundeten Ecken. */
	private static void rr(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int color) {
		g.fill(x0 + r, y0, x1 - r, y1, color);
		g.fill(x0, y0 + r, x0 + r, y1 - r, color);
		g.fill(x1 - r, y0 + r, x1, y1 - r, color);

		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(x0 + inset, y0 + i, x0 + r, y0 + i + 1, color);
			g.fill(x1 - r, y0 + i, x1 - inset, y0 + i + 1, color);
			g.fill(x0 + inset, y1 - i - 1, x0 + r, y1 - i, color);
			g.fill(x1 - r, y1 - i - 1, x1 - inset, y1 - i, color);
		}
	}

	private static Identifier gui(String name) {
		return Identifier.fromNamespaceAndPath("chessrate", "textures/gui/" + name + ".png");
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);

		var font = Minecraft.getInstance().font;

		// Fenster
		rr(g, px - 1, py - 1, px + PW + 1, py + PH + 1, R + 1, PANEL_EDGE);
		rr(g, px, py, px + PW, py + PH, R, PANEL);
		g.text(font, "COSMETICS", px + 16, py + 16, ACCENT);

		// Schliessen-Knopf
		boolean closeHover = hit(mouseX, mouseY, px + PW - 28, py + 8, px + PW - 8, py + 28);
		rr(g, px + PW - 28, py + 8, px + PW - 8, py + 28, R, closeHover ? CARD_HOVER : CARD);
		g.centeredText(font, "x", px + PW - 18, py + 14, closeHover ? WHITE : GRAY);

		// Seitenleiste mit den 5 Kategorien
		rr(g, px + 8, py + 34, px + 62, py + PH - 8, R, SIDEBAR);

		for (int i = 0; i < 5; i++) {
			int sx = slotX();
			int sy = slotY(i);
			boolean selected = i == this.cat;
			boolean hover = hit(mouseX, mouseY, sx, sy, sx + 36, sy + 36);

			if (selected || hover) {
				rr(g, sx, sy, sx + 36, sy + 36, R, selected ? CARD_HOVER : CARD);
			}

			if (selected) {
				g.fill(px + 8, sy + 8, px + 10, sy + 28, ACCENT);
			}

			g.blit(RenderPipelines.GUI_TEXTURED, gui("icon_" + KEYS[i] + (selected ? "_on" : "")), sx + 2, sy + 2, 0f, 0f, 32, 32, 32, 32);
		}

		// Kopfzeile der Kategorie
		g.text(font, CATS[this.cat], px + 72, py + 44, WHITE);
		g.text(font, "Click an item to equip it, click again to remove it.", px + 72, py + 54, GRAY);

		// Karten
		for (int i = 0; i < 3; i++) {
			int cx = cardX(i);
			int cy = cardY();
			boolean equipped = Config.equipped[this.cat] == i;
			boolean hover = hit(mouseX, mouseY, cx, cy, cx + CARD_W, cy + CARD_H);

			if (equipped) {
				rr(g, cx - 1, cy - 1, cx + CARD_W + 1, cy + CARD_H + 1, R + 1, ACCENT);
			}

			rr(g, cx, cy, cx + CARD_W, cy + CARD_H, R, hover ? CARD_HOVER : CARD);
			rr(g, cx + 12, cy + 12, cx + CARD_W - 12, cy + 12 + 68, R, PANEL);
			g.blit(RenderPipelines.GUI_TEXTURED, gui("item_" + KEYS[this.cat] + "_" + i), cx + CARD_W / 2 - 32 + 0, cy + 14, 0f, 0f, 64, 64, 64, 64);
			g.centeredText(font, NAMES[this.cat][i], cx + CARD_W / 2, cy + 90, WHITE);
			g.centeredText(font, SUBS[this.cat][i], cx + CARD_W / 2, cy + 102, GRAY);

			int bx0 = cx + 10;
			int by0 = cy + CARD_H - 30;
			int bx1 = cx + CARD_W - 10;
			int by1 = cy + CARD_H - 12;
			boolean pillHover = hit(mouseX, mouseY, bx0, by0, bx1, by1);

			if (equipped) {
				rr(g, bx0, by0, bx1, by1, R, ACCENT);
				g.centeredText(font, "EQUIPPED", cx + CARD_W / 2, by0 + 5, 0xFF101014);
			} else {
				rr(g, bx0, by0, bx1, by1, R, pillHover ? 0xFF3D3D52 : 0xFF2E2E3C);
				g.centeredText(font, "EQUIP", cx + CARD_W / 2, by0 + 5, WHITE);
			}
		}

		g.text(font, "Tip: press F5 to see your character. Only you can see your cosmetics.", px + 72, py + PH - 18, GRAY);
	}

	/** The game keeps running in the background. */
	public boolean isPauseScreen() {
		return false;
	}
}
