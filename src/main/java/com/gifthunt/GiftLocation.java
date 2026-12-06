package com.gifthunt;

public record GiftLocation(int x, int y, int z, boolean gold, String land, String warp, String hint) {

    public static GiftLocation pink(int x, int y, int z, String land, String warp, String hint) {
        return new GiftLocation(x, y, z, false, land, warp, hint);
    }

    public static GiftLocation gold(int x, int y, int z, String land, String warp, String hint) {
        return new GiftLocation(x, y, z, true, land, warp, hint);
    }
}
