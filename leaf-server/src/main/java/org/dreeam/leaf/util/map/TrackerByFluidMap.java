package org.dreeam.leaf.util.map;

import it.unimi.dsi.fastutil.objects.AbstractObjectSet;
import it.unimi.dsi.fastutil.objects.AbstractReference2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.NoSuchElementException;
import java.util.Objects;

@NullMarked
public final class TrackerByFluidMap extends AbstractReference2ObjectMap<TagKey<Fluid>, EntityFluidInteraction.Tracker> {
    private EntityFluidInteraction.@Nullable Tracker water = null;
    private EntityFluidInteraction.@Nullable Tracker lava = null;

    @Override
    public int size() {
        return (this.water == null ? 0 : 1) + (this.lava == null ? 0 : 1);
    }

    @Override
    public ObjectSet<Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker>> reference2ObjectEntrySet() {
        return new EntrySet();
    }

    @Override
    public EntityFluidInteraction.@Nullable Tracker get(Object k) {
        return k == FluidTags.WATER ? water : k == FluidTags.LAVA ? lava : null;
    }

    @Override
    public EntityFluidInteraction.@Nullable Tracker put(TagKey<Fluid> k, EntityFluidInteraction.Tracker v) {
        if (k == FluidTags.WATER) {
            EntityFluidInteraction.Tracker prev = this.water;
            this.water = v;
            return prev;
        } else if (k == FluidTags.LAVA) {
            EntityFluidInteraction.Tracker prev = this.lava;
            this.lava = v;
            return prev;
        }
        return null;
    }

    @Override
    public void clear() {
        this.water = null;
        this.lava = null;
    }

    public void init() {
        this.water = new EntityFluidInteraction.Tracker();
        this.lava = new EntityFluidInteraction.Tracker();
    }

    public void reset() {
        if (this.water != null) {
            this.water.reset();
        }
        if (this.lava != null) {
            this.lava.reset();
        }
    }

    private final class EntrySet extends AbstractObjectSet<Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker>> {
        @Override
        public ObjectIterator<Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker>> iterator() {
            return new EntryIterator();
        }

        @Override
        public int size() {
            return TrackerByFluidMap.this.size();
        }

        @Override
        public boolean contains(Object o) {
            if (!(o instanceof Entry<?, ?> entry)) {
                return false;
            }
            Object key = entry.getKey();
            if (key == FluidTags.WATER) {
                return Objects.equals(entry.getValue(), water) && water != null;
            } else if (key == FluidTags.LAVA) {
                return Objects.equals(entry.getValue(), lava) && lava != null;
            }
            return false;
        }

        @Override
        public boolean remove(final Object o) {
            if (!(o instanceof Entry<?, ?> entry)) {
                return false;
            }
            Object key = entry.getKey();
            if (key == FluidTags.WATER) {
                if (water == null || !Objects.equals(entry.getValue(), water)) {
                    return false;
                }
                water = null;
                return true;
            } else if (key == FluidTags.LAVA) {
                if (lava == null || !Objects.equals(entry.getValue(), lava)) {
                    return false;
                }
                lava = null;
                return true;
            }
            return false;
        }
    }

    private final class EntryIterator implements ObjectIterator<Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker>> {
        private int index = 0;
        private @Nullable TagKey<Fluid> lastKey;
        @Nullable
        private Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker> entry = null;

        @Override
        public boolean hasNext() {
            if (index == 0 && water != null) {
                return true;
            } else {
                return (index == 0 || index == 1) && lava != null;
            }
        }

        @Override
        public Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker> next() {
            if (index == 0 && water != null) {
                index = 1;
                lastKey = FluidTags.WATER;
                return entry = new TrackerEntry(FluidTags.WATER, water);
            } else if ((index == 0 || index == 1) && lava != null) {
                index = 2;
                lastKey = FluidTags.LAVA;
                return entry = new TrackerEntry(FluidTags.LAVA, lava);
            } else {
                throw new NoSuchElementException();
            }
        }

        @Override
        public void remove() {
            if (lastKey == null || entry == null) {
                throw new IllegalStateException();
            }
            TagKey<Fluid> key = lastKey;
            EntityFluidInteraction.Tracker value = entry.getValue();
            if (key == FluidTags.WATER) {
                if (water == value) {
                    water = null;
                }
            } else if (key == FluidTags.LAVA) {
                if (lava == value) {
                    lava = null;
                }
            }
            lastKey = null;
            entry = null;
        }
    }

    private final class TrackerEntry implements Entry<TagKey<Fluid>, EntityFluidInteraction.Tracker> {
        private final TagKey<Fluid> key;
        private EntityFluidInteraction.Tracker value;

        public TrackerEntry(TagKey<Fluid> key, EntityFluidInteraction.Tracker value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public TagKey<Fluid> getKey() {
            return key;
        }

        @Override
        public EntityFluidInteraction.Tracker getValue() {
            return this.value;
        }

        @Override
        public EntityFluidInteraction.Tracker setValue(EntityFluidInteraction.Tracker value) {
            EntityFluidInteraction.Tracker prev = this.value;
            if (key == FluidTags.WATER) {
                if (water == this.value) {
                    water = value;
                }
            } else if (lava == this.value) {
                lava = value;
            }
            this.value = value;
            return prev;
        }
    }
}
