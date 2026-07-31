package polaris.screens.modernui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import polaris.api.module.Module;
import polaris.api.module.ModuleCategory;
import polaris.api.module.ModuleManager;
import polaris.screens.modernui.impl.*;
import polaris.utils.render.ui.Render2D;
import polaris.manager.Manager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ClickGuiScreen extends Screen {
    private static final float BACKGROUND_DIM_ALPHA = 100.0F;
    private static final float MIN_PANEL_WIDTH = 520.0F;
    private static final float MIN_PANEL_HEIGHT = 380.0F;
    private static final float MAX_PANEL_WIDTH = 1500.0F;
    private static final float MAX_PANEL_HEIGHT = 1200.0F;

    private final PanelBackground background = new PanelBackground();
    private final Header header = new Header();
    private final CategoryPanel categoryPanel = new CategoryPanel();
    private final SearchHandler searchHandler = new SearchHandler();

    public ClickGuiScreen() {
        super(Component.literal("ClickGui"));
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        Render2D.beginFrame(graphics);
        renderBackgroundDim(width, height);
        Render2D.flush();

        graphics.nextStratum();
        Render2D.beginFrame(graphics);
        renderContent(graphics, mouseX, mouseY);
        Render2D.flush();
    }

    private void renderBackgroundDim(float screenWidth, float screenHeight) {
        Render2D.rect(
                -5.0F,
                -5.0F,
                screenWidth + 10.0F,
                screenHeight + 10.0F,
                0.0F,
                new java.awt.Color(0, 0, 0, Math.round(BACKGROUND_DIM_ALPHA)).getRGB()
        );
    }

    private void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        float sf = polaris.api.module.impl.visual.Hud.getGuiScale();

        float panelWidth = Math.max(MIN_PANEL_WIDTH * sf, width * 0.65F * sf);
        float panelHeight = Math.max(MIN_PANEL_HEIGHT * sf, height * 0.70F * sf);

        panelWidth = Math.min(panelWidth, MAX_PANEL_WIDTH * sf);
        panelHeight = Math.min(panelHeight, MAX_PANEL_HEIGHT * sf);

        float x = (width - panelWidth) * 0.5F;
        float y = (height - panelHeight) * 0.5F;

        searchHandler.updateAnimations();
        background.render(graphics, x, y, panelWidth, panelHeight, categoryPanel.selectedCategory(), !normalizeSearch(searchHandler.getSearchText()).isEmpty(), currentModules(), mouseX, mouseY);
        Render2D.beginFrame(graphics);
        header.render(graphics, x, y, panelWidth, categoryPanel.previousCategory(), categoryPanel.selectedCategory(), categoryPanel.headerProgress(), searchHandler);
        categoryPanel.render(x, y);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchHandler.isSearchActive() && searchHandler.handleSearchKey(event)) {
            return true;
        }
        if (background.keyPressed(event)) {
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            minecraft.setScreen(null);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchHandler.isSearchActive() && searchHandler.handleSearchChar(event)) {
            return true;
        }
        if (background.charTyped(event)) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        float sf = polaris.api.module.impl.visual.Hud.getGuiScale();
        float panelWidth = Math.max(MIN_PANEL_WIDTH * sf, width * 0.65F * sf);
        float panelHeight = Math.max(MIN_PANEL_HEIGHT * sf, height * 0.70F * sf);
        panelWidth = Math.min(panelWidth, MAX_PANEL_WIDTH * sf);
        panelHeight = Math.min(panelHeight, MAX_PANEL_HEIGHT * sf);
        float x = (width - panelWidth) * 0.5F;
        float y = (height - panelHeight) * 0.5F;

        boolean searchHovered = header.isSearchBoxHovered(event.x(), event.y(), x, y);
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && searchHovered) {
            searchHandler.setSearchActive(true);
            return true;
        }
        if (searchHandler.isSearchActive() && !searchHovered) {
            searchHandler.setSearchActive(false);
        }
        if (background.mouseClicked(event, doubled)) {
            return true;
        }
        if (categoryPanel.mouseClicked(event, x, y)) {
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (background.mouseReleased(event)) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (background.mouseDragged(event, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (background.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(null);
    }

    private List<Module> currentModules() {
        String query = normalizeSearch(searchHandler.getSearchText());
        if (query.isEmpty()) {
            return modulesForCategory(categoryPanel.selectedCategory());
        }

        ModuleManager manager = Manager.getModules();
        if (manager == null) {
            return List.of();
        }

        List<Module> filtered = new ArrayList<>();
        for (Module module : manager.getModules()) {
            if (module.isHidden()) {
                continue;
            }
            if (normalizeSearch(module.getName()).contains(query)) {
                filtered.add(module);
            }
        }
        return filtered;
    }

    private List<Module> modulesForCategory(ModuleCategory category) {
        ModuleManager manager = Manager.getModules();
        if (manager == null || category == null) {
            return List.of();
        }
        List<Module> result = new ArrayList<>();
        for (Module module : manager.getByCategory(category)) {
            if (!module.isHidden()) {
                result.add(module);
            }
        }
        return result;
    }

    private String normalizeSearch(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }
}
