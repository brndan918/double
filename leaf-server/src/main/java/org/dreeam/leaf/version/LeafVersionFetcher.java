package org.dreeam.leaf.version;

import com.destroystokyo.paper.util.VersionFetcher;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * Compatibility-named provider retained for the pre-existing internal call site.
 *
 * <p>Double does not own a release service yet, so an in-development Double build
 * must not query or advertise Leaf's update endpoint.</p>
 */
public final class LeafVersionFetcher implements VersionFetcher {

    @Override
    public long getCacheTime() {
        return 60_000L;
    }

    @Override
    public Component getVersionMessage() {
        return Component.text("Double development build: update checks are not configured.", NamedTextColor.YELLOW);
    }
}
