package com.badlogic.drop.car;

/** The cars a player can pick. The order matters: a car's index is what gets sent over the network. */
public enum CarSkin {
    RED("vehicles/red-car.png", "Red"),
    WHITE("vehicles/white-car.png", "White"),
    GREEN("vehicles/green-car.png", "Green"),
    PURPLE("vehicles/purple-car.png", "Purple");

    public final String path;
    public final String displayName;

    CarSkin(String path, String displayName) {
        this.path = path;
        this.displayName = displayName;
    }

    /** The car for a network index; unknown numbers fall back to red. */
    public static CarSkin fromIndex(int index) {
        CarSkin[] all = values();
        return index >= 0 && index < all.length ? all[index] : RED;
    }
}
