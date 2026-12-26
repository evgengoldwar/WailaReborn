package wailareborn.client;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockStem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.INpc;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import wailareborn.Config;
import wailareborn.Errors;
import wailareborn.api.BlockContext;
import wailareborn.api.IBlockProvider;
import wailareborn.api.IEntityProvider;
import wailareborn.api.Tooltip;
import wailareborn.api.WailaRebornApi;
import wailareborn.client.render.Draw;
import wailareborn.client.render.IsolatedBlocks;
import wailareborn.network.RemoteData;
import wailareborn.network.RequestMessage;

/** Everything the overlay shows about one block or entity. Immutable, rebuilt every tick. */
final class Target {

    // Registry ownership is static. Names, picked stacks, models and harvestability can change each tick.
    private static final Map<Block, String> BLOCK_MODS = new IdentityHashMap<>();
    private static final Map<Class<?>, String> ENTITY_MODS = new IdentityHashMap<>();

    /** Equal for as long as the player looks at the same thing. */
    final String key;
    /** Equal for targets that look the same, such as two neighbouring blocks of dirt. */
    final String look;
    final String title;
    final String modName;
    final int accent;
    final Tooltip tooltip;
    /** Where to get server data from, null if there is none. */
    final RequestMessage request;

    /** Exactly one of these is set. */
    final IsolatedBlocks blocks;
    final Entity entity;

    final ItemStack stack;
    /** Icon of the tool for the block, may be null. */
    final ItemStack tool;
    final boolean harvestable;

    private Target(World world, EntityPlayer player, MovingObjectPosition hit) {
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        TileEntity tile = world.getTileEntity(x, y, z);

        tooltip = new Tooltip(Rows.kindOf(block));
        entity = null;
        blocks = new IsolatedBlocks(world, x, y, z);
        stack = pick(world, player, hit, block, meta);
        key = x + "," + y + "," + z + "," + Block.getIdFromBlock(block);
        title = blockName(block, stack);
        look = Block.getIdFromBlock(block) + "," + title;
        modName = BLOCK_MODS.computeIfAbsent(block, Target::blockMod);
        accent = blockAccent(block, meta, stack);
        request = tile == null ? null
            : RequestMessage.tile(x, y, z)
                .inDimension(player.dimension);

        boolean fluid = isFluid(block);
        tool = fluid || !Config.showHarvest ? null : HarvestTool.find(block, meta);
        harvestable = tool != null && canHarvest(block, player, meta);

        BlockContext context = new BlockContext(
            player,
            world,
            x,
            y,
            z,
            hit.sideHit,
            block,
            meta,
            tile,
            stack,
            request == null ? new NBTTagCompound() : RemoteData.get(request));
        for (IBlockProvider provider : WailaRebornApi.BLOCK_PROVIDERS) {
            try {
                name(provider);
                provider.append(context, tooltip);
            } catch (Exception | LinkageError e) {
                Errors.report(provider.getClass() + " for " + block.getUnlocalizedName(), e);
            }
        }
        showPartialData(context.serverData);
        if (Minecraft.getMinecraft().gameSettings.advancedItemTooltips) {
            tooltip.row("registry")
                .text(EnumChatFormatting.DARK_GRAY + Block.blockRegistry.getNameForObject(block) + ":" + meta);
        }
    }

    /** For providers of other mods that do not name their rows. Ours always do. */
    private void name(Object provider) {
        Class<?> type = provider.getClass();
        String id = "api:" + type.getName();
        tooltip.row(id);
        if (type.getName()
            .startsWith("wailareborn.")) return;
        Rows.learn(tooltip.getKind(), id, Rows.modOf(type), type.getSimpleName(), type.getSimpleName(), Rows.Mode.SHOW);
    }

