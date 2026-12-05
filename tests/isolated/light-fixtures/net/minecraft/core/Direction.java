package net.minecraft.core;
public enum Direction {
 DOWN(0,-1,0,0),UP(0,1,0,0),NORTH(0,0,-1,2),SOUTH(0,0,1,0),WEST(-1,0,0,1),EAST(1,0,0,3);
 private final int x,y,z,id; Direction(int x,int y,int z,int id){this.x=x;this.y=y;this.z=z;this.id=id;}
 public int getStepX(){return x;} public int getStepY(){return y;} public int getStepZ(){return z;} public int get2DDataValue(){return id;}
}
