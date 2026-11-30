package com.tacz.guns.resource.pojo.data.gun;
import com.google.gson.annotations.SerializedName;
public class GunReloadData {
 @SerializedName("type") public FeedType type=FeedType.MAGAZINE;
 @SerializedName("infinite") public boolean infinite;
 public FeedType getType(){return type;} public boolean isInfinite(){return infinite;}
}
