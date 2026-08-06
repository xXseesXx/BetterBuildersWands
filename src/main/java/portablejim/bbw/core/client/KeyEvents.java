package portablejim.bbw.core.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import portablejim.bbw.BetterBuildersWandsMod;
import portablejim.bbw.core.items.IPatternWandItem;
import portablejim.bbw.network.PacketWandActivate;

/**
 * Created by james on 16/10/15.
 */
public class KeyEvents {

    public KeyBinding keyBinding = new KeyBinding("bbw.key.mode", Keyboard.KEY_NONE, "bbw.key.category");
    public KeyBinding keyBindingFluid = new KeyBinding("bbw.key.fluidmode", Keyboard.KEY_NONE, "bbw.key.category");
    public KeyBinding keyBindingPatternNext = new KeyBinding(
            "bbw.key.pattern.next",
            Keyboard.KEY_NONE,
            "bbw.key.category");
    public KeyBinding keyBindingPatternPrev = new KeyBinding(
            "bbw.key.pattern.prev",
            Keyboard.KEY_NONE,
            "bbw.key.category");
    public KeyBinding keyBindingPatternScaleUp = new KeyBinding(
            "bbw.key.pattern.scaleup",
            Keyboard.KEY_NONE,
            "bbw.key.category");
    public KeyBinding keyBindingPatternScaleDown = new KeyBinding(
            "bbw.key.pattern.scaledown",
            Keyboard.KEY_NONE,
            "bbw.key.category");
    public KeyBinding keyBindingNoiseMode = new KeyBinding(
            "bbw.key.pattern.noisemode",
            Keyboard.KEY_NONE,
            "bbw.key.category");

    private boolean isPressed;
    private boolean isPressedFluid;
    private boolean isPressedPatternNext;
    private boolean isPressedPatternPrev;
    private boolean isPressedScaleUp;
    private boolean isPressedScaleDown;
    private boolean isPressedNoiseMode;

    public KeyEvents() {
        ClientRegistry.registerKeyBinding(keyBinding);
        ClientRegistry.registerKeyBinding(keyBindingFluid);
        ClientRegistry.registerKeyBinding(keyBindingPatternNext);
        ClientRegistry.registerKeyBinding(keyBindingPatternPrev);
        ClientRegistry.registerKeyBinding(keyBindingPatternScaleUp);
        ClientRegistry.registerKeyBinding(keyBindingPatternScaleDown);
        ClientRegistry.registerKeyBinding(keyBindingNoiseMode);
        FMLCommonHandler.instance().bus().register(this);
        isPressed = false;
        isPressedFluid = false;
        isPressedPatternNext = false;
        isPressedPatternPrev = false;
        isPressedScaleUp = false;
        isPressedScaleDown = false;
        isPressedNoiseMode = false;
    }

    @SubscribeEvent
    public void KeyEvent(InputEvent event) {
        boolean currentIsPressed = keyBinding.getIsKeyPressed();
        boolean currentFluidIsPressed = keyBindingFluid.isPressed();

        if (currentIsPressed != isPressed || currentFluidIsPressed != isPressedFluid) {
            isPressed = currentIsPressed;
            PacketWandActivate packet = new PacketWandActivate(currentIsPressed, currentFluidIsPressed);
            BetterBuildersWandsMod.instance.networkWrapper.sendToServer(packet);
        }

        // Handle pattern wand specific keys (client-side only for now)
        handlePatternKeys();
    }

