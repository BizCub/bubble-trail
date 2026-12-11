package io.github.bizcub.bubbletrail.forge;

import io.github.bizcub.bubbletrail.client.BubbleTrail;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.IExtensionPoint.DisplayTest;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("bubble_trail")
public final class ForgeEntrypoint {
    public ForgeEntrypoint(FMLJavaModLoadingContext context) {
        context.registerExtensionPoint(DisplayTest.class, DisplayTest.IGNORE_ALL_VERSION);
        if (FMLEnvironment.dist.isClient()) {
            Client.register();
        }
    }

    private static final class Client {
        private static void register() {
            BubbleTrail trail = new BubbleTrail();
            TickEvent.ClientTickEvent.Post.BUS.addListener(event -> trail.tick(Minecraft.getInstance()));
        }
    }
}
