package com.gtnhplanner.ui.world;

import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;

import com.gtnhplanner.blueprint.HatchRole;
import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.blueprint.game.BlueprintSession;
import com.gtnhplanner.machines.web.EnergyHatches;

/**
 * In-world hatch picker: role, optional energy-hatch family, subnet and filter. Writes back into the loaded blueprint
 * JSON. Vanilla screen so it works with the planner closed.
 */
public final class HatchPickerGui extends GuiScreen {

    private final Vec3i world;
    private HatchRole role;
    private String tier;
    private GuiTextField subnet;
    private GuiTextField filter;
    private final List<HatchRole> roles = List.of(HatchRole.values());

    public HatchPickerGui(final Vec3i world, final HatchRole current, final String subnetId, final String filterText,
        final String tier) {
        this.world = world;
        this.role = current == null ? HatchRole.ITEM_IN : current;
        this.tier = tier == null ? "" : tier;
        this.subnetStart = subnetId == null ? "" : subnetId;
        this.filterStart = filterText == null ? "" : filterText;
    }

    private String subnetStart;
    private String filterStart;

    public HatchPickerGui(final Vec3i world, final com.gtnhplanner.blueprint.Blueprint.Hatch hatch) {
        this(
            world,
            hatch == null ? HatchRole.ITEM_IN : hatch.role(),
            hatch == null ? "" : hatch.subnetId(),
            hatch == null ? "" : hatch.filter(),
            hatch == null ? "" : hatch.tier());
        subnetStart = hatch == null || hatch.subnetId() == null ? "" : hatch.subnetId();
        filterStart = hatch == null || hatch.filter() == null ? "" : hatch.filter();
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        final int left = width / 2 - 120;
        int y = 40;
        for (int i = 0; i < roles.size(); i++) {
            final HatchRole r = roles.get(i);
            buttonList.add(new GuiButton(i, left, y, 240, 18, (r == role ? "> " : "  ") + label(r)));
            y += 20;
        }
        y += 6;
        subnet = new GuiTextField(fontRendererObj, left, y, 240, 16);
        subnet.setMaxStringLength(64);
        subnet.setText(subnetStart == null ? "" : subnetStart);
        y += 22;
        filter = new GuiTextField(fontRendererObj, left, y, 240, 16);
        filter.setMaxStringLength(64);
        filter.setText(filterStart == null ? "" : filterStart);
        y += 24;
        if (role == HatchRole.ENERGY) {
            int id = 100;
            for (final EnergyHatches.Type type : EnergyHatches.TYPES) {
                buttonList.add(
                    new GuiButton(
                        id++,
                        left,
                        y,
                        240,
                        18,
                        (type.id()
                            .equals(tier) ? "> " : "  ") + type.label()));
                y += 20;
                if (id > 106) break;
            }
        }
        buttonList.add(new GuiButton(200, left, height - 28, 116, 20, "Save"));
        buttonList.add(new GuiButton(201, left + 124, height - 28, 116, 20, "Cancel"));
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void updateScreen() {
        if (!stillValid()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.updateScreen();
        if (subnet != null) subnet.updateCursorCounter();
        if (filter != null) filter.updateCursorCounter();
    }

    private boolean stillValid() {
        if (mc == null || mc.theWorld == null || mc.thePlayer == null) return false;
        if (!BlueprintSession.loaded() || !BlueprintSession.sameDimension(mc.theWorld)) return false;
        if (world == null || world.y() < 0 || world.y() > 255) return false;
        return true;
    }

    @Override
    protected void actionPerformed(final GuiButton button) {
        if (button.id == 200) {
            if (stillValid()) save();
            mc.displayGuiScreen(null);
            return;
        }
        if (button.id == 201) {
            mc.displayGuiScreen(null);
            return;
        }
        if (button.id >= 0 && button.id < roles.size()) {
            role = roles.get(button.id);
            if (role != HatchRole.ENERGY) tier = "";
            initGui();
            return;
        }
        if (button.id >= 100 && button.id < 100 + EnergyHatches.TYPES.size()) {
            tier = EnergyHatches.TYPES.get(button.id - 100)
                .id();
            initGui();
        }
    }

    @Override
    protected void keyTyped(final char typed, final int key) {
        if (key == 1) {
            mc.displayGuiScreen(null);
            return;
        }
        if (subnet != null && subnet.textboxKeyTyped(typed, key)) return;
        if (filter != null && filter.textboxKeyTyped(typed, key)) return;
        super.keyTyped(typed, key);
    }

    @Override
    protected void mouseClicked(final int x, final int y, final int button) {
        if (subnet != null) subnet.mouseClicked(x, y, button);
        if (filter != null) filter.mouseClicked(x, y, button);
        super.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(final int mx, final int my, final float pt) {
        if (!stillValid()) {
            mc.displayGuiScreen(null);
            return;
        }
        drawDefaultBackground();
        drawCenteredString(
            fontRendererObj,
            "Hatch seat  " + world.x() + " " + world.y() + " " + world.z(),
            width / 2,
            16,
            0xFFFFFF);
        if (subnet != null) {
            drawString(fontRendererObj, "Subnet", width / 2 - 120, subnet.yPosition - 10, 0xAAAAAA);
            subnet.drawTextBox();
        }
        if (filter != null) {
            drawString(fontRendererObj, "Filter", width / 2 - 120, filter.yPosition - 10, 0xAAAAAA);
            filter.drawTextBox();
        }
        super.drawScreen(mx, my, pt);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void save() {
        if (!stillValid()) return;
        BlueprintSession.putHatch(
            BlueprintSession.newHatch(
                world,
                role,
                tier == null || tier.isEmpty() ? null : tier,
                empty(filter == null ? null : filter.getText()),
                empty(subnet == null ? null : subnet.getText())));
        WorldView.say("Hatch: " + label(role));
    }

    private static String empty(final String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String label(final HatchRole role) {
        return switch (role) {
            case ITEM_IN -> "Input Bus";
            case ITEM_OUT -> "Output Bus";
            case FLUID_IN -> "Input Hatch";
            case FLUID_OUT -> "Output Hatch";
            case ENERGY -> "Energy Hatch";
            case DYNAMO -> "Dynamo Hatch";
            case MAINTENANCE -> "Maintenance Hatch";
            case MUFFLER -> "Muffler Hatch";
            case ME_ITEM_IN -> "ME Input Bus";
            case ME_ITEM_OUT -> "ME Output Bus";
            case ME_FLUID_IN -> "ME Input Hatch";
            case ME_FLUID_OUT -> "ME Output Hatch";
            case OTHER -> "Other";
        };
    }
}
