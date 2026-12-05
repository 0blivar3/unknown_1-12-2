package com.unknown.mod;

import com.unknown.mod.ModConfig;
import com.unknown.mod.entity.EntityMaskedGirl;
import com.unknown.mod.entity.EntityRelic;
import com.unknown.mod.entity.EntityWatcher;
import com.unknown.mod.events.AnomalyEventHandler;
import com.unknown.mod.events.MaskedGirlEventHandler;
import com.unknown.mod.events.MaskedGirlAtmosphereHandler;
import com.unknown.mod.events.WatcherEventHandler;
import com.unknown.mod.events.WorldDeletionHandler;
import com.unknown.mod.events.RelicEventHandler;
import com.unknown.mod.events.RelicChatHandler;
import com.unknown.mod.events.RelicWorldEventHandler;
import com.unknown.mod.proxy.CommonProxy;

import net.minecraft.util.ResourceLocation;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;

import org.apache.logging.log4j.Logger;

@Mod(
        modid = UnknownMod.MODID,
        name = UnknownMod.NAME,
        version = UnknownMod.VERSION,
        guiFactory = "com.unknown.mod.client.gui.UnknownGuiFactory"
)
public class UnknownMod {

    public static final String MODID = "unknown";
    public static final String NAME = "UNKNOWN";
    public static final String VERSION = "1.2";

    @Mod.Instance(MODID)
    public static UnknownMod INSTANCE;

    @SidedProxy(
            clientSide = "com.unknown.mod.proxy.ClientProxy",
            serverSide = "com.unknown.mod.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    public static Logger logger;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        ModConfig.load(event.getSuggestedConfigurationFile());
        FMLCommonHandler.instance().bus().register(this);

        EntityRegistry.registerModEntity(
                new ResourceLocation(MODID, "watcher"),
                EntityWatcher.class,
                "Watcher",
                1,
                this,
                192,
                1,
                true
        );

        EntityRegistry.registerModEntity(
                new ResourceLocation(MODID, "relic"),
                EntityRelic.class,
                "Relic",
                3,
                this,
                192,
                1,
                false
        );

        EntityRegistry.registerModEntity(
                new ResourceLocation(MODID, "masked_girl"),
                EntityMaskedGirl.class,
                "MaskedGirl",
                2,
                this,
                128,
                1,
                false
        );

        proxy.registerRenderers();

        MinecraftForge.EVENT_BUS.register(new AnomalyEventHandler());
        MinecraftForge.EVENT_BUS.register(new WatcherEventHandler());
        MinecraftForge.EVENT_BUS.register(new MaskedGirlEventHandler());
        MinecraftForge.EVENT_BUS.register(new MaskedGirlAtmosphereHandler());
        MinecraftForge.EVENT_BUS.register(new RelicEventHandler());
        MinecraftForge.EVENT_BUS.register(new RelicChatHandler());
        MinecraftForge.EVENT_BUS.register(new RelicWorldEventHandler());

        logger.info("UNKNOWN is awakening...");
    }

    /**
     * GuiConfig posts this event after committing edited properties.
     * Persist the Configuration and refresh runtime flags without reloading
     * the file first (which could discard unsaved GUI values).
     */
    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (MODID.equals(event.getModID())) {
            ModConfig.saveAndSync();
        }
    }

    @EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        WorldDeletionHandler.deletePendingWorld();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        logger.info("Something is watching you.");
    }
}
