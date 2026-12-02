package fixture;

import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.Identifier;
import java.util.Map;

/** Compiled against the frozen old signature, then run with production classes first. */
public final class LegacyBuiltInAddon {
    public static void main(String[] args) {
        GunData data = new GunData();
        Map<AttachmentType, Identifier> displays = data.getBuiltInAttachments();
        Identifier scope = Identifier.parse("fixture:legacy_scope");
        displays.put(AttachmentType.SCOPE, scope);
        if (!scope.equals(displays.get(AttachmentType.SCOPE))) throw new AssertionError("legacy put/get");
        if (!scope.equals(data.getBuiltInAttachments().remove(AttachmentType.SCOPE)) || !displays.isEmpty()) {
            throw new AssertionError("legacy remove");
        }
        System.out.println("Old compiled built-in-display addon linked to the production GunData API");
    }
}
