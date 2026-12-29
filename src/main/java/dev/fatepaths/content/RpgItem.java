package dev.fatepaths.content;

import dev.fatepaths.core.Abilities;
import dev.fatepaths.core.Progression;
import dev.fatepaths.core.RpgData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class RpgItem extends Item {
    public enum Kind { ELIXIR, KNOWLEDGE, REBIRTH, STAFF }

    private final Kind kind;

    public RpgItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(stack);
        RpgData d = Progression.get(p);
        switch (kind) {
            case ELIXIR -> {
                if (d.mana >= d.maxMana()) return InteractionResultHolder.fail(stack);
                d.mana = Math.min(d.maxMana(), d.mana + 60);
                stack.consume(1, p);
            }
            case KNOWLEDGE -> {
                Progression.addXp(p, 100);
                stack.consume(1, p);
            }
            case REBIRTH -> {
                Progression.reset(p);
                stack.consume(1, p);
            }
            case STAFF -> {
                if (d.mana < 12) return InteractionResultHolder.fail(stack);
                d.mana -= 12;
                Abilities.fireBolt(p, 5f * d.power());
                p.getCooldowns().addCooldown(this, 20);
                stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
            }
        }
        Progression.sync(p);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
