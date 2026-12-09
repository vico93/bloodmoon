package br.tec.vico.bloodmoon;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.SplittableRandom;

record BloodmoonSpawner(double nightlyChance) {
	private static final int ATTEMPT_INTERVAL = 100;
	private static final int SPAWN_RADIUS = 32;
	private static final int MIN_PLAYER_DISTANCE = 12;
	private static final int LOCAL_MONSTER_LIMIT = 24;

	boolean isBloodmoon(long seed, long clockTime) {
		int dayLength = SharedConstants.TICKS_PER_GAME_DAY;
		if (Math.floorMod(clockTime, dayLength) < dayLength / 2) {
			return false;
		}
		// The same world and night keep their roll after a restart or a clock change.
		long night = Math.floorDiv(clockTime, dayLength);
		return new SplittableRandom(seed + night).nextDouble() < nightlyChance;
	}

	void tick(ServerLevel level) {
		if (level.dimension() != Level.OVERWORLD || level.getGameTime() % ATTEMPT_INTERVAL != 0
				|| !level.tickRateManager().runsNormally() || level.players().isEmpty()
				|| level.getDifficulty() == Difficulty.PEACEFUL || !level.isSpawningMonsters()
				|| !isBloodmoon(level.getSeed(), level.getOverworldClockTime())) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && level.canSeeSkyFromBelowWater(player.blockPosition())) {
				trySpawnNear(level, player);
			}
		}
	}

	private static void trySpawnNear(ServerLevel level, ServerPlayer player) {
		var random = level.getRandom();
		BlockPos column = player.blockPosition().offset(random.nextIntBetweenInclusive(-SPAWN_RADIUS, SPAWN_RADIUS),
				0, random.nextIntBetweenInclusive(-SPAWN_RADIUS, SPAWN_RADIUS));
		if (!level.canSpawnEntitiesInChunk(ChunkPos.containing(column))) {
			return;
		}
		BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		if (!level.isInWorldBounds(surface) || !level.getWorldBorder().isWithinBounds(surface)) {
			return;
		}
		boolean water = level.isWaterAt(surface.below());
		BlockPos pos = water ? surface.below(3) : surface;
		Holder<Biome> biome = level.getBiome(pos);
		if (water) {
			if (!isAquatic(biome) || !level.isWaterAt(pos) || !level.isWaterAt(pos.above()) || random.nextInt(8) != 0) {
				return;
			}
		} else if (!SpawnPlacements.isSpawnPositionOk(EntityTypes.ZOMBIE, level, pos)) {
			return;
		}

		Vec3 center = Vec3.atBottomCenterOf(pos);
		var respawn = level.getRespawnData();
		if (level.getNearestPlayer(center.x(), center.y(), center.z(), MIN_PLAYER_DISTANCE, false) != null
				|| (respawn.dimension() == level.dimension() && respawn.pos().closerToCenterThan(center, 24))
				|| !Monster.isDarkEnoughToSpawn(level, pos, random)) {
			return;
		}
		var nativeSpawns = level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, pos)
				.getMobsToSpawn(MobCategory.MONSTER);
		if (nativeSpawns.isEmpty() || level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(SPAWN_RADIUS, 16, SPAWN_RADIUS),
				mob -> mob.getType().getCategory() == MobCategory.MONSTER).size() >= LOCAL_MONSTER_LIMIT) {
			return;
		}

		var encounter = water ? BloodmoonEncounter.ZOMBIE_NAUTILUS_JOCKEY : BloodmoonEncounter.rollLand(biome, random);
		if (encounter == BloodmoonEncounter.PHANTOM) {
			if (!level.getGameRules().get(GameRules.SPAWN_PHANTOMS)) {
				return;
			}
			pos = pos.above(random.nextIntBetweenInclusive(12, 24));
		}
		encounter.spawn(level, pos, nativeSpawns);
	}

	static boolean isAquatic(Holder<Biome> biome) {
		return biome.is(ConventionalBiomeTags.IS_AQUATIC) || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER);
	}
}
