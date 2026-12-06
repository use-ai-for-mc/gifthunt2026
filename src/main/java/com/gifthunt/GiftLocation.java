package com.gifthunt;

public record GiftLocation(int id, int x, int y, int z) {

    public String key() {
        return x + "," + y + "," + z;
    }
}
