package lain.mods.skinport.init.forge;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.net.URL;
import java.nio.file.Paths;
import java.util.UUID;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import lain.mods.skinport.impl.forge.SkinCustomization;
import lain.mods.skinport.impl.forge.network.NetworkManager;
import lain.mods.skinport.impl.forge.network.packet.PacketGet0;
import lain.mods.skinport.impl.forge.network.packet.PacketGet1;
import lain.mods.skinport.impl.forge.network.packet.PacketPut0;
import lain.mods.skinport.impl.forge.network.packet.PacketPut1;
import lain.mods.skins.api.SkinProviderAPI;
import lain.mods.skins.api.interfaces.IPlayerProfile;
import lain.mods.skins.api.interfaces.ISkin;
import lain.mods.skins.api.interfaces.ISkinProvider;
import lain.mods.skins.impl.LegacyConversion;
import lain.mods.skins.impl.SkinData;
import lain.mods.skins.providers.CrafatarCapeProvider;
import lain.mods.skins.providers.CrafatarSkinProvider;
import lain.mods.skins.providers.CustomServerCapeProvider;
import lain.mods.skins.providers.CustomServerCapeProvider2;
import lain.mods.skins.providers.CustomServerSkinProvider;
import lain.mods.skins.providers.CustomServerSkinProvider2;
import lain.mods.skins.providers.MojangCapeProvider;
import lain.mods.skins.providers.MojangSkinProvider;
import lain.mods.skins.providers.UserManagedCapeProvider;
import lain.mods.skins.providers.UserManagedSkinProvider;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

@Mod(modid = "skinport", version = "1.7.10-v6", useMetadata = true)
public class ForgeSkinPort
{

    private static class DefaultSkinProvider implements ISkinProvider
    {

        // Decoded on first use, so the two PNGs are not read during startup.
        private boolean _loaded;
        ISkin DefaultSteve;
        ISkin DefaultAlex;

        private synchronized void ensureLoaded()
        {
            if (_loaded)
                return;
            _loaded = true;
            try
            {
                byte[] data;
                ((SkinData) (DefaultSteve = new SkinData())).put(data = IOUtils.toByteArray(resource("/DefaultSteve.png")), SkinData.judgeSkinType(data));
                ((SkinData) (DefaultAlex = new SkinData())).put(data = IOUtils.toByteArray(resource("/DefaultAlex.png")), SkinData.judgeSkinType(data));
            }
            catch (IOException e)
            {
                DefaultSteve = null;
                DefaultAlex = null;
            }
        }

        private static URL resource(String name) throws IOException
        {
            URL url = DefaultSkinProvider.class.getResource(name);
            if (url == null)
                throw new FileNotFoundException(name);
            return url;
        }

        @Override
        public ISkin getSkin(IPlayerProfile profile)
        {
            ensureLoaded();
            UUID uuid;
            if ((uuid = profile.getPlayerID()) != null && (uuid.hashCode() & 0x1) == 1)
                return DefaultAlex;
            return DefaultSteve;
        }

    }

    @SidedProxy(clientSide = "lain.mods.skinport.init.forge.ClientProxy", serverSide = "lain.mods.skinport.init.forge.CommonProxy")
    public static CommonProxy proxy = new CommonProxy();
    public static NetworkManager network = new NetworkManager("skinport");

    public static void loadOptions()
    {
        try
        {
            for (String line : FileUtils.readLines(Paths.get(".", "options_skinport.txt").toFile(), StandardCharsets.UTF_8))
            {
                String[] as = line.split(":", 2);
                if (as.length != 2 || as[0].startsWith("#"))
                    continue;
                if ("clientFlags".equals(as[0]))
                    SkinCustomization.ClientFlags = Integer.parseInt(as[1]);
            }
        }
        catch (FileNotFoundException | NumberFormatException e)
        {
            saveOptions();
        }
        catch (IOException e)
        {
            System.err.println(String.format("Error loading options: %s", e.getMessage()));
        }
    }

