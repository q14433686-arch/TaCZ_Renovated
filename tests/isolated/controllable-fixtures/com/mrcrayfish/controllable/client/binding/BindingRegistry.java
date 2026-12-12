package com.mrcrayfish.controllable.client.binding;
import java.util.*;
public final class BindingRegistry {
    public final Map<String, ButtonBinding> values = new LinkedHashMap<>();
    public void register(ButtonBinding binding) { values.putIfAbsent(binding.name, binding); }
}