    /**
     * Example for the settings. The rows of the tooltip are up to the caller.
     *
     * @param title null for the name of the block
     * @param icon  whether to draw the item, for blocks that cannot be drawn without a place in the world
     */
    private Target(Block block, int meta, ItemStack stack, String title, Rows.Kind kind, boolean icon) {
        tooltip = new Tooltip(kind);
        this.stack = stack;
        entity = null;
        blocks = icon ? new IsolatedBlocks(Blocks.air, 0) : new IsolatedBlocks(block, meta);
        this.title = title == null ? blockName(block, stack) : title;
        key = "example" + Block.getIdFromBlock(block) + this.title;
        look = key;
        modName = BLOCK_MODS.computeIfAbsent(block, Target::blockMod);
        accent = blockAccent(block, meta, stack);
        request = null;
        tool = isFluid(block) || !Config.showHarvest ? null : HarvestTool.find(block, meta);
        harvestable = true;
    }

    static Target example(Block block, int meta, ItemStack stack) {
        return new Target(block, meta, stack, null, Rows.kindOf(block), false);
    }

    /** @param title null for the name of the item */
    static Target exampleIcon(Block block, String title) {
        return exampleIcon(block, new ItemStack(block), title);
    }

    static Target exampleIcon(Block block, ItemStack stack, String title) {
        return new Target(block, 0, stack, title, Rows.Kind.BLOCK, true);
    }

    /** @param kind list that the rows of the tooltip are from */
    static Target example(Block block, int meta, String title, Rows.Kind kind) {
        return new Target(block, meta, null, title, kind, false);
    }

    static Target example(Entity entity) {
        return new Target(entity, null);
    }

    static Target example(Entity entity, String title) {
        return new Target(entity, title);
    }

    /** @param example title of an example without any rows, or null for a real entity */
    private Target(Entity entity, String example) {
        tooltip = new Tooltip(Rows.Kind.MOB);
        this.entity = entity;
        blocks = null;
        stack = null;
        tool = null;
        harvestable = false;
        key = "entity" + entity.getEntityId();
        title = example == null ? entityName(entity) : example;
        look = entity.getClass()
            .getName() + ","
            + title;
        modName = ENTITY_MODS.computeIfAbsent(entity.getClass(), Target::entityMod);
        accent = entityAccent(entity);
        request = example == null ? RequestMessage.entity(entity.getEntityId())
            .inDimension(entity.dimension) : null;
        if (example != null) return;
        NBTTagCompound data = RemoteData.get(request);
        for (IEntityProvider provider : WailaRebornApi.ENTITY_PROVIDERS) {
            try {
                name(provider);
                provider.append(entity, data, tooltip);
            } catch (Exception | LinkageError e) {
                Errors.report(provider.getClass() + " for " + entity.getClass(), e);
            }
        }
        showPartialData(data);
    }

    private void showPartialData(NBTTagCompound data) {
        if (data.getBoolean("wailaRebornPartial")) {
            tooltip.row("partialData")
                .text(EnumChatFormatting.GRAY + I18n.format("wailareborn.partialData"));
        }
    }

    boolean isWaitingForServer() {
        return request != null && RemoteData.serverHasMod && !RemoteData.has(request);
    }

