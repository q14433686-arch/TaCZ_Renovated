package net.minecraft.client.gui.navigation;
import org.joml.Matrix3x2f;
public record ScreenRectangle(int x, int y, int width, int height) {
    public ScreenRectangle transformMaxBounds(Matrix3x2f pose) { return this; }
    public ScreenRectangle intersection(ScreenRectangle other) {
        int left=Math.max(x,other.x), top=Math.max(y,other.y), right=Math.min(x+width,other.x+other.width), bottom=Math.min(y+height,other.y+other.height);
        return left >= right || top >= bottom ? null : new ScreenRectangle(left,top,right-left,bottom-top);
    }
}
