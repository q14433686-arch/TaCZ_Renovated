package com.mrcrayfish.controllable.client.input;
import java.util.*;
public final class Controller {
    public final Set<Integer> down = new HashSet<>();
    public final List<String> rumbles = new ArrayList<>();
    public boolean isButtonPressed(int button) { return down.contains(button); }
    public boolean rumble(float low, float high, int time) { rumbles.add(low + ":" + high + ":" + time); return true; }
}
