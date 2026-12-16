package org.dreeam.leaf.command.subcommands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.dreeam.leaf.command.LeafCommand;
import org.dreeam.leaf.command.PermissionedLeafSubcommand;
import org.dreeam.leaf.util.DoubleDiagnostics;
import org.bukkit.command.CommandSender;
import org.bukkit.permissions.PermissionDefault;

public final class DiagnosticsCommand extends PermissionedLeafSubcommand {

    public static final String LITERAL_ARGUMENT = "diagnostics";
    public static final String PERM = LeafCommand.BASE_PERM + "." + LITERAL_ARGUMENT;

    public DiagnosticsCommand() {
        super(PERM, PermissionDefault.OP);
    }

    @Override
    public boolean execute(final CommandSender sender, final String subCommand, final String[] args) {
        sender.sendMessage(Component.text(DoubleDiagnostics.snapshot().toSummary(), NamedTextColor.GRAY));
        return true;
    }
}
