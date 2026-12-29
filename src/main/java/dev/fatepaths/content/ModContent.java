package dev.fatepaths.content;

import dev.fatepaths.FatePaths;
import dev.fatepaths.core.RpgData;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModContent {
    private ModContent() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FatePaths.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FatePaths.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, FatePaths.ID);

    public static final Supplier<AttachmentType<RpgData>> RPG_DATA = ATTACHMENTS.register("rpg",
            () -> AttachmentType.serializable(() -> new RpgData()).copyOnDeath().build());

    public static final Supplier<Item> SOUL_SHARD = ITEMS.register("soul_shard",
            () -> new Item(new Item.Properties()));
    public static final Supplier<Item> MANA_ELIXIR = ITEMS.register("mana_elixir",
            () -> new RpgItem(RpgItem.Kind.ELIXIR, new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> TOME_KNOWLEDGE = ITEMS.register("tome_knowledge",
            () -> new RpgItem(RpgItem.Kind.KNOWLEDGE, new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> TOME_REBIRTH = ITEMS.register("tome_rebirth",
            () -> new RpgItem(RpgItem.Kind.REBIRTH, new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> EMBER_STAFF = ITEMS.register("ember_staff",
            () -> new RpgItem(RpgItem.Kind.STAFF, new Item.Properties().durability(250)));
    public static final Supplier<Item> RUNE_BLADE = ITEMS.register("rune_blade",
            () -> new SwordItem(Tiers.DIAMOND, new Item.Properties()
                    .attributes(SwordItem.createAttributes(Tiers.DIAMOND, 5, -2.7f))));

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.fatepaths"))
                .icon(() -> new ItemStack(RUNE_BLADE.get()))
                .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get())))
                .build());
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
        ATTACHMENTS.register(bus);
    }
}