    /** @return null if there is nothing to show */
    static Target of(MovingObjectPosition hit) {
        Minecraft mc = Minecraft.getMinecraft();
        if (hit == null) return null;
        if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            Entity entity = hit.entityHit;
            if (entity instanceof EntityDragonPart) {
                IEntityMultiPart whole = ((EntityDragonPart) entity).entityDragonObj;
                if (whole instanceof Entity) entity = (Entity) whole;
            }
            return new Target(entity, null);
        }
        if (hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || mc.theWorld.isAirBlock(hit.blockX, hit.blockY, hit.blockZ)) return null;
        return new Target(mc.theWorld, mc.thePlayer, hit);
    }

    private static boolean isFluid(Block block) {
        return Rows.kindOf(block) == Rows.Kind.FLUID;
    }

    private static boolean canHarvest(Block block, EntityPlayer player, int meta) {
        try {
            return ForgeHooks.canHarvestBlock(block, player, meta)
                && HarvestTool.allows(player.getCurrentEquippedItem(), block, meta);
        } catch (Exception | LinkageError e) {
            Errors.report("harvest check of " + block.getUnlocalizedName(), e);
            return false;
        }
    }

    private static ItemStack pick(World world, EntityPlayer player, MovingObjectPosition hit, Block block, int meta) {
        try {
            ItemStack picked = block.getPickBlock(hit, world, hit.blockX, hit.blockY, hit.blockZ, player);
            if (picked != null && picked.getItem() != null) return picked;
        } catch (Exception | LinkageError e) {
            Errors.report("item of " + block.getUnlocalizedName(), e);
        }
        Item item = Item.getItemFromBlock(block);
        return item == null ? null : new ItemStack(item, 1, block.damageDropped(meta));
    }

    private static String blockName(Block block, ItemStack stack) {
        // Their item is the seed, which has a different name than the plant.
        if (block instanceof BlockCrops || block instanceof BlockStem) {
            String key = block.getUnlocalizedName() + ".name";
            if (StatCollector.canTranslate(key)) return StatCollector.translateToLocal(key);
        }
        if (stack != null && !isFluid(block)) {
            try {
                String name = stack.getDisplayName();
                if (name != null && !name.isEmpty()) return name;
            } catch (Exception e) {
                Errors.report("name of " + block.getUnlocalizedName(), e);
            }
        }
        return block.getLocalizedName();
    }

    private static String blockMod(Block block) {
        GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(block);
        if (id == null || "minecraft".equals(id.modId)) return "Minecraft";
        ModContainer mod = Loader.instance()
            .getIndexedModList()
            .get(id.modId);
        return mod == null ? id.modId : mod.getName();
    }

    private static int blockAccent(Block block, int meta, ItemStack stack) {
        try {
            if (stack != null) {
                EnumRarity rarity = stack.getRarity();
                if (rarity == EnumRarity.uncommon) return 0xFFE65C;
                if (rarity == EnumRarity.rare) return 0x5CE6FF;
                if (rarity == EnumRarity.epic) return 0xE66BFF;
            }
            return Draw.brighten(block.getMapColor(meta).colorValue);
        } catch (Exception e) {
            return 0x9AA0B0;
        }
    }

    private static String entityName(Entity entity) {
        if (entity instanceof EntityItemFrame) return I18n.format("item.frame.name");
        if (entity instanceof EntityMinecart && !((EntityMinecart) entity).hasCustomInventoryName()) {
            ItemStack cart = ((EntityMinecart) entity).getCartItem();
            if (cart != null) return cart.getDisplayName();
        }
        String name = entity.getCommandSenderName();
        // Entities without a translation are called "entity.Something.name".
        if (name.startsWith("entity.") && name.endsWith(".name")) {
            name = name.substring(7, name.length() - 5);
            String translated = I18n.format("wailareborn.entity." + name);
            if (!translated.startsWith("wailareborn.")) return translated;
            name = name.substring(name.lastIndexOf('.') + 1);
        }
        return name;
    }

    private static String entityMod(Class<?> type) {
        EntityRegistry.EntityRegistration registration = EntityRegistry.instance()
            .lookupModSpawn(type.asSubclass(Entity.class), false);
        return registration == null ? "Minecraft"
            : registration.getContainer()
                .getName();
    }

    private static int entityAccent(Entity entity) {
        if (entity instanceof IBossDisplayData) return 0xC86BFF;
        if (entity instanceof EntityPlayer) return 0x5CB8FF;
        if (entity instanceof IMob) return 0xFF5F5F;
        if (entity instanceof INpc) return 0xFFC857;
        if (entity instanceof EntityLivingBase) return 0x6BE07A;
        return 0x9AA0B0;
    }
}
