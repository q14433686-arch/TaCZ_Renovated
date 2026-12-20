package net.minecraft.world.entity;
import java.util.*;
public class Entity { private final UUID id=UUID.randomUUID(); public int getId(){return 1;} public UUID getUUID(){return id;} public boolean isRemoved(){return false;} public Random getRandom(){return new Random(1);} public net.minecraft.client.multiplayer.ClientLevel level(){return new net.minecraft.client.multiplayer.ClientLevel();} }
