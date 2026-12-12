package cn.sh1rocu.tacz.compat.meshloader.core;
import cn.sh1rocu.tacz.compat.meshloader.api.IPolyMeshBone;
import com.tacz.guns.client.model.bedrock.BedrockModel;
import java.util.List;
public class BedrockPartBoneAdapter implements IPolyMeshBone {
    public BedrockPartBoneAdapter(BedrockModel.Part part) {}
    public String getName(){return "part";} public float getPivotX(){return 0;} public float getPivotY(){return 0;}
    public float getPivotZ(){return 0;} public float getRotX(){return 0;} public float getRotY(){return 0;}
    public float getRotZ(){return 0;} public boolean isVisible(){return true;} public List<IPolyMeshBone> getChildren(){return List.of();}
}
