package org.dreeam.leaf.util;

import java.util.Arrays;

public final class KDTree3D {

    private static final double[] EMPTY_DOUBLES = {};
    private static final int[] EMPTY_INTS = {};
    private static final boolean[] EMPTY_BOOLEANS = {};
    private static final boolean ENABLE_FMA = LeafConstants.ENABLE_FMA;

    private static final int INITIAL_CAPACITY = 8;

    /// indicate empty on [#search]
    /// indicate leaf node on [#nrl]
    private static final int SENTINEL = -1;
    private int[] stackParent = EMPTY_INTS;
    private boolean[] stackLeft = EMPTY_BOOLEANS;
    private int[] stackOffset = EMPTY_INTS;
    private int[] stackLength = EMPTY_INTS;
    private int[] stackDepth = EMPTY_INTS;
    private int[] search = EMPTY_INTS;
    /// [#SENTINEL] for leaf / right node index for internal
    private int[] nrl = EMPTY_INTS;
    // x coordinate for leaf / split for internal
    private double[] nxl = EMPTY_DOUBLES;
    // y coordinate for leaf
    private double[] nyl = EMPTY_DOUBLES;
    // z coordinate for leaf
    private double[] nzl = EMPTY_DOUBLES;
    // index for leaf
    private int[] nil = EMPTY_INTS;

    public void build(final double[][] coords, final int[] indices) {
        this.build(coords, indices, indices.length);
    }

    public void build(final double[][] coords, final int[] indices, final int length) {
        if (length < 0 || length > indices.length) {
            throw new IllegalArgumentException("length must be between 0 and indices.length");
        }
        if (length == 0 || coords.length != 3) {
            ensureSearch(0, 0);
            return;
        }
        for (int i = 0; i < length; i++) {
            indices[i] = i;
        }

        int st = 0;
        ensureConstruct(st);
        stackParent[st] = SENTINEL;
        stackLeft[st] = false;
        stackOffset[st] = 0;
        stackLength[st] = length;
        stackDepth[st] = 0;
        st++;
        int nodeLen = 0;
        while (st != 0) {
            ensureNode(nodeLen);
            final int task = --st;
            final int parent = stackParent[task];
            final boolean left = stackLeft[task];
            final int offset = stackOffset[task];
            final int taskLength = stackLength[task];
            final int depth = stackDepth[task];
            final int curr = nodeLen++;
            if (taskLength <= 1) {
                final int p = indices[offset];
                nrl[curr] = SENTINEL;
                nxl[curr] = coords[0][p];
                nyl[curr] = coords[1][p];
                nzl[curr] = coords[2][p];
                nil[curr] = p;
            } else {
                final int axis = depth % 3;
                final int med = (taskLength - 1) / 2;
                final int k = offset + med;
                final double[] coord = coords[axis];
                PartialSort.nthElement(indices, coord, offset, offset + taskLength - 1, k);

                nxl[curr] = coord[indices[k]];

                ensureConstruct(st);
                stackParent[st] = curr;
                stackLeft[st] = false;
                stackOffset[st] = offset + med + 1;
                stackLength[st] = taskLength - med - 1;
                stackDepth[st] = depth + 1;
                st++;
                ensureConstruct(st);
                stackParent[st] = curr;
                stackLeft[st] = true;
                stackOffset[st] = offset;
                stackLength[st] = med + 1;
                stackDepth[st] = depth + 1;
                st++;
            }
            if (parent != SENTINEL) {
                nrl[parent] = left ? SENTINEL : curr;
            }
        }

        ensureSearch(length, nodeLen);
    }

    private void ensureSearch(final int length, final int nodeLen) {
        if (search.length < nodeLen + 8) {
            search = new int[nodeLen + 8];
        }
        search[0] = length == 0 ? SENTINEL : 0;
    }

    private void ensureConstruct(final int st) {
        if (st + 1 < stackParent.length) {
            return;
        }
        final int newLen = stackParent.length + 2;
        final int capacity = Math.max(INITIAL_CAPACITY, newLen + (newLen >> 1));
        stackParent = Arrays.copyOf(stackParent, capacity);
        stackLeft = Arrays.copyOf(stackLeft, capacity);
        stackOffset = Arrays.copyOf(stackOffset, capacity);
        stackLength = Arrays.copyOf(stackLength, capacity);
        stackDepth = Arrays.copyOf(stackDepth, capacity);
    }

    private void ensureNode(final int preserve) {
        int length = preserve + 1;
        if (length < nrl.length) {
            return;
        }
        length += length >> 1;
        if (length < INITIAL_CAPACITY) {
            length = INITIAL_CAPACITY;
        }
        nrl = it.unimi.dsi.fastutil.ints.IntArrays.forceCapacity(nrl, length, preserve);
        nxl = it.unimi.dsi.fastutil.doubles.DoubleArrays.forceCapacity(nxl, length, preserve);
        nyl = it.unimi.dsi.fastutil.doubles.DoubleArrays.forceCapacity(nyl, length, preserve);
        nzl = it.unimi.dsi.fastutil.doubles.DoubleArrays.forceCapacity(nzl, length, preserve);
        nil = it.unimi.dsi.fastutil.ints.IntArrays.forceCapacity(nil, length, preserve);
    }

