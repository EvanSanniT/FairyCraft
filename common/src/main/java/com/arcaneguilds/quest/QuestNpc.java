package com.arcaneguilds.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Step 4.3 (Evan, Dec 18: "story quests start by talking to NPCs"): a quest giver. It stands where staff put it
 * ({@code /fc quest npc <id>}), turns to watch players, and a right-click talks to it: it takes finished quests, moves
 * talk tasks on, or offers its next quest. It can't be hurt or pushed and is saved with the world. Its title comes
 * from its {@code quest_npcs} file: always descriptive ("Guild Master", "Village Elder"), never a character's name.
 */
public class QuestNpc extends PathfinderMob {
    private static final EntityDataAccessor<String> PERSON = SynchedEntityData.defineId(QuestNpc.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(QuestNpc.class,
            EntityDataSerializers.STRING);

    /** One of the people at a landmark in the wild: quest directions don't send anyone to them. */
    private boolean wild;

    public QuestNpc(EntityType<? extends QuestNpc> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    private String spot = "";

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(PERSON, "");
        b.define(LOOK, "guild_mage");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8f, 1f));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public String person() {
        return entityData.get(PERSON);
    }

    /** What {@link QuestPlaces} calls this one: the person, or {@code person#n} for one more of them elsewhere. */
    public String spot() {
        return spot.isBlank() ? person() : spot;
    }

    void setSpot(String spot) {
        this.spot = spot;
    }

    public String look() {
        return entityData.get(LOOK);
    }

    /** Becomes {@code npc}: its title over its head and its look. */
    public void setPerson(QuestCatalog.Npc npc) {
        entityData.set(PERSON, npc.id());
        entityData.set(LOOK, npc.look());
        setCustomName(Component.literal(npc.title()).withStyle(s -> s.withColor(npc.colour())));
        setCustomNameVisible(true);
    }

    void setWild() {
        wild = true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            if (Trials.NPC_ID.equals(person())) Trials.showList(sp);
            else if (person().equals(com.arcaneguilds.law.Council.CLERK)) com.arcaneguilds.law.Council.clerk(sp);
            else if (person().equals(com.arcaneguilds.law.Broker.NPC)) com.arcaneguilds.law.Broker.open(sp);
            else Quests.talk(sp, person());
            if (person().equals("last_council_survivor")) com.arcaneguilds.world.tartaros.Tartaros.showWay(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        // Step 4.11: remember where this giver stands, for quest directions.
        if (!wild && !level().isClientSide && tickCount % 100 == 1 && level() instanceof net.minecraft.server.level.ServerLevel sl)
            QuestPlaces.of(sl.getServer()).noteNpc(spot(), sl, blockPosition());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!wild && reason.shouldDestroy() && level() instanceof net.minecraft.server.level.ServerLevel sl)
            QuestPlaces.of(sl.getServer()).forgetNpc(spot(), sl, blockPosition());
        super.remove(reason);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("person", person());
        tag.putString("look", look());
        if (!spot.isBlank()) tag.putString("spot", spot);
        if (wild) tag.putBoolean("wild", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PERSON, tag.getString("person"));
        spot = tag.getString("spot");
        wild = tag.getBoolean("wild");
        if (!tag.getString("look").isBlank()) entityData.set(LOOK, tag.getString("look"));
    }
}
