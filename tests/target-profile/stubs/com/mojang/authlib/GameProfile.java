package com.mojang.authlib;

import java.util.Map;
import java.util.UUID;

public record GameProfile(UUID id, String name, Map<String, Object> properties) {
}
