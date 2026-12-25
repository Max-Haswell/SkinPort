package lain.mods.skinport.init.forge;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent.ClientDisconnectionFromServerEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import lain.mods.skinport.impl.forge.SkinCustomization;
import lain.mods.skinport.impl.forge.SkinPortGuiCustomizeSkin;
import lain.mods.skinport.impl.forge.SkinPortModelHumanoidHead;
import lain.mods.skinport.impl.forge.SkinPortRenderPlayer;
import lain.mods.skinport.impl.forge.SpecialModel;
import lain.mods.skinport.impl.forge.SpecialRenderer;
import lain.mods.skins.api.SkinProviderAPI;
import lain.mods.skins.api.interfaces.ISkin;
import lain.mods.skins.impl.PlayerProfile;
import lain.mods.skins.impl.forge.CustomSkinTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelSkeletonHead;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySkullRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy
{

    private static final Map<String, Render> renderers = new HashMap<>();
    private static final Map<ByteBuffer, CustomSkinTexture> textures = new WeakHashMap<>();
    private static final SkinPortModelHumanoidHead modelHumanoidHead = new SkinPortModelHumanoidHead();

    // The skin cache of SkinProviderAPI expires 15 seconds after its last access, so touching it once a second keeps it warm.
    private static final int PREFETCH_INTERVAL_TICKS = 20;
    private static int _clientTicks;

    public static ResourceLocation bindTexture(GameProfile profile)
    {
        if (profile != null)
        {
            ISkin skin = SkinProviderAPI.SKIN.getSkin(PlayerProfile.wrapGameProfile(profile));
            if (skin != null && skin.isDataReady())
                return ClientProxy.getOrCreateTexture(skin.getData(), skin).getLocation();
        }
        return null;
    }

    public static ResourceLocation generateRandomLocation()
    {
        return new ResourceLocation("skinport", String.format("textures/generated/%s", UUID.randomUUID().toString()));
    }

    public static ModelSkeletonHead getHumanoidHead(ResourceLocation location)
    {
        ITextureObject texture = FMLClientHandler.instance().getClient().getTextureManager().getTexture(location);
        if (texture instanceof CustomSkinTexture)
            return modelHumanoidHead;
        return null;
    }

    public static ResourceLocation getLocationCape(AbstractClientPlayer player)
    {
        ISkin skin = SkinProviderAPI.CAPE.getSkin(PlayerProfile.wrapGameProfile(player.getGameProfile()));
        if (skin != null && skin.isDataReady())
            return ClientProxy.getOrCreateTexture(skin.getData(), skin).getLocation();
        return null;
    }

    public static ResourceLocation getLocationSkin(AbstractClientPlayer player)
    {
        ISkin skin = SkinProviderAPI.SKIN.getSkin(PlayerProfile.wrapGameProfile(player.getGameProfile()));
        if (skin != null && skin.isDataReady())
            return ClientProxy.getOrCreateTexture(skin.getData(), skin).getLocation();
        return null;
    }

    public static CustomSkinTexture getOrCreateTexture(ByteBuffer data, ISkin skin)
    {
        if (!textures.containsKey(data))
        {
            CustomSkinTexture texture = new CustomSkinTexture(generateRandomLocation(), data);
            FMLClientHandler.instance().getClient().getTextureManager().loadTexture(texture.getLocation(), texture);
            textures.put(data, texture);

            if (skin != null)
            {
                skin.setRemovalListener(s -> {
                    if (data == s.getData())
                    {
                        // addScheduledTask
                        FMLClientHandler.instance().getClient().func_152344_a(() -> {
                            FMLClientHandler.instance().getClient().getTextureManager().deleteTexture(texture.getLocation());
                            textures.remove(data);
                        });
                    }
                });
            }
        }
        return textures.get(data);
    }

    public static Render getPlayerRenderer(RenderManager manager, AbstractClientPlayer player, Render result)
    {
        if (renderers.isEmpty())
            setupRenderers(manager);
        result = renderers.getOrDefault(getSkinType(player), result);
        if (result instanceof SpecialRenderer)
            ((SpecialRenderer) result).onGetRenderer(manager, player);
        return result;
    }

    public static String getSkinType(AbstractClientPlayer player)
    {
        ISkin skin = SkinProviderAPI.SKIN.getSkin(PlayerProfile.wrapGameProfile(player.getGameProfile()));
        if (skin != null && skin.isDataReady())
            return skin.getSkinType();
        return "default";
    }

    public static boolean hasCape(AbstractClientPlayer player)
    {
        return player.getLocationCape() != null;
    }

    public static boolean hasSkin(AbstractClientPlayer player)
    {
        return player.getLocationSkin() != null;
    }

    public static int initHeight(ModelBiped model, int textureHeight)
    {
        if (model instanceof SpecialModel)
            return ((SpecialModel) model).initHeight();
        return textureHeight;
    }

    public static int initWidth(ModelBiped model, int textureWidth)
    {
        if (model instanceof SpecialModel)
            return ((SpecialModel) model).initWidth();
        return textureWidth;
    }

    @SideOnly(Side.CLIENT)
    public static void onButtonAction(GuiOptions gui, GuiButton button)
    {
        if (!button.enabled || button.id != 110)
            return;
        gui.mc.gameSettings.saveOptions();
        gui.mc.displayGuiScreen(new SkinPortGuiCustomizeSkin(gui));
    }

    public static void setupButton(GuiOptions gui, List<GuiButton> buttonList)
    {
        buttonList.add(new GuiButton(110, gui.width / 2 - 155, gui.height / 6 + 48 - 6, 150, 20, I18n.format("options.skinCustomisation")));
    }

    public static void setupRenderers(RenderManager manager)
    {
        Render main = createCompatRenderer("moreplayermodels", "SkinPortRenderPlayer_MPM", manager, false);
        Render slim = createCompatRenderer("moreplayermodels", "SkinPortRenderPlayer_MPM", manager, true);
        if (main == null || slim == null)
        {
            main = createCompatRenderer("RenderPlayerAPI", "SkinPortRenderPlayer_RPA", manager, false);
            slim = createCompatRenderer("RenderPlayerAPI", "SkinPortRenderPlayer_RPA", manager, true);
        }
        if (main == null || slim == null)
        {
            main = new SkinPortRenderPlayer(manager, false);
            slim = new SkinPortRenderPlayer(manager, true);
        }
        renderers.put("default", main);
        renderers.put("slim", slim);
    }

    /**
     * Creates a compatibility renderer for an optional mod. The compat classes are loaded by name so that
     * this class does not need them at compile time; they are only present when the optional jars were
     * available to the build (see build.gradle). Returns null when the mod is missing or the class cannot be used.
     */
    private static Render createCompatRenderer(String modId, String className, RenderManager manager, boolean smallArms)
    {
        if (!Loader.isModLoaded(modId))
            return null;
        try
        {
            Class<?> clazz = Class.forName("lain.mods.skinport.impl.forge.compat." + className);
            return (Render) clazz.getConstructor(RenderManager.class, boolean.class).newInstance(manager, smallArms);
        }
        catch (Throwable t)
        {
            FMLLog.warning("SkinPort: compatibility renderer %s unavailable (%s), using default renderer", className, t);
            return null;
        }
    }

    @SubscribeEvent
    public void handleClientTicks(TickEvent.ClientTickEvent event)
    {
        if (event.phase == TickEvent.Phase.START && ++_clientTicks % PREFETCH_INTERVAL_TICKS == 0)
        {
            World world = Minecraft.getMinecraft().theWorld;
            if (world != null)
            {
                for (Object obj : world.playerEntities)
                {
                    EntityPlayer player = (EntityPlayer) obj;
                    SkinProviderAPI.SKIN.getSkin(PlayerProfile.wrapGameProfile(player.getGameProfile()));
                    SkinProviderAPI.CAPE.getSkin(PlayerProfile.wrapGameProfile(player.getGameProfile()));
                }
                TileEntitySpecialRenderer skullRenderer = TileEntityRendererDispatcher.instance.getSpecialRendererByClass(TileEntitySkull.class);
                if (skullRenderer == null || skullRenderer.getClass() != TileEntitySkullRenderer.class) // Aggressively restore vanilla TileEntitySkullRenderer
                    ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySkull.class, new TileEntitySkullRenderer());
            }
        }
    }

    @SubscribeEvent
    public void handleEvent(ClientDisconnectionFromServerEvent event)
    {
        SkinCustomization.Flags.clear(Side.CLIENT);
    }

}
