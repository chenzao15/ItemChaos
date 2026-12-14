package com.dafeiyu.itemchaos.neoforge;

import com.dafeiyu.itemchaos.ItemChaos;
import java.nio.file.Path;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(ItemChaos.MOD_ID)
public class ItemChaosNeoForge {
    public ItemChaosNeoForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            // The game directory is the process working directory in both the
            // launcher and the dev run, so a relative config path resolves the
            // same way FMLPaths.CONFIGDIR would.
            ItemChaos.init(Path.of("config"));
            ItemChaosNeoForgeClient.register();
        }
    }
}
