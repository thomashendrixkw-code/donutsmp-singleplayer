package com.donutsp.rtp;

import com.donutsp.common.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Finds a safe random location without blocking the server thread.
 * <p>
 * Each tick it keeps a few candidate chunks "in flight": it adds a chunk ticket (which makes the
 * chunk system load / generate the chunk on its worker threads) and then polls
 * {@link ServerChunkCache#getChunkNow} - which never blocks - until the chunk is ready. Several
 * random columns are tested per loaded chunk. Nothing here waits on a future on the main thread.
 */
public class SafeSpotFinder {
	/** Registered in {@code DonutSP#onInitialize}: loads the chunk, expires 10 s after it is loaded. */
	public static TicketType RTP_TICKET;

	private static final int IN_FLIGHT = 3;
	private static final int COLUMNS_PER_CHUNK = 16;
	private static final int CHUNK_TIMEOUT_TICKS = 20 * 20;
	private static final int PRELOAD_RADIUS = 2;
	private static final Set<Block> UNSAFE = Set.of(
			Blocks.WATER, Blocks.LAVA, Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.MAGMA_BLOCK, Blocks.CACTUS,
			Blocks.POWDER_SNOW, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE, Blocks.SWEET_BERRY_BUSH, Blocks.WITHER_ROSE,
			Blocks.POINTED_DRIPSTONE, Blocks.COBWEB, Blocks.BUBBLE_COLUMN, Blocks.KELP, Blocks.KELP_PLANT,
			Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.CHORUS_PLANT, Blocks.CHORUS_FLOWER, Blocks.BEDROCK,
			Blocks.END_PORTAL, Blocks.NETHER_PORTAL, Blocks.END_GATEWAY);

	private final ServerLevel level;
	private final RtpDimension dimension;
	private final Region region;
	private final int minRadius;
	private final int maxRadius;
	private final Random random = new Random();
	private final List<Candidate> inFlight = new ArrayList<>();
	private int chunksLeft;
	private BlockPos result;
	private ChunkPos destination;
	private boolean failed;

	private static final class Candidate {
		final ChunkPos pos;
		int waited;

		Candidate(ChunkPos pos) {
			this.pos = pos;
		}
	}

	public SafeSpotFinder(ServerLevel level, RtpDimension dimension, Region region, int minRadius, int maxRadius, int maxAttempts) {
		this.level = level;
		this.dimension = dimension;
		this.region = region;
		this.minRadius = minRadius;
		this.maxRadius = Math.max(minRadius + 16, maxRadius);
		this.chunksLeft = maxAttempts;
	}

	public ServerLevel level() {
		return level;
	}

	public BlockPos result() {
		return result;
	}

	public boolean failed() {
		return failed;
	}

	/** True once the chunks around the destination are loaded (never blocks). */
	public boolean destinationReady() {
		if (destination == null) {
			return false;
		}
		ServerChunkCache cache = level.getChunkSource();
		for (int dx = -PRELOAD_RADIUS; dx <= PRELOAD_RADIUS; dx++) {
			for (int dz = -PRELOAD_RADIUS; dz <= PRELOAD_RADIUS; dz++) {
				if (cache.getChunkNow(destination.x + dx, destination.z + dz) == null) {
					return false;
				}
			}
		}
		return true;
	}

	public boolean done() {
		return result != null || failed;
	}

	/** Advances the search a little. Call once per server tick. */
	public void tick() {
		if (done()) {
			return;
		}
		ServerChunkCache cache = level.getChunkSource();
		while (inFlight.size() < IN_FLIGHT && chunksLeft > 0) {
			ChunkPos pos = randomChunk();
			if (pos == null) {
				chunksLeft--;
				continue;
			}
			cache.addTicketWithRadius(RTP_TICKET, pos, 0);
			inFlight.add(new Candidate(pos));
			chunksLeft--;
		}
		Iterator<Candidate> it = inFlight.iterator();
		while (it.hasNext()) {
			Candidate c = it.next();
			LevelChunk chunk = cache.getChunkNow(c.pos.x, c.pos.z);
			if (chunk == null) {
				if (++c.waited > CHUNK_TIMEOUT_TICKS) {
					cache.removeTicketWithRadius(RTP_TICKET, c.pos, 0);
					it.remove();
				}
				continue;
			}
			BlockPos found = searchChunk(chunk);
			if (found != null) {
				result = found;
				it.remove();
				releaseAll(); // the winning chunk keeps its ticket until it times out
				// Pre-load the 5x5 chunks around the destination (still async) so arriving is smooth.
				cache.addTicketWithRadius(RTP_TICKET, c.pos, PRELOAD_RADIUS);
				destination = c.pos;
				return;
			}
			cache.removeTicketWithRadius(RTP_TICKET, c.pos, 0);
			it.remove();
		}
		if (inFlight.isEmpty() && chunksLeft <= 0) {
			failed = true;
		}
	}

	/** Releases every chunk ticket still held (call when the teleport is cancelled). */
	public void releaseAll() {
		for (Candidate c : inFlight) {
			level.getChunkSource().removeTicketWithRadius(RTP_TICKET, c.pos, 0);
		}
		inFlight.clear();
	}

	private ChunkPos randomChunk() {
		double startDeg;
		double sizeDeg;
		if (dimension == RtpDimension.OVERWORLD && region != null) {
			startDeg = region.sectorStartDegrees();
			sizeDeg = region.sectorSizeDegrees();
		} else {
			startDeg = 0;
			sizeDeg = 360;
		}
		double angle = Math.toRadians(startDeg + random.nextDouble() * sizeDeg);
		// sqrt for an even spread over the ring's area
		double rMin2 = (double) minRadius * minRadius;
		double rMax2 = (double) maxRadius * maxRadius;
		double dist = Math.sqrt(rMin2 + random.nextDouble() * (rMax2 - rMin2));
		int x = (int) Math.round(Math.cos(angle) * dist);
		int z = (int) Math.round(Math.sin(angle) * dist);
		if (!level.getWorldBorder().isWithinBounds(x, z)) {
			return null;
		}
		return new ChunkPos(x >> 4, z >> 4);
	}

	private BlockPos searchChunk(LevelChunk chunk) {
		for (int i = 0; i < COLUMNS_PER_CHUNK; i++) {
			int x = chunk.getPos().getMinBlockX() + 1 + random.nextInt(14);
			int z = chunk.getPos().getMinBlockZ() + 1 + random.nextInt(14);
			BlockPos pos = dimension == RtpDimension.NETHER ? checkNetherColumn(chunk, x, z) : checkSurfaceColumn(chunk, x, z);
			if (pos != null && level.getWorldBorder().isWithinBounds(pos)) {
				return pos;
			}
		}
		return null;
	}

	/** Overworld / End: top solid block with two free blocks above. Returns the position to stand at. */
	private BlockPos checkSurfaceColumn(LevelChunk chunk, int x, int z) {
		int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		if (topY <= level.getMinY() + 1) {
			return null; // void (End) or nothing generated
		}
		if (dimension == RtpDimension.END && topY < 10) {
			return null;
		}
		if (topY + 2 >= level.getMaxY()) {
			return null;
		}
		BlockPos floor = new BlockPos(x, topY, z);
		if (!isSafeFloor(chunk, floor)) {
			return null;
		}
		if (!isFree(chunk, floor.above(), false) || !isFree(chunk, floor.above(2), false)) {
			return null;
		}
		if (dimension == RtpDimension.OVERWORLD) {
			Holder<Biome> biome = level.getBiome(floor.above());
			if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
				return null;
			}
		}
		return floor.above();
	}

	/** Nether: scan downward below the bedrock roof for a floor with two air blocks above, no lava. */
	private BlockPos checkNetherColumn(LevelChunk chunk, int x, int z) {
		int top = Math.min(119, level.getMaxY() - 3);
		int bottom = Math.max(level.getMinY() + 5, 32);
		for (int y = top; y >= bottom; y--) {
			BlockPos floor = new BlockPos(x, y, z);
			if (!isSafeFloor(chunk, floor)) {
				continue;
			}
			if (isFree(chunk, floor.above(), true) && isFree(chunk, floor.above(2), true) && noLavaAround(chunk, floor.above())) {
				return floor.above();
			}
		}
		return null;
	}

	private boolean isSafeFloor(LevelChunk chunk, BlockPos pos) {
		BlockState state = chunk.getBlockState(pos);
		if (state.isAir() || !state.getFluidState().isEmpty()) {
			return false;
		}
		if (UNSAFE.contains(state.getBlock()) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FIRE)) {
			return false;
		}
		return state.isFaceSturdy(chunk, pos, Direction.UP);
	}

	private boolean isFree(LevelChunk chunk, BlockPos pos, boolean strictAir) {
		BlockState state = chunk.getBlockState(pos);
		if (state.isAir()) {
			return true;
		}
		if (strictAir) {
			return false;
		}
		// Allow grass, flowers, snow layers... but no fluids, fire, berry bushes, powder snow, etc.
		return state.getFluidState().isEmpty()
				&& !UNSAFE.contains(state.getBlock())
				&& !state.is(BlockTags.FIRE)
				&& state.getCollisionShape(chunk, pos).isEmpty();
	}

	private boolean noLavaAround(LevelChunk chunk, BlockPos feet) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos p = feet.relative(d);
			// Only check inside this chunk; columns are picked 1 block away from chunk edges.
			if (chunk.getBlockState(p).getFluidState().is(net.minecraft.tags.FluidTags.LAVA)
					|| chunk.getBlockState(p.above()).getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) {
				return false;
			}
		}
		return true;
	}
}