    private void handlePatternKeys() {
        EntityPlayer player = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (player == null) return;

        ItemStack heldItem = player.getHeldItem();
        if (heldItem != null && heldItem.getItem() instanceof IPatternWandItem) {
            IPatternWandItem wandItem = (IPatternWandItem) heldItem.getItem();

            // Pattern cycling
            boolean currentPatternNext = keyBindingPatternNext.isPressed();
            boolean currentPatternPrev = keyBindingPatternPrev.isPressed();

            if (currentPatternNext && !isPressedPatternNext) {
                // Send packet to server
                BetterBuildersWandsMod.instance.networkWrapper.sendToServer(
                        new portablejim.bbw.network.PacketPatternWandUpdate(
                                portablejim.bbw.network.PacketPatternWandUpdate.ACTION_CYCLE_NEXT));

                // Update client-side for immediate feedback
                wandItem.cyclePattern(heldItem, true);
                
                // Display pattern name (with null check)
                portablejim.bbw.core.pattern.IPlacementPattern pattern = wandItem.getPattern(heldItem);
                if (pattern != null) {
                    player.addChatMessage(
                            new net.minecraft.util.ChatComponentText(
                                    "§bPattern: §f" + pattern.getName()));
                } else {
                    player.addChatMessage(
                            new net.minecraft.util.ChatComponentText(
                                    "§cError: No pattern available"));
                }
            }

            if (currentPatternPrev && !isPressedPatternPrev) {
                // Send packet to server
                BetterBuildersWandsMod.instance.networkWrapper.sendToServer(
                        new portablejim.bbw.network.PacketPatternWandUpdate(
                                portablejim.bbw.network.PacketPatternWandUpdate.ACTION_CYCLE_PREV));

                // Update client-side for immediate feedback
                wandItem.cyclePattern(heldItem, false);
                
                // Display pattern name (with null check)
                portablejim.bbw.core.pattern.IPlacementPattern pattern = wandItem.getPattern(heldItem);
                if (pattern != null) {
                    player.addChatMessage(
                            new net.minecraft.util.ChatComponentText(
                                    "§bPattern: §f" + pattern.getName()));
                } else {
                    player.addChatMessage(
                            new net.minecraft.util.ChatComponentText(
                                    "§cError: No pattern available"));
                }
            }

            isPressedPatternNext = currentPatternNext;
            isPressedPatternPrev = currentPatternPrev;

            // Pattern scaling
            boolean currentScaleUp = keyBindingPatternScaleUp.isPressed();
            boolean currentScaleDown = keyBindingPatternScaleDown.isPressed();

            if (currentScaleUp && !isPressedScaleUp) {
                if (heldItem.getItem() instanceof portablejim.bbw.core.items.ItemPatternWand) {
                    portablejim.bbw.core.items.ItemPatternWand itemPatternWand = (portablejim.bbw.core.items.ItemPatternWand) heldItem
                            .getItem();

                    int oldScale = itemPatternWand.getPatternScale(heldItem);

                    // Send packet to server
                    BetterBuildersWandsMod.instance.networkWrapper.sendToServer(
                            new portablejim.bbw.network.PacketPatternWandUpdate(
                                    portablejim.bbw.network.PacketPatternWandUpdate.ACTION_SCALE_UP));

                    // Update client-side for immediate feedback
                    itemPatternWand.adjustScale(heldItem, player, 1);

                    int newScale = itemPatternWand.getPatternScale(heldItem);
                    if (newScale != oldScale) {
                        player.addChatMessage(
                                new net.minecraft.util.ChatComponentText("§bPattern Scale: §f×" + newScale));
                    }
                }
            }

            if (currentScaleDown && !isPressedScaleDown) {
                if (heldItem.getItem() instanceof portablejim.bbw.core.items.ItemPatternWand) {
                    portablejim.bbw.core.items.ItemPatternWand itemPatternWand = (portablejim.bbw.core.items.ItemPatternWand) heldItem
                            .getItem();

                    int oldScale = itemPatternWand.getPatternScale(heldItem);

                    // Send packet to server
                    BetterBuildersWandsMod.instance.networkWrapper.sendToServer(
                            new portablejim.bbw.network.PacketPatternWandUpdate(
                                    portablejim.bbw.network.PacketPatternWandUpdate.ACTION_SCALE_DOWN));

                    // Update client-side for immediate feedback
                    itemPatternWand.adjustScale(heldItem, player, -1);

                    int newScale = itemPatternWand.getPatternScale(heldItem);
                    if (newScale != oldScale) {
                        player.addChatMessage(
                                new net.minecraft.util.ChatComponentText("§bPattern Scale: §f×" + newScale));
                    }
                }
            }

            isPressedScaleUp = currentScaleUp;
            isPressedScaleDown = currentScaleDown;

            // Noise mode cycling
            boolean currentNoiseMode = keyBindingNoiseMode.isPressed();

            if (currentNoiseMode && !isPressedNoiseMode) {
                if (heldItem.getItem() instanceof portablejim.bbw.core.items.ItemPatternWand) {
                    portablejim.bbw.core.items.ItemPatternWand itemPatternWand = (portablejim.bbw.core.items.ItemPatternWand) heldItem
                            .getItem();

                    // Send packet to server
                    BetterBuildersWandsMod.instance.networkWrapper.sendToServer(
                            new portablejim.bbw.network.PacketPatternWandUpdate(
                                    portablejim.bbw.network.PacketPatternWandUpdate.ACTION_NOISE_MODE));

                    // Update client-side for immediate feedback
                    itemPatternWand.cycleNoiseMode(heldItem);

                    portablejim.bbw.basics.EnumNoiseMode newMode = itemPatternWand.getNoiseMode(heldItem);
                    player.addChatMessage(new net.minecraft.util.ChatComponentText("§bNoise Mode: §f" + newMode.name));
                }
            }

            isPressedNoiseMode = currentNoiseMode;
        } else {
            // Reset state when not holding pattern wand
            isPressedPatternNext = false;
            isPressedPatternPrev = false;
            isPressedScaleUp = false;
            isPressedScaleDown = false;
            isPressedNoiseMode = false;
        }
    }
}
