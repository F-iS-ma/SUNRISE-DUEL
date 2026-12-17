package dev.sunrise.duel;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@Mod("sunrise_duel")
public final class SunriseDuel implements Arena.Players {
    private static final System.Logger LOG = System.getLogger("sunrise_duel");
    private static SunriseDuel current;
    private MinecraftServer server;
    private Arena arena;
    private Rules rules = Rules.DEFAULT;

    public SunriseDuel() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void reload() throws IOException {
        Path file = FMLPaths.CONFIGDIR.get().resolve("sunrise_duel.properties");
        Rules next = Rules.read(file);
        rules = next;
        if (arena != null) arena.configure(next);
    }

    @SubscribeEvent
    public void start(ServerStartingEvent event) {
        server = event.getServer();
        rules = Rules.DEFAULT;
        try {
            reload();
        } catch (IOException | IllegalArgumentException ex) {
            LOG.log(System.Logger.Level.WARNING, "설정 오류로 기본값 사용", ex);
        }
        arena = new Arena(this, rules);
        current = this;
    }

    @SubscribeEvent
    public void stop(ServerStoppingEvent event) {
        current = null;
        arena = null;
        server = null;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer() == server) arena.advance();
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (arena != null && event.getEntity() instanceof ServerPlayer player)
            arena.stop(player.getUUID(), "접속 종료");
    }

    @SubscribeEvent
    public void moved(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (arena != null && event.getEntity() instanceof ServerPlayer player)
            arena.stop(player.getUUID(), "차원 이동");
    }

    public static void confirmedDeath(ServerPlayer player) {
        if (current != null) current.arena.died(player.getUUID());
    }

    // Bound owner traversal so cyclic ownership from other mods cannot stall a tick.
    private static UUID owner(Entity origin) {
        for (int i = 0; i < 8 && origin != null; i++) {
            if (origin instanceof Player player) return player.getUUID();
            if (origin instanceof Projectile projectile) origin = projectile.getOwner();
            else if (origin instanceof OwnableEntity pet) {
                Entity resolved = pet.getOwner();
                if (resolved == null) return pet.getOwnerUUID();
                origin = resolved;
            } else if (origin instanceof AreaEffectCloud cloud) origin = cloud.getOwner();
            else if (origin instanceof PrimedTnt tnt) origin = tnt.getOwner();
            else if (origin instanceof EvokerFangs fangs) origin = fangs.getOwner();
            else break;
        }
        return null;
    }

    public static boolean blocked(Entity source, Entity target) {
        if (!(target instanceof ServerPlayer player)) return false;
        UUID attacker = owner(source);
        return attacker != null && !attacker.equals(player.getUUID())
                && (current == null || current.arena.blocks(attacker, player.getUUID()));
    }

    private static boolean blockedDamage(DamageSource source, Entity target) {
        if (!(target instanceof ServerPlayer)) return false;
        return blocked(source.getEntity(), target) || blocked(source.getDirectEntity(), target);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void melee(AttackEntityEvent event) {
        if (blocked(event.getEntity(), event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void arrow(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof AbstractArrow arrow
                && event.getRayTraceResult() instanceof EntityHitResult hit && blocked(arrow, hit.getEntity()))
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void blast(ExplosionEvent.Detonate event) {
        Entity source = event.getExplosion().getIndirectSourceEntity();
        if (source == null) source = event.getExplosion().getDirectSourceEntity();
        Entity cause = source;
        event.getAffectedEntities().removeIf(target -> blocked(cause, target));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void attack(LivingAttackEvent event) {
        if (blockedDamage(event.getSource(), event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void hurt(LivingHurtEvent event) {
        if (blockedDamage(event.getSource(), event.getEntity())) event.setCanceled(true);
    }

    private ServerPlayer find(UUID id) { return server.getPlayerList().getPlayer(id); }

    @Override public String name(UUID id) {
        ServerPlayer player = find(id);
        return player == null ? id.toString() : player.getGameProfile().getName();
    }

    @Override public boolean eligible(UUID id) {
        ServerPlayer player = find(id);
        return player != null && player.isAlive() && !player.isSpectator();
    }

    @Override public boolean sameDimension(UUID a, UUID b) {
        return find(a).level() == find(b).level();
    }

    @Override public void notify(UUID id, String message) {
        ServerPlayer player = find(id);
        if (player == null) return;
        Component text = Component.literal("[결투] " + message);
        if (rules.notification() != Rules.Notification.ACTIONBAR) player.sendSystemMessage(text);
        if (rules.notification() != Rules.Notification.CHAT) player.displayClientMessage(text, true);
    }

    private static Component button(String label, ChatFormatting color, String command) {
        return Component.literal(label).withStyle(color).withStyle(style ->
                style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    @Override public void invite(UUID recipient, UUID sender, UUID token) {
        String user = name(sender);
        MutableComponent text = Component.literal("[결투] " + user + " 님의 신청 (" + rules.requestSeconds()
                + "초) /duel accept " + user + " 또는 /duel deny " + user + " ");
        if (rules.buttons()) {
            text.append(button("[수락]", ChatFormatting.GREEN, "/duel accept " + user + " " + token))
                .append(" ").append(button("[거절]", ChatFormatting.RED, "/duel deny " + user + " " + token));
        }
        find(recipient).sendSystemMessage(text);
    }

    private static UUID target(CommandContext<CommandSourceStack> ctx)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return EntityArgument.getPlayer(ctx, "player").getUUID();
    }

    private Command<CommandSourceStack> action(Command<CommandSourceStack> body) {
        return ctx -> {
            try {
                return body.run(ctx);
            } catch (IllegalArgumentException ex) {
                ctx.getSource().sendFailure(Component.literal(ex.getMessage()));
                return 0;
            }
        };
    }

    private Command<CommandSourceStack> answer(boolean accept, boolean clicked) {
        return action(ctx -> {
            UUID id = ctx.getSource().getPlayerOrException().getUUID();
            UUID token = clicked ? UUID.fromString(StringArgumentType.getString(ctx, "token")) : null;
            arena.answer(id, target(ctx), token, accept);
            return 1;
        });
    }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent event) {
        var root = literal("duel");
        root.then(literal("request").then(argument("player", EntityArgument.player()).executes(action(ctx -> {
            arena.request(ctx.getSource().getPlayerOrException().getUUID(), target(ctx));
            return 1;
        }))));
        for (boolean accept : new boolean[]{true, false}) {
            root.then(literal(accept ? "accept" : "deny").then(argument("player", EntityArgument.player())
                    .executes(answer(accept, false))
                    .then(argument("token", StringArgumentType.word()).executes(answer(accept, true)))));
        }
        root.then(literal("cancel").executes(action(ctx -> {
            arena.cancel(ctx.getSource().getPlayerOrException().getUUID());
            return 1;
        })));
        root.then(literal("surrender").executes(action(ctx -> {
            arena.surrender(ctx.getSource().getPlayerOrException().getUUID());
            return 1;
        })));
        root.then(literal("status").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            player.sendSystemMessage(Component.literal(arena.status(player.getUUID())));
            return 1;
        }));
        root.then(literal("admin").requires(source -> source.hasPermission(rules.adminLevel()))
                .then(literal("stop").then(argument("player", EntityArgument.player()).executes(action(ctx -> {
                    if (!arena.stop(target(ctx), "관리자 중단"))
                        throw new IllegalArgumentException("신청 또는 결투 중이 아닙니다.");
                    ctx.getSource().sendSuccess(() -> Component.literal("결투를 중단했습니다."), false);
                    return 1;
                }))))
                .then(literal("reload").executes(ctx -> {
                    try {
                        reload();
                        ctx.getSource().sendSuccess(() -> Component.literal("결투 설정을 적용했습니다."), false);
                        return 1;
                    } catch (IOException | IllegalArgumentException ex) {
                        LOG.log(System.Logger.Level.WARNING, "설정 리로드 실패", ex);
                        ctx.getSource().sendFailure(Component.literal("설정 오류로 기존 값을 유지합니다. 서버 로그를 확인하세요."));
                        return 0;
                    }
                })));
        event.getDispatcher().register(root);
    }
}
