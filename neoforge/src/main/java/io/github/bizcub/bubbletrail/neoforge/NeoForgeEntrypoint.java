package io.github.bizcub.bubbletrail.neoforge;

import io.github.bizcub.bubbletrail.client.BubbleTrail;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "bubble_trail", dist = Dist.CLIENT)
public final class NeoForgeEntrypoint {
    public NeoForgeEntrypoint() {
        BubbleTrail trail = new BubbleTrail();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> trail.tick(Minecraft.getInstance()));
    }
}
