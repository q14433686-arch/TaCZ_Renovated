package net.minecraft.nbt;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
public final class ListTag implements Tag, Iterable<Tag> {
    private final List<Tag> values = new ArrayList<>();
    public boolean add(Tag value) { return values.add(value); }
    public boolean isEmpty() { return values.isEmpty(); }
    public int size() { return values.size(); }
    public Tag get(int index) { return values.get(index); }
    @Override public Iterator<Tag> iterator() { return values.iterator(); }
}
