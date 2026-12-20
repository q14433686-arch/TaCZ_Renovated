package com.tacz.guns.client.tuning;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import net.minecraft.resources.Identifier;
import java.util.UUID;
/** Account persistence and gun-stack lookup are substitutes, not disk or game integration. */
public final class TuningProfiles {
    private static final UUID ACCOUNT = UUID.fromString("751e088a-2179-47da-aa32-7a74fe5db383");
    private static TuningProfile current = new TuningProfile();
    public static void reset() { current = new TuningProfile(); }
    public static UUID account() { return ACCOUNT; }
    public static TuningProfile current() { return current; }
    public static String type(Identifier gun) { return TimelessAPI.getClientGunIndex(gun).map(ClientGunIndex::getType).orElse(null); }
    public static TuningValues forStack(Object stack) { return current.base(); }
    public static boolean save(UUID owner, TuningProfile profile) {
        if (!ACCOUNT.equals(owner)) return false;
        current = profile.copy();
        return true;
    }
}
