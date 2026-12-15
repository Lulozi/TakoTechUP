package moe.takochan.takotech.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import net.minecraftforge.client.MinecraftForgeClient;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import gregtech.common.render.items.ToolboxRenderer;
import moe.takochan.takotech.client.settings.GameSettings;
import moe.takochan.takotech.common.CommonProxy;
import moe.takochan.takotech.common.loader.ItemLoader;
import moe.takochan.takotech.config.OreCellStyle;
import moe.takochan.takotech.config.TakoTechConfig;

public class ClientProxy extends CommonProxy {

    // Override CommonProxy methods here, if you want a different behaviour on the client (e.g. registering renders).
    // Don't forget to call the super methods as well.

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        // Modernity 资源包启动时把设置切到高版本材质风格。
        Minecraft mc = Minecraft.getMinecraft();
        for (String name : mc.gameSettings.resourcePacks) {
            if (name.toLowerCase(Locale.ROOT)
                .contains("modernity")) {
                TakoTechConfig.cellStyle = OreCellStyle.New;
                return;
            }
        }
        IResourcePack pack = mc.getResourcePackRepository()
            .func_148530_e();
        if (pack != null && pack.getPackName()
            .toLowerCase(Locale.ROOT)
            .contains("modernity")) {
            TakoTechConfig.cellStyle = OreCellStyle.New;
        }
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        MinecraftForgeClient.registerItemRenderer(ItemLoader.ITEM_TOOLBOX_PLUS, new ToolboxRenderer());

        // 创建游戏设置实例并注册按键绑定
        GameSettings gameSettings = new GameSettings();
        gameSettings.register();
    }
}
