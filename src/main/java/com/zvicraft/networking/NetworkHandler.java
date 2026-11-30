package com.zvicraft.networking;

import com.zvicraft.keybinding.KeyBindingHandler;
import com.zvicraft.power.PowerSystem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class NetworkHandler {
    public static void register() {
        System.out.println("NetworkHandler registering..."); // DEBUG

        // Register the payload types
        PayloadTypeRegistry.playC2S().register(
                KeyBindingHandler.PowerActivationPayload.ID,
                KeyBindingHandler.PowerActivationPayload.CODEC
        );
        
        PayloadTypeRegistry.playS2C().register(
                IconChangePayload.ID,
                IconChangePayload.CODEC
        );
        System.out.println("Payload types registered!"); // DEBUG

        // Register the packet handler
        ServerPlayNetworking.registerGlobalReceiver(
                KeyBindingHandler.PowerActivationPayload.ID,
                (payload, context) -> {
                    System.out.println("Received power activation packet for slot: " + payload.slot()); // DEBUG
                    int slot = payload.slot();

                    context.server().execute(() -> {
                        System.out.println("Executing power activation on server thread..."); // DEBUG

                        try {
                            ServerPlayerEntity player = context.player();
                            if (slot < 1 || slot > 2) {
                                return; // ignore bad slot numbers from the client
                            }

                            // וודא שהשחקן מאותחל לפני שמנסה לטעון כוחות
                            PowerSystem.initializePlayerPowers(player);

                            PowerSystem.PowerData powerData = PowerSystem.getPowerInSlot(player, slot);
                            if (powerData != null && powerData.isActive) {
                                PowerSystem.activatePower(player, powerData);
                            } else if (powerData != null) {
                                player.sendMessage(Text.of(powerData.powerType.getName() + " is still preparing..."), true);
                            } else {
                                // Empty slot: do NOT hand out a random power here. That used to
                                // overwrite slot 1 when slot 2 was pressed, and gave a free power
                                // after every server restart. First-join powers come from PowerEvents.
                                player.sendMessage(Text.of("No power in slot " + slot), true);
                            }
                        } catch (Exception e) {
                            System.err.println("Error handling power activation: " + e.getMessage());
                            e.printStackTrace();
                        }
                    });
                }
        );
        System.out.println("NetworkHandler registration complete!"); // DEBUG
    }
    
    public static void sendIconChange(ServerPlayerEntity player, Identifier iconTexture) {
        ServerPlayNetworking.send(player, new IconChangePayload(iconTexture));
    }
}