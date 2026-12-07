package com.custom.universalencyclopedia.client;

import com.custom.universalencyclopedia.compat.JeiCompat;
import com.custom.universalencyclopedia.data.EncyclopediaData;
import com.custom.universalencyclopedia.data.ItemSetManager;
import com.custom.universalencyclopedia.data.ItemSetManager.ItemSet;
import com.custom.universalencyclopedia.data.ModAttachments;
import com.custom.universalencyclopedia.data.ModCategoryManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EncyclopediaScreen extends Screen {
    private static final int COLS = 9;
    private static final int ROWS = 6;
    private static final int ITEMS_PER_PAGE = COLS * ROWS;

    private List<String> categories = List.of();
    private int selectedTab = 0;
    private int modScrollOffset = 0;
    private int itemPage = 0;
    private EditBox searchBox;

    public EncyclopediaScreen() {
        super(Component.translatable("item.universalencyclopedia.encyclopedia"));
    }

    @Override
    protected void init() {
        super.init();
        if (this.minecraft != null && this.minecraft.level != null) {
            ModCategoryManager.ensureInitialized(this.minecraft.level.enabledFeatures(), this.minecraft.level.registryAccess());
        } else {
            ModCategoryManager.ensureInitialized();
        }

        List<String> list = new ArrayList<>();
        list.add("__SETS__");
        list.addAll(ModCategoryManager.getAllModIds());
        this.categories = list;

        int guiW = 350;
        int guiH = 220;
        int left = (this.width - guiW) / 2;
        int top = (this.height - guiH) / 2;

        this.searchBox = new EditBox(this.font, left + 195, top + 6, 145, 14, Component.literal("アイテム検索"));
        this.searchBox.setHint(Component.literal("§7アイテム名で検索..."));
        this.searchBox.setResponder(text -> this.itemPage = 0);
        this.addRenderableWidget(this.searchBox);
    }

    private EncyclopediaData getData() {
        if (this.minecraft != null && this.minecraft.player != null) {
            return this.minecraft.player.getData(ModAttachments.ENCYCLOPEDIA_DATA);
        }
        return EncyclopediaData.EMPTY;
    }

    private boolean isSearching() {
        return this.searchBox != null && !this.searchBox.getValue().trim().isEmpty();
    }

    private List<ResourceLocation> getSearchResults() {
        String query = this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<ResourceLocation> results = new ArrayList<>();
        for (String modId : ModCategoryManager.getAllModIds()) {
            for (ResourceLocation id : ModCategoryManager.getItemsForMod(modId)) {
                Item item = BuiltInRegistries.ITEM.get(id);
                String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
                if (name.contains(query) || id.toString().toLowerCase(Locale.ROOT).contains(query)) {
                    results.add(id);
                }
            }
        }
        return results;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        int guiW = 350;
        int guiH = 220;
        int left = (this.width - guiW) / 2;
        int top = (this.height - guiH) / 2;

        guiGraphics.fill(left - 2, top - 2, left + guiW + 2, top + guiH + 2, 0xFF5A4632);
        guiGraphics.fill(left, top, left + guiW, top + guiH, 0xEE1E1A16);

        EncyclopediaData data = getData();
        guiGraphics.drawString(this.font, "§6§lアイテム図鑑 §7(登録: " + data.count() + "種)", left + 10, top + 9, 0xFFFFFF);

        // 左パネル：カテゴリ一覧
        int listX = left + 8;
        int listY = top + 26;
        int listW = 120;
        int visibleTabs = 11;

        for (int i = 0; i < visibleTabs; i++) {
            int idx = modScrollOffset + i;
            if (idx >= categories.size()) break;

            int rowY = listY + i * 16;
            boolean isSelected = !isSearching() && (idx == selectedTab);
            boolean isHovered = mouseX >= listX && mouseX <= listX + listW && mouseY >= rowY && mouseY < rowY + 15;

            int bgColor = isSelected ? 0xFF7A5C38 : (isHovered ? 0xFF3E352C : 0xFF2A241E);
            guiGraphics.fill(listX, rowY, listX + listW, rowY + 15, bgColor);

            String catId = categories.get(idx);
            String label;
            if ("__SETS__".equals(catId)) {
                label = "§d★ セット報酬（仮）";
            } else {
                String name = ModCategoryManager.getModDisplayName(catId);
                int unlocked = ModCategoryManager.getUnlockedCompletableCountForMod(catId, data);
                int total = ModCategoryManager.getCompletableItemsForMod(catId).size();
                String crown = (total > 0 && unlocked >= total) ? "§6👑" : "";
                if (name.length() > 11) {
                    name = name.substring(0, 10) + "..";
                }
                label = crown + "§f" + name + " §7" + unlocked + "/" + total;
            }
            guiGraphics.drawString(this.font, label, listX + 4, rowY + 4, 0xFFFFFF, false);
        }

        // 右パネル
        int rightX = left + 134;
        int rightY = top + 26;
        int rightW = guiW - 142;
        int rightH = guiH - 34;
        guiGraphics.fill(rightX, rightY, rightX + rightW, rightY + rightH, 0xAA14110E);

        if (isSearching()) {
            List<ResourceLocation> found = getSearchResults();
            renderItemGrid(guiGraphics, data, "§b検索結果: " + found.size() + "件", found, rightX, rightY, rightW, rightH, mouseX, mouseY);
        } else if (selectedTab < categories.size()) {
            String selectedId = categories.get(selectedTab);
            if ("__SETS__".equals(selectedId)) {
                renderSetsPanel(guiGraphics, data, rightX, rightY, mouseX, mouseY);
            } else {
                String modName = ModCategoryManager.getModDisplayName(selectedId);
                List<ResourceLocation> items = ModCategoryManager.getItemsForMod(selectedId);
                int unlocked = ModCategoryManager.getUnlockedCompletableCountForMod(selectedId, data);
                int compTotal = ModCategoryManager.getCompletableItemsForMod(selectedId).size();
                String header = String.format("§e%s §7(%d/%d種)", modName, unlocked, compTotal);
                renderItemGrid(guiGraphics, data, header, items, rightX, rightY, rightW, rightH, mouseX, mouseY);
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderSetsPanel(GuiGraphics guiGraphics, EncyclopediaData data, int x, int y, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, "§d§lセット報酬一覧（仮） §8(クリックでJEI表示)", x + 8, y + 6, 0xFFFFFF, false);
        List<ItemSet> sets = ItemSetManager.getSets();
        ItemStack hoveredStack = ItemStack.EMPTY;

        for (int i = 0; i < sets.size(); i++) {
            ItemSet set = sets.get(i);
            int rowY = y + 22 + i * 40;
            boolean done = set.isCompleted(data);

            guiGraphics.fill(x + 6, rowY, x + 202, rowY + 37, done ? 0x55225522 : 0x55333333);
            String title = (done ? "§a[達成済] §f" : "§e[未達成] §f") + set.title();
            guiGraphics.drawString(this.font, title, x + 10, rowY + 3, 0xFFFFFF, false);

            for (int j = 0; j < set.requiredItems().size(); j++) {
                ResourceLocation reqId = set.requiredItems().get(j);
                Item item = BuiltInRegistries.ITEM.get(reqId);
                ItemStack stack = new ItemStack(item);
                int ix = x + 12 + j * 22;
                int iy = rowY + 16;

                guiGraphics.renderItem(stack, ix, iy);
                if (!data.hasItem(reqId)) {
                    guiGraphics.pose().pushPose();
                    guiGraphics.pose().translate(0, 0, 200);
                    guiGraphics.fill(ix, iy, ix + 16, iy + 16, 0xAA101010);
                    guiGraphics.pose().popPose();
                }
                if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                    hoveredStack = stack;
                }
            }

            guiGraphics.drawString(this.font, "§7→ 報酬:", x + 112, rowY + 20, 0xFFFFFF, false);
            ItemStack rewardStack = new ItemStack(set.rewardItem(), set.rewardCount());
            int rx = x + 162;
            int ry = rowY + 16;
            guiGraphics.renderItem(rewardStack, rx, ry);
            if (mouseX >= rx && mouseX < rx + 16 && mouseY >= ry && mouseY < ry + 16) {
                hoveredStack = rewardStack;
            }
        }

        if (!hoveredStack.isEmpty()) {
            guiGraphics.renderTooltip(this.font, hoveredStack, mouseX, mouseY);
        }
    }

    private void renderItemGrid(GuiGraphics guiGraphics, EncyclopediaData data, String header,
                                List<ResourceLocation> items, int x, int y, int w, int h, int mouseX, int mouseY) {
        int maxPage = Math.max(1, (int) Math.ceil(items.size() / (double) ITEMS_PER_PAGE));
        if (itemPage >= maxPage) itemPage = maxPage - 1;

        guiGraphics.drawString(this.font,
                header + String.format("  §7Page %d/%d", itemPage + 1, maxPage),
                x + 8, y + 6, 0xFFFFFF, false);

        int startIdx = itemPage * ITEMS_PER_PAGE;
        ItemStack hoveredStack = ItemStack.EMPTY;
        boolean hoveredIsUnlocked = false;

        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIdx + i;
            if (idx >= items.size()) break;

            int col = i % COLS;
            int row = i / COLS;
            int ix = x + 10 + col * 21;
            int iy = y + 22 + row * 22;

            ResourceLocation id = items.get(idx);
            boolean isUnlocked = data.hasItem(id);

            guiGraphics.fill(ix - 1, iy - 1, ix + 17, iy + 17, isUnlocked ? 0x664A3B2C : 0x661C1C1C);

            Item item = BuiltInRegistries.ITEM.get(id);
            ItemStack stack = new ItemStack(item);
            guiGraphics.renderItem(stack, ix, iy);

            if (!isUnlocked) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(0, 0, 200);
                guiGraphics.fill(ix, iy, ix + 16, iy + 16, 0xCC121212);
                guiGraphics.drawCenteredString(this.font, "?", ix + 8, iy + 4, 0xFF777777);
                guiGraphics.pose().popPose();
            }

            if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                hoveredStack = stack;
                hoveredIsUnlocked = isUnlocked;
            }
        }

        guiGraphics.drawString(this.font, "§8左クリック:JEIレシピ / 右クリック:用途 / ホイール:ページ", x + 6, y + h - 11, 0xAAAAAA, false);

        if (!hoveredStack.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            if (hoveredIsUnlocked) {
                lines.add(hoveredStack.getHoverName());
                lines.add(Component.literal("§a[登録済み] §8左クリックでJEIレシピ確認"));
            } else {
                lines.add(Component.literal("§7未登録: ").append(hoveredStack.getHoverName()));
                lines.add(Component.literal("§e左クリックでJEIレシピ（作り方）を確認"));
            }
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        int guiW = 350;
        int guiH = 220;
        int left = (this.width - guiW) / 2;
        int top = (this.height - guiH) / 2;
        int listX = left + 8;
        int listY = top + 26;
        int listW = 120;
        int visibleTabs = 11;

        for (int i = 0; i < visibleTabs; i++) {
            int idx = modScrollOffset + i;
            if (idx >= categories.size()) break;
            int rowY = listY + i * 16;
            if (mouseX >= listX && mouseX <= listX + listW && mouseY >= rowY && mouseY < rowY + 15) {
                if (this.searchBox != null) {
                    this.searchBox.setValue("");
                }
                this.selectedTab = idx;
                this.itemPage = 0;
                return true;
            }
        }

        int rightX = left + 134;
        int rightY = top + 26;

        if (!isSearching() && selectedTab == 0) {
            List<ItemSet> sets = ItemSetManager.getSets();
            for (int i = 0; i < sets.size(); i++) {
                ItemSet set = sets.get(i);
                int rowY = rightY + 22 + i * 40;
                for (int j = 0; j < set.requiredItems().size(); j++) {
                    int ix = rightX + 12 + j * 22;
                    int iy = rowY + 16;
                    if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(set.requiredItems().get(j)));
                        if (button == 1) JeiCompat.showUses(stack);
                        else JeiCompat.showRecipes(stack);
                        return true;
                    }
                }
                int rx = rightX + 162;
                int ry = rowY + 16;
                if (mouseX >= rx && mouseX < rx + 16 && mouseY >= ry && mouseY < ry + 16) {
                    ItemStack rewardStack = new ItemStack(set.rewardItem(), set.rewardCount());
                    if (button == 1) JeiCompat.showUses(rewardStack);
                    else JeiCompat.showRecipes(rewardStack);
                    return true;
                }
            }
            return false;
        }

        List<ResourceLocation> items = isSearching()
                ? getSearchResults()
                : (selectedTab < categories.size() ? ModCategoryManager.getItemsForMod(categories.get(selectedTab)) : List.of());

        int startIdx = itemPage * ITEMS_PER_PAGE;
        for (int i = 0; i < ITEMS_PER_PAGE; i++) {
            int idx = startIdx + i;
            if (idx >= items.size()) break;
            int col = i % COLS;
            int row = i / COLS;
            int ix = rightX + 10 + col * 21;
            int iy = rightY + 22 + row * 22;
            if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(items.get(idx)));
                if (button == 1) JeiCompat.showUses(stack);
                else JeiCompat.showRecipes(stack);
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int guiW = 350;
        int left = (this.width - guiW) / 2;
        int dir = scrollY > 0 ? -1 : 1;

        if (mouseX < left + 130) {
            int maxOffset = Math.max(0, categories.size() - 11);
            modScrollOffset = Math.max(0, Math.min(maxOffset, modScrollOffset + dir));
            return true;
        } else if (isSearching() || (selectedTab > 0 && selectedTab < categories.size())) {
            int total = isSearching()
                    ? getSearchResults().size()
                    : ModCategoryManager.getItemsForMod(categories.get(selectedTab)).size();
            int maxPage = Math.max(1, (int) Math.ceil(total / (double) ITEMS_PER_PAGE));
            itemPage = Math.max(0, Math.min(maxPage - 1, itemPage + dir));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchBox != null && this.searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            return this.searchBox.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}