package com.gtnhplanner;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.input.Keyboard;

import com.gtnhplanner.client.ChatShare;
import com.gtnhplanner.client.ImportCommand;
import com.gtnhplanner.client.WorldHandler;
import com.gtnhplanner.dev.DevHarness;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;

public class ClientProxy extends CommonProxy {

    private static final KeyBinding openFlowchartKey = new KeyBinding(
        "key.neiflowchart.open",
        Keyboard.KEY_F8,
        "key.categories.neiflowchart");

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
    }

    @Override
    public void init(final FMLInitializationEvent event) {
        super.init(event);

        // Vanilla has to go first since the furnace handler is likely to be overwritten
        Compat.init();

        ClientRegistry.registerKeyBinding(openFlowchartKey);
        // Playing with the planner closed: its keys, the minimap.
        com.gtnhplanner.ui.world.PlannerKeys.register();
        FMLCommonHandler.instance()
            .bus()
            .register(new com.gtnhplanner.ui.world.PlannerKeys());
        MinecraftForge.EVENT_BUS.register(com.gtnhplanner.ui.world.Minimap.INSTANCE);
        MinecraftForge.EVENT_BUS.register(new com.gtnhplanner.ui.world.PinList());
        // A task's screenshots: the planner steps aside while one is taken.
        FMLCommonHandler.instance()
            .bus()
            .register(com.gtnhplanner.ui.task.TaskPictures.INSTANCE);
        MinecraftForge.EVENT_BUS.register(com.gtnhplanner.ui.task.TaskPictures.INSTANCE);
        // A task's quests: the quest book opens to pick one, or on one. Only with the quest book in the game.
        if (com.gtnhplanner.ui.task.TaskQuests.available())
            MinecraftForge.EVENT_BUS.register(com.gtnhplanner.ui.quest.QuestBook.INSTANCE);
        // Plan cards placed on blocks: placing them, seeing them, and the plan overlaid on the world.
        for (final Object world : new Object[] { com.gtnhplanner.ui.world.LinkPicker.INSTANCE,
            com.gtnhplanner.ui.world.LinkTarget.INSTANCE, com.gtnhplanner.ui.world.WorldView.INSTANCE,
            com.gtnhplanner.ui.world.PlanOverlay.INSTANCE, com.gtnhplanner.ui.world.PlacementKeys.INSTANCE,
            com.gtnhplanner.ui.world.BlueprintOverlay.INSTANCE }) {
            MinecraftForge.EVENT_BUS.register(world);
            FMLCommonHandler.instance()
                .bus()
                .register(world);
        }

        final WorldHandler handler = new WorldHandler();
        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance()
            .bus()
            .register(handler);

        // Plans shared in chat: their lines open them.
        MinecraftForge.EVENT_BUS.register(ChatShare.INSTANCE);
        // The planner's screens coming and going (its other sounds play where they happen: ui/sound/Sfx).
        MinecraftForge.EVENT_BUS.register(com.gtnhplanner.ui.sound.ScreenSounds.INSTANCE);
        ClientCommandHandler.instance.registerCommand(new ImportCommand());
        ClientCommandHandler.instance.registerCommand(new com.gtnhplanner.client.OpenPlanCommand());
        ClientCommandHandler.instance.registerCommand(new com.gtnhplanner.client.BlueprintCommand());
        // The website's "Open in the mod": plans it sends to this game, asked about before they open.
        ClientCommandHandler.instance.registerCommand(new com.gtnhplanner.client.WebsiteCommand());
        com.gtnhplanner.client.WebsiteInbox.start();
        // The tour: drives the planner while the player watches.
        com.gtnhplanner.ui.tutorial.Tutorial.register();

        FMLCommonHandler.instance()
            .bus()
            .register(this);

        // Crashes the planner had a hand in: offered for sending; and its section in every crash report.
        com.gtnhplanner.client.CrashReports.init();
        // Whether a newer release is out, asked of GitHub in the background; the planner says so when it opens.
        com.gtnhplanner.client.UpdateCheck.start();

        // Signed in, the planner's plans are the account's: kept in it on every edit and edited together live.
        com.gtnhplanner.cloud.session.game.CloudHooks.init();

        DevHarness.initIfDev();
    }

    @SubscribeEvent
    public void onKeyInput(final InputEvent.KeyInputEvent event) {
        if (openFlowchartKey.isPressed()) {
            com.gtnhplanner.ui.Planner.open();
        }
    }
}
