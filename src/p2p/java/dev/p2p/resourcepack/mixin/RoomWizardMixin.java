package dev.p2p.resourcepack.mixin;

import dev.p2p.resourcepack.ResourcePackScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "kfc.udp.g6.client.gui.room.RoomWizardScreen",
        "kfc.udp.g7.client.gui.room.RoomWizardScreen",
        "kfc.udp.g8.client.gui.room.RoomWizardScreen",
        "kfc.udp.n10.client.gui.room.RoomWizardScreen"
}, remap = false)
abstract class RoomWizardMixin extends Screen {
    protected RoomWizardMixin(Component title) {
        super(title);
    }

    @Inject(method = "init()V", at = @At("TAIL"))
    private void p2pResourcePack$settings(CallbackInfo ci) {
        addRenderableWidget(Button.builder(Component.translatable("p2p_resourcepack.open"), button ->
                minecraft.setScreenAndShow(new ResourcePackScreen(this, p2pResourcePack$publicRoom())))
                .bounds(4, 3, 108, 18).build());
    }

    @Unique
    private boolean p2pResourcePack$publicRoom() {
        try {
            var formField = getClass().getDeclaredField("form");
            formField.setAccessible(true);
            Object form = formField.get(this);
            return form.getClass().getField("publicRoom").getBoolean(form);
        } catch (ReflectiveOperationException | RuntimeException error) {
            return true;
        }
    }
}
