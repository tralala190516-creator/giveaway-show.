package sk.gshow;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class ShowMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("gshow", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.gshow.open", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));
        State.load();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("gshow", "hud"), (graphics, delta) -> Hud.render(graphics));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (State.tick()) {
                Arena.build();
                client.gui.setScreen(new ShowScreen());
            }
            if (State.phase == State.Phase.IDLE) Arena.clear();
            while (open.consumeClick()) {
                if (Auction.live) client.gui.setScreen(new AuctionLiveScreen());
                else if (State.phase == State.Phase.PLAYING || State.phase == State.Phase.DONE) {
                    client.gui.setScreen(new ShowScreen());
                } else {
                    client.gui.setScreen(new MenuScreen());
                }
            }
        });
    }
}
