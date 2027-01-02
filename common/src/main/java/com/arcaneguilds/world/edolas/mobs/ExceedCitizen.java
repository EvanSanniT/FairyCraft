package com.arcaneguilds.world.edolas.mobs;

import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.faction.Standing;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * E3.4: an Exceed citizen of Extalia, a small winged cat. Neutral: it runs if hurt, and talks when clicked. What
 * it says depends on the player's standing with the Exceeds (E3.1). Three coats.
 */
public class ExceedCitizen extends PathfinderMob {
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(ExceedCitizen.class, EntityDataSerializers.INT);
    public static final int COATS = 3;

    static final List<String> WARY = List.of(
            "A human? Keep your hands where the Queen can see them.",
            "You smell of lacrima smoke. Are you one of the miners?",
            "Extalia isn't for visitors. Move along.");
    static final List<String> NEUTRAL = List.of(
            "The island drifts a little lower every year. Nobody says why.",
            "The Queen watches over all of us. That's what they tell us, anyway.",
            "Have you seen the Lacrima Isle? It glows at night.",
            "Humans down there burn the magic we breathe up here.");
    static final List<String> FRIENDLY = List.of(
            "You've been kind to us. Fly safe out there.",
            "If you see a lost Exstallian below, bring them home, would you?",
            "Some of us think the Queen keeps secrets. Don't tell anyone I said so.",
            "Legions roost on the far isles. Bring Refined Cores, they love them.");

    /** E3.5: an exile's descriptive title ("" for an ordinary citizen) and the spot they keep near. */
    private String exile = "";
    private @Nullable net.minecraft.core.BlockPos home;

    public ExceedCitizen(EntityType<? extends ExceedCitizen> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.SAFE_FALL_DISTANCE, 64);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(COAT, 0);
    }

    public int coat() {
        return Math.floorMod(entityData.get(COAT), COATS);
    }

    /** Makes this citizen one of the exiled couple: named, persistent, staying near {@code home}. */
    public void makeExile(String title, int coat, net.minecraft.core.BlockPos home) {
        exile = title;
        this.home = home;
        entityData.set(COAT, coat);
        setCustomName(Component.literal(title));
        setCustomNameVisible(true);
        setPersistenceRequired();
        restrictTo(home, 6);
    }

    public String exileTitle() {
        return exile;
    }

    public boolean isExile() {
        return !exile.isEmpty();
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                                  @Nullable SpawnGroupData data) {
        entityData.set(COAT, random.nextInt(COATS));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** The lines this citizen might say to a player of {@code standing} with the Exceeds. */
    public static List<String> lines(Standing standing) {
        if (standing.ordinal() <= Standing.UNFRIENDLY.ordinal()) return WARY;
        return standing.ordinal() >= Standing.FRIENDLY.ordinal() ? FRIENDLY : NEUTRAL;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp && isExile()) {
            getLookControl().setLookAt(player);
            playSound(SoundEvents.CAT_AMBIENT, 0.8f, 1.1f);
            com.arcaneguilds.world.edolas.sky.SkyIslands.talk(sp, this);
        } else if (player instanceof ServerPlayer sp) {
            var said = lines(Factions.standing(sp, Faction.EXCEEDS));
            String line = said.get(random.nextInt(said.size()));
            // E3.6: Exceeds see a lot from the air; half the time they mention the player's double.
            if (random.nextInt(2) == 0) {
                String rumour = com.arcaneguilds.world.edolas.counterpart.CounterpartQuest.rumour(sp, blockPosition());
                if (rumour != null) line = rumour;
            }
            sp.sendSystemMessage(Component.literal("Exstallian: ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
            getLookControl().setLookAt(player);
            playSound(SoundEvents.CAT_AMBIENT, 0.8f, 1.3f);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("coat", coat());
        if (isExile()) tag.putString("exile", exile);
        if (home != null) tag.put("home", net.minecraft.nbt.NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(COAT, tag.getInt("coat"));
        exile = tag.getString("exile");
        home = net.minecraft.nbt.NbtUtils.readBlockPos(tag, "home").orElse(null);
        if (home != null) restrictTo(home, 6);
    }
}
