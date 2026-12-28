package com.blaublue1303.bigcreateautocrafter.mixinplugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Makes sure a Create update can never stop the game from starting because of this mod.
 *
 * <p>All injections are optional ({@code defaultRequire: 0}). After the target classes are loaded,
 * {@link #verifyAll} checks that every injector really found its place in Create's code. If one did not, the mixin
 * is listed in {@link #INACTIVE}, a warning names it, and the features that depend on it switch back to Create's own
 * behaviour (see {@link #largeOrdersAvailable()} and {@link #gaugeAvailable()}), so nothing is crafted wrongly.
 */
public final class BcacMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigcreateautocrafter");
    private static final String PREFIX = "bcac$";

    /** Server side: Create classes changed by this mod. Loaded (not initialised) by {@link #verifyAll}. */
    public static final List<String> SERVER_TARGETS = List.of(
            "com.simibubi.create.impl.unpacking.CrafterUnpackingHandler",
            "com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper",
            "com.simibubi.create.content.logistics.packager.PackagerBlockEntity",
            "com.simibubi.create.content.logistics.packagerLink.LogisticsManager");
    /** Client side screens changed by this mod. */
    public static final List<String> CLIENT_TARGETS = List.of(
            "com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen",
            "com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen");

    /** Mixins whose injections did not all find their target. */
    public static final Set<String> INACTIVE = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private record Applied(String mixin, String target, ClassNode node, Set<String> handlers) {}

    private static final List<Applied> APPLIED = new ArrayList<>();

    /** Big Stock Keeper orders need the pattern (client), the packing (server) and the start check (server). */
    public static boolean largeOrdersAvailable() {
        return !INACTIVE.contains("StockKeeperRequestScreenMixin") && serverOrdersAvailable();
    }

    /** Factory Gauge support needs its screen changes and the same server parts. */
    public static boolean gaugeAvailable() {
        return !INACTIVE.contains("FactoryPanelScreenMixin") && serverOrdersAvailable();
    }

    private static boolean serverOrdersAvailable() {
        return !INACTIVE.contains("CrafterUnpackingHandlerMixin") && !INACTIVE.contains("PackageRepackageHelperMixin");
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        try {
            Set<String> handlers = new HashSet<>();
            for (MethodNode m : mixinInfo.getClassNode(0).methods) {
                if (m.name.startsWith(PREFIX) && isInjector(m)) {
                    handlers.add(m.name);
                }
            }
            if (!handlers.isEmpty()) {
                synchronized (APPLIED) {
                    APPLIED.add(new Applied(simpleName(mixinClassName), targetClassName, targetClass, handlers));
                }
            }
        } catch (RuntimeException e) {
            LOGGER.debug("Could not inspect {}", mixinClassName, e);
        }
    }

    /**
     * Checks that every injector found its place. MixinExtras injectors (WrapOperation) are applied after
     * {@link #postApply}, so this runs later, when the target classes are fully transformed.
     */
    public static void verifyAll(Iterable<String> targetsToLoad) {
        for (String target : targetsToLoad) {
            try {
                Class.forName(target, false, BcacMixinPlugin.class.getClassLoader());
            } catch (Throwable t) {
                LOGGER.debug("Could not load {}", target, t);
            }
        }
        List<Applied> applied;
        synchronized (APPLIED) {
            applied = List.copyOf(APPLIED);
            APPLIED.clear();
        }
        for (Applied a : applied) {
            Set<String> missing = new HashSet<>(a.handlers());
            for (MethodNode m : a.node().methods) {
                for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode call && call.owner.equals(a.node().name)) {
                        missing.removeIf(call.name::endsWith);
                    }
                }
            }
            if (!missing.isEmpty()) {
                INACTIVE.add(a.mixin());
                LOGGER.warn("Big Create Auto Crafter: {} did not find its place in {} ({}). This Create version changed that code. "
                        + "The features that need it use Create's own behaviour instead; the game keeps running normally.",
                        a.mixin(), a.target(), missing);
            } else {
                LOGGER.info("Big Create Auto Crafter: {} active", a.mixin());
            }
        }
    }

    private static boolean isInjector(MethodNode m) {
        for (List<AnnotationNode> list : List.of(
                m.visibleAnnotations == null ? List.<AnnotationNode>of() : m.visibleAnnotations,
                m.invisibleAnnotations == null ? List.<AnnotationNode>of() : m.invisibleAnnotations)) {
            for (AnnotationNode a : list) {
                if (a.desc.contains("/injection/") || a.desc.contains("/injector/")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }
}
