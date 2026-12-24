package com.gtnhplanner.client;

import com.gtnhplanner.blueprint.game.BlueprintSession;
import com.gtnhplanner.data.flowchart.Plan;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

public class WorldHandler {

    @SubscribeEvent
    public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Plan.unloadPlan();
        BlueprintSession.releaseWorld();
    }
}
