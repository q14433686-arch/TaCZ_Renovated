package com.tacz.guns.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.junit.jupiter.api.Test;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RootCommandRequirementTest {
    @Test
    void rootRequirementUsesPermissionProviderCheckAcceptedByCommandBox() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        RootCommand.register(dispatcher);
        CommandNode<CommandSourceStack> root = dispatcher.getRoot().getChild("tacz");
        assertNotNull(root);
        Predicate<CommandSourceStack> requirement = root.getRequirement();
        PermissionProviderCheck<?> providerCheck = assertInstanceOf(PermissionProviderCheck.class, requirement);
        PermissionProviderCheck<PermissionSetSupplier> check = providerCheck.cast();
        assertTrue(check.test(() -> PermissionSet.ALL_PERMISSIONS));
        assertFalse(check.test(() -> PermissionSet.NO_PERMISSIONS));
        // Repro of the 26.4 world-load crash: CommandBox rejects arbitrary predicates.
        assertDoesNotThrow(() -> SuggestionBox.fromFullTree(dispatcher));
    }
}