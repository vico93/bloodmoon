package br.tec.vico.bloodmoon;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import org.jspecify.annotations.Nullable;

import java.util.List;

enum BloodmoonEncounter {
	PHANTOM(EntityTypes.PHANTOM, 200),
	BREEZE(EntityTypes.BREEZE, 200),
	PILLAGER(EntityTypes.PILLAGER, 200),
	CREAKING(EntityTypes.CREAKING, 200),
	ZOMBIE_HORSEMAN(EntityTypes.ZOMBIE_HORSE, 50),
	SKELETON_HORSEMAN(EntityTypes.SKELETON_HORSE, 50),
	CHICKEN_JOCKEY(EntityTypes.CHICKEN, 50),
	CAVE_SPIDER_JOCKEY(EntityTypes.CAVE_SPIDER, 50),
	RAVAGER_JOCKEY(EntityTypes.RAVAGER, 1),
	CAMEL_HUSK_JOCKEY(EntityTypes.CAMEL_HUSK, 0),
	ZOMBIE_NAUTILUS_JOCKEY(EntityTypes.ZOMBIE_NAUTILUS, 0);

	private static final WeightedList<BloodmoonEncounter> LAND_ROSTER;
	private static final List<EntityType<? extends AbstractSkeleton>> SKELETON_VARIANTS =
			List.of(EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.PARCHED);
	private static final List<EntityType<? extends Zombie>> ZOMBIE_VARIANTS = List.of(EntityTypes.HUSK, EntityTypes.FROSTBITE);

	static {
		var roster = WeightedList.<BloodmoonEncounter>builder();
		for (var encounter : values()) {
			if (encounter.landWeight > 0) {
				roster.add(encounter, encounter.landWeight);
			}
		}
		LAND_ROSTER = roster.build();
	}

	private final EntityType<? extends Mob> type;
	private final int landWeight;

	BloodmoonEncounter(EntityType<? extends Mob> type, int landWeight) {
		this.type = type;
		this.landWeight = landWeight;
	}

	static BloodmoonEncounter rollLand(Holder<Biome> biome, RandomSource random) {
		var encounter = LAND_ROSTER.getRandomOrThrow(random);
		if (encounter == ZOMBIE_HORSEMAN && biome.is(ConventionalBiomeTags.IS_DESERT)) {
			return CAMEL_HUSK_JOCKEY;
		}
		return encounter;
	}

	boolean spawn(ServerLevel level, BlockPos pos, WeightedList<SpawnerData> nativeSpawns) {
		Mob root = create(level, pos, type, EntitySpawnReason.EVENT, false);
		if (root == null || !hasRoom(level, root) || !addRiders(level, root, nativeSpawns)) {
			return false;
		}
		for (var rider : root.getPassengers()) {
			root.positionRider(rider);
			if (!hasRoom(level, rider)) {
				return false;
			}
		}
		return level.tryAddFreshEntityWithPassengers(root);
	}

	private boolean addRiders(ServerLevel level, Mob root, WeightedList<SpawnerData> nativeSpawns) {
		return switch (this) {
			case PHANTOM, BREEZE, PILLAGER, CREAKING -> true;
			case ZOMBIE_HORSEMAN -> seat(level, root, EntityTypes.ZOMBIE, false, Items.IRON_SPEAR) != null;
			case CAMEL_HUSK_JOCKEY -> seat(level, root, EntityTypes.HUSK, false, Items.IRON_SPEAR) != null
					&& seat(level, root, EntityTypes.PARCHED, false, null) != null;
			case SKELETON_HORSEMAN, CAVE_SPIDER_JOCKEY -> {
				var type = nativeVariant(nativeSpawns, SKELETON_VARIANTS, EntityTypes.SKELETON, level.getRandom());
				var rider = seat(level, root, type, false, null);
				if (rider != null && root instanceof SkeletonHorse horse) {
					horse.setTamed(true);
					if (rider.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
						rider.setItemSlot(EquipmentSlot.HEAD, Items.IRON_HELMET.getDefaultInstance());
					}
				}
				yield rider != null;
			}
			case CHICKEN_JOCKEY -> {
				((Chicken) root).setChickenJockey(true);
				var type = nativeVariant(nativeSpawns, ZOMBIE_VARIANTS, EntityTypes.ZOMBIE, level.getRandom());
				yield seat(level, root, type, true, null) != null;
			}
			case RAVAGER_JOCKEY -> seat(level, root, EntityTypes.PILLAGER, false, null) != null;
			case ZOMBIE_NAUTILUS_JOCKEY -> seat(level, root, EntityTypes.DROWNED, false, Items.TRIDENT) != null;
		};
	}

	private static <T extends Mob> EntityType<? extends T> nativeVariant(WeightedList<SpawnerData> nativeSpawns,
			List<EntityType<? extends T>> variants, EntityType<? extends T> fallback, RandomSource random) {
		var choices = WeightedList.<EntityType<? extends T>>builder();
		for (var variant : variants) {
			for (var entry : nativeSpawns.unwrap()) {
				if (entry.value().type() == variant) {
					choices.add(variant, entry.weight());
				}
			}
		}
		return choices.build().getRandom(random).orElse(fallback);
	}

	private static boolean hasRoom(ServerLevel level, Entity entity) {
		return level.isInWorldBounds(entity.blockPosition()) && level.getWorldBorder().isWithinBounds(entity.getBoundingBox())
				&& level.noCollision(entity);
	}

	private static <T extends Mob> @Nullable T create(ServerLevel level, BlockPos pos, EntityType<T> type,
			EntitySpawnReason reason, boolean baby) {
		T mob = type.create(level, reason);
		if (mob != null) {
			mob.snapTo(pos, level.getRandom().nextFloat() * 360, 0);
			// We assemble the whole group here. A zombie must not roll a second mount in finalizeSpawn.
			var group = mob instanceof Zombie ? new Zombie.ZombieGroupData(baby, false) : null;
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), reason, group);
		}
		return mob;
	}

	private static <T extends Mob> @Nullable T seat(ServerLevel level, Mob mount, EntityType<T> type,
			boolean baby, @Nullable Item weapon) {
		T rider = create(level, mount.blockPosition(), type, EntitySpawnReason.JOCKEY, baby);
		if (rider == null || !rider.startRiding(mount, true, false)) {
			return null;
		}
		if (weapon != null) {
			rider.setItemSlot(EquipmentSlot.MAINHAND, weapon.getDefaultInstance());
		}
		return rider;
	}
}
