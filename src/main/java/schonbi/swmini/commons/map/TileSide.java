package schonbi.swmini.commons.map;

/**
 * One side (N, E, S or W) of a tile, i.e. a tile border seen from that tile.
 */
public record TileSide(Point tile, Direction side) {}
