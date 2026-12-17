package check;
import java.util.UUID;
import net.bettercombat.network.Packets;
import net.bettercombat.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import com.everydayxp.partyhud.server.PartyHudServerData;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.*;
import yesman.epicfight.gameasset.Animations;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.everydayxp.incombat.capability.InCombatCapability;
import team.creative.playerrevive.server.PlayerReviveServer;

@Mod("localtest")
public class Probe {
    public Probe(){MinecraftForge.EVENT_BUS.register(this);}
    ServerPlayer a,b,c;
    int t=0;
    ServerPlayer join(MinecraftServer s,String name,int x) {
        ServerPlayer p=new ServerPlayer(s,s.overworld(),new GameProfile(UUID.randomUUID(),name));
        Connection con=new Connection(PacketFlow.SERVERBOUND){
            public void send(Packet<?> pkt,PacketSendListener cb){
                if(pkt instanceof ClientboundSystemChatPacket m && !m.overlay()) System.out.println("PROBE "+name+" "+m.content().getString());
            }
        };
        new EmbeddedChannel(con);
        s.getPlayerList().placeNewPlayer(con,p);
        p.teleportTo(x,-60,0);
        return p;
    }
    ServerPlayerPatch patch(ServerPlayer p){return EpicFightCapabilities.getEntityPatch(p,ServerPlayerPatch.class);}
    void strike(ServerPlayer target){
        var source=new EpicFightDamageSource(a.damageSources().playerAttack(a)).setAnimation(Animations.FIST_AUTO1).setStunType(StunType.LONG).setBaseImpact(3).setInitialPosition(a.position());
        boolean hit=target.hurt(source,3);
        System.out.println("PROBE epic "+target.getGameProfile().getName()+" hit="+hit+" hp="+target.getHealth()+" stun="+patch(target).isStunned()+" motion="+target.getDeltaMovement());
    }
    void party(){
        System.out.println("PROBE party="+PartyHudServerData.getPartyOf(a).size()+" friendlyFire="+a.getTeam().isAllowFriendlyFire()+" modes="+patch(a).getPlayerMode()+","+patch(b).getPlayerMode()+","+patch(c).getPlayerMode());
    }
    boolean combat(ServerPlayer p){return p.getCapability(InCombatCapability.IN_COMBAT).orElseThrow(IllegalStateException::new).isInCombat();}
    void cmd(ServerPlayer p,String text){p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(),text);}
    void status(String at) {
        System.out.println("PROBE "+at+" hp="+b.getHealth()+" bleeding="+PlayerReviveServer.isBleeding(b)+" inCombat="+combat(a)+","+combat(b)+","+combat(c));
        cmd(a,"duel status");
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        MinecraftServer s=e.getServer();
        try {
            switch(++t){
                case 30 -> { a=join(s,"TestA",0); b=join(s,"TestB",2); c=join(s,"TestC",4); }
                case 90 -> {
                    PartyHudServerData.createOrAddToParty(a,c);
                    PartyHudServerData.createOrAddToParty(a,b);
                    patch(a).toEpicFightMode(true);
                    patch(b).toVanillaMode(true);
                    patch(c).toEpicFightMode(true);
                    party();
                }
                case 120 -> {
                    status("initial");
                    System.out.println("PROBE blocked="+!b.hurt(a.damageSources().playerAttack(a),3));
                    status("afterBlocked");
                    cmd(a,"duel request TestB");
                    cmd(b,"duel accept TestA");
                }
                case 150 -> {
                    System.out.println("PROBE poisonThird="+b.addEffect(new MobEffectInstance(MobEffects.POISON,40),c)+" regenThird="+b.addEffect(new MobEffectInstance(MobEffects.REGENERATION,20),c));
                    System.out.println("PROBE blockedThird="+!b.hurt(c.damageSources().playerAttack(c),3));
                    status("third");
                }
                case 175 -> {party();strike(c);strike(b);status("partyDefault");}
                case 190 -> {((net.minecraft.world.scores.PlayerTeam)a.getTeam()).setAllowFriendlyFire(true);party();}
                case 200 -> {strike(c);strike(b);status("active");}
                case 205 -> {System.out.println("PROBE stun+5 b="+patch(b).isStunned()+" c="+patch(c).isStunned());patch(a).toVanillaMode(true);party();}
                case 210 -> {a.setItemInHand(InteractionHand.MAIN_HAND,Items.IRON_SWORD.getDefaultInstance());c.teleportTo(2,-60,1);}
                case 240 -> {
                    c.invulnerableTime=8;
                    System.out.println("PROBE betterBefore hp="+b.getHealth()+","+c.getHealth()+" immunity="+c.invulnerableTime);
                    var req=new Packets.C2S_AttackRequest(0,false,0,new int[]{b.getId(),c.getId()});
                    ServerPlayNetworking.HANDLERS.get(Packets.C2S_AttackRequest.ID).receive(s,a,a.connection,req.write(),null);
                    System.out.println("PROBE betterImmediate hp="+b.getHealth()+","+c.getHealth()+" immunity="+c.invulnerableTime+" velocity="+c.getDeltaMovement());
                }
                case 245 -> {status("betterAfter"); System.out.println("PROBE betterAfter hp="+b.getHealth()+","+c.getHealth()+" immunity="+c.invulnerableTime);}
                case 280 -> {b.hurt(a.damageSources().playerAttack(a),200);status("lethal");}
                case 310 -> {if(PlayerReviveServer.isBleeding(b)) PlayerReviveServer.revive(b);status("rescue");}
                case 340 -> {b.hurt(a.damageSources().playerAttack(a),200);status("lethalAgain");}
                case 380 -> {if(PlayerReviveServer.isBleeding(b)) PlayerReviveServer.kill(b);status("final");}
                case 400 -> {party(); System.out.println("PROBE END");}
            }
        }catch(Throwable ex){System.out.println("PROBE ERROR");ex.printStackTrace();t=999;}
    }
}
