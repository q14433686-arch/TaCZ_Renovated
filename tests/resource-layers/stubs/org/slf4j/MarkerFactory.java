package org.slf4j;
public final class MarkerFactory {
    private static final Marker MARKER = new Marker() {};
    public static Marker getMarker(String name) { return MARKER; }
}
