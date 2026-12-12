package org.slf4j;
public final class MarkerFactory {
    public static Marker getMarker(String name) { return new Marker() {}; }
}
