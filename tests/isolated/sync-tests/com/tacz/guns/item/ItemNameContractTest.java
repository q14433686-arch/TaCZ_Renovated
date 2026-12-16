package com.tacz.guns.item;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static com.tacz.guns.item.ItemNameFixture.*;
import static org.junit.jupiter.api.Assertions.*;

/** Production getName methods against index/component substitutes, not a dedicated server test. */
class ItemNameContractTest {
    private static final ItemStack STACK = new ItemStack(new Identifier("pack:example"));
    private static final String NO_NAME = "custom.tacz.error.no_name";

    private record Case(String kind, BaseItem item, Consumer<Optional<Index>> setIndex) {}

    private static List<Case> cases() {
        return List.of(
                new Case("gun", new Gun(), value -> TimelessAPI.gun = value),
                new Case("ammo", new Ammo(), value -> TimelessAPI.ammo = value),
                new Case("attachment", new Attachment(), value -> TimelessAPI.attachment = value),
                new Case("table", new Table(), value -> TimelessAPI.block = value));
    }

    @Test void allFourPreserveNonblankTranslationKeysAndUseTheItemId() {
        for (Case test : cases()) {
            test.setIndex.accept(Optional.of(new Index(new Pojo(" pack.example.name "))));
            TimelessAPI.requestedId = null;
            assertEquals(" pack.example.name ", test.item.getName(STACK).key(), test.kind);
            assertEquals(STACK.id(), TimelessAPI.requestedId, test.kind);
        }
    }

    @Test void allFourReportMissingOrWhitespaceOnlyNames() {
        for (Case test : cases()) {
            for (String name : Arrays.asList(null, "", " \t\n", "\u2003")) {
                test.setIndex.accept(Optional.of(new Index(new Pojo(name))));
                assertEquals(NO_NAME, test.item.getName(STACK).key(), test.kind + ": " + name);
            }
        }
    }

    @Test void allFourRetainParentFallbackWhenNoIndexExists() {
        for (Case test : cases()) {
            test.setIndex.accept(Optional.empty());
            assertEquals("fixture.parent", test.item.getName(STACK).key(), test.kind);
        }
    }

    @Test void allFourRetainParentFallbackForAnIndexWithoutPojo() {
        for (Case test : cases()) {
            test.setIndex.accept(Optional.of(new Index(null)));
            assertEquals("fixture.parent", test.item.getName(STACK).key(), test.kind);
        }
    }
}
