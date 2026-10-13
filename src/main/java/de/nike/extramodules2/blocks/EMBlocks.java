package de.nike.extramodules2.blocks;

import com.brandon3055.brandonscore.api.TechLevel;
import com.brandon3055.draconicevolution.blocks.energynet.EnergyCrystal;
import com.brandon3055.draconicevolution.init.DEContent;
import de.nike.extramodules2.ExtraModules2;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class EMBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ExtraModules2.MODID);

    public static void init(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
