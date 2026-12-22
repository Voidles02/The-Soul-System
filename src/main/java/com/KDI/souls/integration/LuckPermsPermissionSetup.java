package com.KDI.souls.integration;

import com.KDI.souls.SoulsPlugin;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.PermissionNode;

import java.util.List;
import java.util.Map;

public final class LuckPermsPermissionSetup {
    private LuckPermsPermissionSetup() {
    }

    public static void configure(SoulsPlugin plugin) {
        LuckPerms luckPerms;
        try {
            luckPerms = LuckPermsProvider.get();
        } catch (IllegalStateException exception) {
            plugin.getLogger().warning("LuckPerms is enabled but its API is unavailable; skipping Souls group setup.");
            return;
        }

        List<String> playerPermissions = List.of(
                "souls.use", "souls.pay", "souls.performance", "souls.altar", "souls.shrine");
        List<String> staffPermissions = List.of(
                "souls.use", "souls.pay", "souls.performance", "souls.altar", "souls.shrine", "souls.admin");
        Map.ofEntries(
                Map.entry("default", playerPermissions),
                Map.entry("player", playerPermissions),
                Map.entry("member", playerPermissions),
                Map.entry("moderator", staffPermissions),
                Map.entry("mod", staffPermissions),
                Map.entry("admin", staffPermissions),
                Map.entry("administrator", staffPermissions),
                Map.entry("owner", staffPermissions)).forEach((groupName, permissions) ->
                luckPerms.getGroupManager().loadGroup(groupName).thenAccept(optionalGroup -> {
                    if (!plugin.isEnabled()) {
                        return;
                    }
                    if (optionalGroup.isEmpty()) {
                        plugin.getLogger().fine("LuckPerms group '" + groupName
                                + "' was not found; skipping Souls permission setup.");
                        return;
                    }
                    Group group = optionalGroup.get();
                    boolean changed = false;
                    for (String permission : permissions) {
                        boolean explicitlyConfigured = group.getNodes(NodeType.PERMISSION).stream()
                                .anyMatch(node -> node.getPermission().equalsIgnoreCase(permission));
                        if (!explicitlyConfigured) {
                            changed |= group.data().add(PermissionNode.builder(permission).build()).wasSuccessful();
                        }
                    }
                    if (changed && plugin.isEnabled()) {
                        luckPerms.getGroupManager().saveGroup(group).exceptionally(error -> {
                            if (plugin.isEnabled()) {
                                plugin.getLogger().warning("Could not save Souls permissions for LuckPerms group '"
                                        + groupName + "': " + error.getMessage());
                            }
                            return null;
                        });
                    }
                }).exceptionally(error -> {
                    if (plugin.isEnabled()) {
                        plugin.getLogger().warning("Could not check LuckPerms group '" + groupName
                                + "' for Souls permissions: " + error.getMessage());
                    }
                    return null;
                }));
        plugin.getLogger().info("LuckPerms detected; checking existing default and staff groups for Souls permissions.");
    }
}