    public static void saveOptions()
    {
        try
        {
            FileUtils.write(Paths.get(".", "options_skinport.txt").toFile(), String.format("clientFlags:%d", SkinCustomization.ClientFlags), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            System.err.println(String.format("Error saving options: %s", e.getMessage()));
        }
    }

    @Mod.EventHandler
    public void init(FMLPreInitializationEvent event)
    {
        long started = System.nanoTime();
        if (event.getSide().isClient())
        {
            loadOptions();

            Configuration config = new Configuration(event.getSuggestedConfigurationFile());
            boolean useMojang = config.getBoolean("useMojang", "client", true, "");
            boolean useCrafatar = config.getBoolean("useCrafatar", "client", true, "");
            boolean useCustomServer = config.getBoolean("useCustomServer", "client", false, "");
            String hostCustomServer = config.getString("hostCustomServer", "client", "", "/skins/(uuid|username) and /capes/(uuid|username) will be queried for respective resources");
            boolean useCustomServer2 = config.getBoolean("useCustomServer2", "client", false, "");
            String hostCustomServer2Skin = config.getString("hostCustomServer2Skin", "client", "", "%name% will be replaced by username, %uuid% will be replaced by uuid, %auto% will be replaced by username or uuid accordingly");
            String hostCustomServer2Cape = config.getString("hostCustomServer2Cape", "client", "", "%name% will be replaced by username, %uuid% will be replaced by uuid, %auto% will be replaced by username or uuid accordingly");
            if (config.hasChanged())
                config.save();

            SkinProviderAPI.SKIN.clearProviders();
            SkinProviderAPI.SKIN.registerProvider(new UserManagedSkinProvider(Paths.get(".", "cachedImages")).withFilter(LegacyConversion.createFilter()));
            if (useCustomServer && !hostCustomServer.isEmpty())
                SkinProviderAPI.SKIN.registerProvider(new CustomServerSkinProvider().setHost(hostCustomServer).withFilter(LegacyConversion.createFilter()));
            if (useCustomServer2 && !hostCustomServer2Skin.isEmpty())
                SkinProviderAPI.SKIN.registerProvider(new CustomServerSkinProvider2().setHost(hostCustomServer2Skin).withFilter(LegacyConversion.createFilter()));
            if (useMojang)
                SkinProviderAPI.SKIN.registerProvider(new MojangSkinProvider().withFilter(LegacyConversion.createFilter()));
            if (useCrafatar)
                SkinProviderAPI.SKIN.registerProvider(new CrafatarSkinProvider().withFilter(LegacyConversion.createFilter()));
            SkinProviderAPI.SKIN.registerProvider(new DefaultSkinProvider());

            SkinProviderAPI.CAPE.clearProviders();
            SkinProviderAPI.CAPE.registerProvider(new UserManagedCapeProvider(Paths.get(".", "cachedImages")));
            if (useCustomServer && !hostCustomServer.isEmpty())
                SkinProviderAPI.CAPE.registerProvider(new CustomServerCapeProvider().setHost(hostCustomServer));
            if (useCustomServer2 && !hostCustomServer2Cape.isEmpty())
                SkinProviderAPI.CAPE.registerProvider(new CustomServerCapeProvider2().setHost(hostCustomServer2Cape));
            if (useMojang)
                SkinProviderAPI.CAPE.registerProvider(new MojangCapeProvider());
            if (useCrafatar)
                SkinProviderAPI.CAPE.registerProvider(new CrafatarCapeProvider());
        }

        network.registerPacket(1, PacketGet0.class);
        network.registerPacket(2, PacketPut0.class);
        network.registerPacket(3, PacketGet1.class);
        network.registerPacket(4, PacketPut1.class);

        MinecraftForge.EVENT_BUS.register(proxy);
        FMLCommonHandler.instance().bus().register(proxy);

        if (Boolean.getBoolean("skinport.timing"))
            System.out.println(String.format("[SkinPort] preInit finished in %d ms", (System.nanoTime() - started) / 1000000L));
    }

}
