package io.github.bizcub.bubbletrail.fabric;

import io.github.bizcub.bubbletrail.client.BubbleTrail;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class BubbleTrailClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BubbleTrail trail = new BubbleTrail();
        ClientTickEvents.END_CLIENT_TICK.register(trail::tick);
    }
}
