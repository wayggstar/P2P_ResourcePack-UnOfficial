package dev.p2p.resourcepack;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class InstantP2PMixinPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        return InstantP2PCompatibility.clientPackage().filter(prefix -> target.startsWith(prefix + "."))
                .map(prefix -> {
                    if (mixin.endsWith(".RoomVisibilityMixin")) return !InstantP2PCompatibility.usesSharedRoomCore();
                    return mixin.endsWith(".CustomRoomScreenMixin") || InstantP2PCompatibility.usesSharedRoomCore();
                }).orElse(false);
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public List<String> getMixins() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> other) {}
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
