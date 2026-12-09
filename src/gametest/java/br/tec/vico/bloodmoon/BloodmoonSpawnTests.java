package br.tec.vico.bloodmoon;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.nautilus.ZombieNautilusVariants;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.MoonPhase;

public class BloodmoonSpawnTests {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);

	@GameTest
	public void eventStateFollowsTimeSkips(GameTestHelper test) {
		var level = test.getLevel();
		long previousTime = level.getOverworldClockTime();
		Boolean previousState = level.getAttached(Bloodmoon.ACTIVE);
		Long previousWarning = level.getAttached(Bloodmoon.LAST_ANNOUNCED_NIGHT);
		var everyNight = new BloodmoonSpawner(1);
		try {
			test.setTime(18000);
			everyNight.tick(level);
			test.assertTrue(level.hasAttached(Bloodmoon.ACTIVE), "Midnight should activate the event even without eligible players");
			test.assertTrue(Long.valueOf(0).equals(level.getAttached(Bloodmoon.LAST_ANNOUNCED_NIGHT)), "Remember the selected night for the warning");
			test.setTime(42000);
			everyNight.tick(level);
			test.assertTrue(Long.valueOf(1).equals(level.getAttached(Bloodmoon.LAST_ANNOUNCED_NIGHT)), "A direct skip to the next selected night still needs its own warning");
			test.setTime(24000);
			everyNight.tick(level);
			test.assertTrue(!level.hasAttached(Bloodmoon.ACTIVE), "Skipping to dawn should clear the event");
		} finally {
			test.setTime(previousTime);
			level.setAttached(Bloodmoon.ACTIVE, previousState);
			level.setAttached(Bloodmoon.LAST_ANNOUNCED_NIGHT, previousWarning);
		}
		test.succeed();
	}

	@GameTest
	public void landRosterAndNightWindow(GameTestHelper test) {
		var everyNight = new BloodmoonSpawner(1);
		test.assertTrue(!everyNight.isBloodmoon(5, 11999, MoonPhase.FULL_MOON) && everyNight.isBloodmoon(5, 12000, MoonPhase.FULL_MOON)
				&& everyNight.isBloodmoon(5, 23999, MoonPhase.FULL_MOON) && !everyNight.isBloodmoon(5, 24000, MoonPhase.FULL_MOON), "Dusk to dawn only");
		test.assertTrue(!new BloodmoonSpawner(0).isBloodmoon(5, 18000, MoonPhase.FULL_MOON), "Zero chance disables the event without other triggers");
		var biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		var desert = biomes.getOrThrow(Biomes.DESERT);
		var plains = biomes.getOrThrow(Biomes.PLAINS);
		var random = RandomSource.create(42L);
		int ravagers = 0;
		int horses = 0;
		for (int i = 0; i < 20000; i++) {
			var landRoll = BloodmoonEncounter.rollLand(plains, random);
			var desertRoll = BloodmoonEncounter.rollLand(desert, random);
			test.assertTrue(landRoll != BloodmoonEncounter.CAMEL_HUSK_JOCKEY && desertRoll != BloodmoonEncounter.ZOMBIE_HORSEMAN,
					"Desert substitution must not leak between biomes");
			if (landRoll == BloodmoonEncounter.RAVAGER_JOCKEY) {
				ravagers++;
			}
			if (desertRoll == BloodmoonEncounter.CAMEL_HUSK_JOCKEY) {
				horses++;
			}
		}
		test.assertTrue(ravagers > 0 && ravagers * 10 < horses, "Ravager jockeys should be possible but much rarer than horsemen");
		test.succeed();
	}

	@GameTest
	public void plainsRoster(GameTestHelper test) {
		test.setBiome(Biomes.PLAINS);
		remove(spawn(test, BloodmoonEncounter.PHANTOM, EntityTypes.PHANTOM));
		remove(spawn(test, BloodmoonEncounter.BREEZE, EntityTypes.BREEZE));
		remove(spawn(test, BloodmoonEncounter.PILLAGER, EntityTypes.PILLAGER));
		var creaking = spawn(test, BloodmoonEncounter.CREAKING, EntityTypes.CREAKING);
		test.assertTrue(!creaking.isHeartBound(), "Event creakings must be heartless");
		remove(creaking);
		var horse = spawn(test, BloodmoonEncounter.ZOMBIE_HORSEMAN, EntityTypes.ZOMBIE_HORSE);
		var zombie = onlyRider(test, horse, EntityTypes.ZOMBIE);
		test.assertTrue(!zombie.isBaby() && zombie.getMainHandItem().is(Items.IRON_SPEAR), "Expected an adult spear rider");
		remove(horse);
		var ravager = spawn(test, BloodmoonEncounter.RAVAGER_JOCKEY, EntityTypes.RAVAGER);
		onlyRider(test, ravager, EntityTypes.PILLAGER);
		remove(ravager);
		checkSkeletonRiders(test, EntityTypes.SKELETON);
		test.succeed();
	}

	@GameTest
	public void desertRiders(GameTestHelper test) {
		test.setBiome(Biomes.DESERT);
		var camel = spawn(test, BloodmoonEncounter.CAMEL_HUSK_JOCKEY, EntityTypes.CAMEL_HUSK);
		var seats = camel.getPassengers();
		test.assertTrue(seats.size() == 2 && seats.getFirst().getType() == EntityTypes.HUSK
				&& seats.getLast().getType() == EntityTypes.PARCHED, "Expected husk in front and parched behind");
		remove(camel);
		checkSkeletonRiders(test, EntityTypes.PARCHED);
		checkChickenRider(test, EntityTypes.HUSK);
		test.succeed();
	}

	@GameTest
	public void snowRiders(GameTestHelper test) {
		test.setBiome(Biomes.SNOWY_PLAINS);
		checkSkeletonRiders(test, EntityTypes.STRAY);
		checkChickenRider(test, EntityTypes.FROSTBITE);
		test.succeed();
	}

	@GameTest
	public void swampRiders(GameTestHelper test) {
		test.setBiome(Biomes.SWAMP);
		checkSkeletonRiders(test, EntityTypes.BOGGED);
		checkChickenRider(test, EntityTypes.ZOMBIE);
		test.succeed();
	}

	@GameTest
	public void aquaticJockey(GameTestHelper test) {
		var biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		test.assertTrue(!BloodmoonSpawner.isAquatic(biomes.getOrThrow(Biomes.PLAINS))
				&& BloodmoonSpawner.isAquatic(biomes.getOrThrow(Biomes.RIVER))
				&& BloodmoonSpawner.isAquatic(biomes.getOrThrow(Biomes.WARM_OCEAN)), "Expected river and ocean habitats only here");
		test.setBiome(Biomes.WARM_OCEAN);
		test.setBlock(CENTER, Blocks.WATER);
		test.setBlock(CENTER.above(), Blocks.WATER);
		var nautilus = spawn(test, BloodmoonEncounter.ZOMBIE_NAUTILUS_JOCKEY, EntityTypes.ZOMBIE_NAUTILUS);
		var drowned = onlyRider(test, nautilus, EntityTypes.DROWNED);
		test.assertTrue(drowned.getMainHandItem().is(Items.TRIDENT) && !drowned.isBaby(), "Expected an adult trident rider");
		test.assertTrue(nautilus.getVariant().is(ZombieNautilusVariants.WARM), "Expected the warm ocean nautilus variant");
		test.succeed();
	}

	@GameTest
	public void obstructedRiderLeavesNoMount(GameTestHelper test) {
		test.setBlock(CENTER.above(2), Blocks.STONE);
		test.assertTrue(!trySpawn(test, BloodmoonEncounter.SKELETON_HORSEMAN), "A rider would be inside the ceiling");
		test.assertTrue(test.getEntities(EntityTypes.SKELETON_HORSE).isEmpty(), "A failed encounter left a stray mount");
		test.succeed();
	}

	private static void checkSkeletonRiders(GameTestHelper test, EntityType<?> expected) {
		var horse = spawn(test, BloodmoonEncounter.SKELETON_HORSEMAN, EntityTypes.SKELETON_HORSE);
		var rider = onlyRider(test, horse, expected);
		test.assertTrue(rider.getMainHandItem().is(Items.BOW) && !rider.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "Expected an equipped archer");
		remove(horse);
		var spider = spawn(test, BloodmoonEncounter.CAVE_SPIDER_JOCKEY, EntityTypes.CAVE_SPIDER);
		onlyRider(test, spider, expected);
		remove(spider);
	}

	private static void checkChickenRider(GameTestHelper test, EntityType<?> expected) {
		var chicken = spawn(test, BloodmoonEncounter.CHICKEN_JOCKEY, EntityTypes.CHICKEN);
		test.assertTrue(chicken.isChickenJockey() && onlyRider(test, chicken, expected).isBaby(), "Expected a baby riding a jockey chicken");
		remove(chicken);
	}

	private static Mob onlyRider(GameTestHelper test, Mob mount, EntityType<?> expected) {
		var passengers = mount.getPassengers();
		test.assertTrue(passengers.size() == 1 && passengers.getFirst().getType() == expected, "Expected exactly one " + expected);
		return (Mob) passengers.getFirst();
	}

	private static <T extends Mob> T spawn(GameTestHelper test, BloodmoonEncounter encounter, EntityType<T> type) {
		test.assertTrue(trySpawn(test, encounter), "Failed to spawn " + encounter);
		var matches = test.getEntities(type);
		test.assertTrue(matches.size() == 1, "Expected exactly one " + type);
		return matches.getFirst();
	}

	private static boolean trySpawn(GameTestHelper test, BloodmoonEncounter encounter) {
		var level = test.getLevel();
		var pos = test.absolutePos(CENTER);
		var spawns = level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, pos);
		return encounter.spawn(level, pos, spawns.getMobsToSpawn(MobCategory.MONSTER));
	}

	private static void remove(Mob mount) {
		mount.getPassengers().forEach(Entity::discard);
		mount.discard();
	}
}