    private static double euclideanDistanceSquared(double dx, double dy, double dz) {
        return ENABLE_FMA
            ? Math.fma(dz, dz, Math.fma(dy, dy, dx * dx))
            : dx * dx + dy * dy + dz * dz;
    }

    public static double nearestSqrSinglePoint(final double tx, final double ty, final double tz, final double px, final double py, final double pz, double dist) {
        final double dx = px - tx;
        final double dy = py - ty;
        final double dz = pz - tz;
        return Math.min(dist, euclideanDistanceSquared(dx, dy, dz));
    }

    public boolean isEmpty() {
        return this.search.length == 0 || this.search[0] == SENTINEL;
    }

    public double nearestSqr(final double tx, final double ty, final double tz, double dist) {
        final int[] stack = this.search;
        final int[] nrl = this.nrl;
        final double[] nxl = this.nxl;
        final double[] nyl = this.nyl;
        final double[] nzl = this.nzl;
        if (stack.length == 0 || stack[0] == SENTINEL) {
            return Double.POSITIVE_INFINITY;
        }
        int i = 0, j = 0, curr = 0, right;
        while (true) {
            right = nrl[j];
            if (right == SENTINEL) {
                final double dx = nxl[j] - tx;
                final double dy = nyl[j] - ty;
                final double dz = nzl[j] - tz;
                dist = Math.min(dist, euclideanDistanceSquared(dx, dy, dz));
                break;
            } else {
                final int axis = curr == 2 ? 0 : curr + 1;
                final int mark = axis << 30;
                final int left = j + 1;
                final double delta = (curr == 0 ? tx : curr == 1 ? ty : tz) - nxl[j];
                final boolean push = delta * delta < dist;
                if (delta < 0.0) {
                    if (push) {
                        stack[i++] = right | mark;
                    }
                    j = left;
                } else {
                    if (push) {
                        stack[i++] = left | mark;
                    }
                    j = right;
                }
                curr = axis;
            }
        }
        while (i != 0) {
            j = stack[--i];
            final int k = j & 0x3FFF_FFFF;
            right = nrl[k];
            if (right == SENTINEL) {
                final double dx = nxl[k] - tx;
                final double dy = nyl[k] - ty;
                final double dz = nzl[k] - tz;
                dist = Math.min(dist, euclideanDistanceSquared(dx, dy, dz));
            } else {
                final int axis = j >>> 30;
                final int mark = (axis == 2 ? 0 : axis + 1) << 30;
                final int left = (k + 1) | mark;
                final double delta = (axis == 0 ? tx : axis == 1 ? ty : tz) - nxl[k];
                final boolean push = delta * delta < dist;
                if (delta < 0.0) {
                    // near = left, far = right, left first
                    if (push) {
                        stack[i++] = right | mark;
                    }
                    stack[i++] = left;
                } else {
                    // near = right, far = left, right first
                    if (push) {
                        stack[i++] = left;
                    }
                    stack[i++] = right | mark;
                }
            }
        }
        return dist;
    }

    public int nearestIdx(final double tx, final double ty, final double tz, double dist) {
        final int[] stack = this.search;
        final int[] nrl = this.nrl;
        final double[] nxl = this.nxl;
        final double[] nyl = this.nyl;
        final double[] nzl = this.nzl;
        if (stack.length == 0 || stack[0] == SENTINEL) {
            return -1;
        }
        int i = 0, j = 0, curr = 0, nearest = -1, right;
        while (true) {
            right = nrl[j];
            if (right == SENTINEL) {
                final double dx = nxl[j] - tx;
                final double dy = nyl[j] - ty;
                final double dz = nzl[j] - tz;
                final double candidate = euclideanDistanceSquared(dx, dy, dz);
                if (candidate < dist) {
                    dist = candidate;
                    nearest = nil[j];
                }
                break;
            } else {
                final int axis = curr == 2 ? 0 : curr + 1;
                final int mark = axis << 30;
                final int left = j + 1;
                final double delta = (curr == 0 ? tx : curr == 1 ? ty : tz) - nxl[j];
                final boolean push = delta * delta < dist;
                if (delta < 0.0) {
                    if (push) {
                        stack[i++] = right | mark;
                    }
                    j = left;
                } else {
                    if (push) {
                        stack[i++] = left | mark;
                    }
                    j = right;
                }
                curr = axis;
            }
        }
        while (i != 0) {
            j = stack[--i];
            final int k = j & 0x3FFF_FFFF;
            right = nrl[k];
            if (right == SENTINEL) {
                final double dx = nxl[k] - tx;
                final double dy = nyl[k] - ty;
                final double dz = nzl[k] - tz;
                final double candidate = euclideanDistanceSquared(dx, dy, dz);
                if (candidate < dist) {
                    dist = candidate;
                    nearest = nil[k];
                }
            } else {
                final int axis = j >>> 30;
                final int mark = (axis == 2 ? 0 : axis + 1) << 30;
                final int left = (k + 1) | mark;
                final double delta = (axis == 0 ? tx : axis == 1 ? ty : tz) - nxl[k];
                final boolean push = delta * delta < dist;
                if (delta < 0.0) {
                    // near = left, far = right, left first
                    if (push) {
                        stack[i++] = right | mark;
                    }
                    stack[i++] = left;
                } else {
                    // near = right, far = left, right first
                    if (push) {
                        stack[i++] = left;
                    }
                    stack[i++] = right | mark;
                }
            }
        }
        return nearest;
    }
}
