package ru.inversion.dataset.fx;

import javafx.collections.ObservableListBase;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Synchronous, caller-thread notifications. Not thread-safe. Use one exclusive
 * owner with an external happens-before handoff. Detach or stop all readers
 * (including FX bindings and transforms) before suspended edits and resync
 * externally after resume. Suspension only suppresses events, without replay.
 * Listeners and operation callbacks must not mutate this list.
 * Inherited views route edits through this list. Element-wise view operations
 * may publish separately and repeated interior removals may be quadratic.
 */
public final class DataSetObservableList<E> extends ObservableListBase<E> implements RandomAccess {
    private final ArrayList<E> rows = new ArrayList<>();
    private boolean suspended;
    private boolean publishing;

    public boolean isSuspended() { return suspended; }
    public boolean isPublishing() { return publishing; }

    public void suspend() {
        if (publishing || suspended) throw new IllegalStateException();
        suspended = true;
    }

    public void resume() {
        if (publishing || !suspended) throw new IllegalStateException();
        suspended = false;
    }

    private boolean observing() {
        return !suspended && hasListeners();
    }

    private void publish(Runnable describe) {
        beginChange();
        try {
            describe.run();
        } finally {
            publishing = true;
            try {
                endChange();
            } finally {
                publishing = false;
            }
        }
    }

    public void refreshRow(int index) {
        Objects.checkIndex(index, size());
        if (observing()) publish(() -> nextUpdate(index));
    }

    @Override public E get(int index) { return rows.get(index); }
    @Override public int size() { return rows.size(); }

    @Override
    public E set(int index, E value) {
        E old = rows.set(index, value);
        if (observing()) publish(() -> nextSet(index, old));
        return old;
    }

    @Override
    public void add(int index, E value) {
        rows.add(index, value);
        modCount++;
        if (observing()) publish(() -> nextAdd(index, index + 1));
    }

    @Override
    public boolean addAll(Collection<? extends E> values) {
        return addAll(size(), values);
    }

    @Override
    public boolean addAll(int index, Collection<? extends E> values) {
        int before = size();
        if (!rows.addAll(index, values)) return false;
        modCount++;
        if (observing()) publish(() -> nextAdd(index, index + size() - before));
        return true;
    }

    @Override
    public E remove(int index) {
        E old = rows.remove(index);
        modCount++;
        if (observing()) publish(() -> nextRemove(index, old));
        return old;
    }

    @Override
    protected void removeRange(int from, int to) {
        List<E> range = rows.subList(from, to);
        if (range.isEmpty()) return;
        var removed = observing() ? new ArrayList<>(range) : null;
        range.clear();
        modCount++;
        if (removed != null) publish(() -> nextRemove(from, removed));
    }

    @Override
    public boolean setAll(Collection<? extends E> values) {
        // Materialize first because values may be a view of this list.
        var incoming = new ArrayList<E>(values);
        if (isEmpty()) return addAll(incoming);
        if (incoming.isEmpty()) {
            clear();
            return true;
        }
        var old = observing() ? new ArrayList<>(rows) : null;
        rows.ensureCapacity(incoming.size());
        rows.clear();
        rows.addAll(incoming);
        modCount++;
        if (old != null) publish(() -> nextReplace(0, size(), old));
        return true;
    }

    @Override
    public boolean removeAll(Collection<?> values) {
        return removeIf(values::contains);
    }

    @Override
    public boolean retainAll(Collection<?> values) {
        Objects.requireNonNull(values);
        return removeIf(value -> !values.contains(value));
    }

    @Override
    public boolean removeIf(Predicate<? super E> filter) {
        Objects.requireNonNull(filter);
        if (!observing()) {
            if (!rows.removeIf(filter)) return false;
            modCount++;
            return true;
        }
        // ArrayList evaluates the predicate before compacting.
        var positions = new BitSet();
        var removed = new ArrayList<E>();
        int[] cursor = {0};
        boolean changed = rows.removeIf(value -> {
            int index = cursor[0]++;
            if (!filter.test(value)) return false;
            positions.set(index);
            removed.add(value);
            return true;
        });
        if (!changed) return false;
        modCount++;
        publish(() -> {
            int n = 0;
            for (int i = positions.nextSetBit(0); i >= 0; i = positions.nextSetBit(i + 1)) {
                nextRemove(i - n, removed.get(n));
                n++;
            }
        });
        return true;
    }

    @Override
    public void replaceAll(UnaryOperator<E> operator) {
        Objects.requireNonNull(operator);
        if (isEmpty()) return;
        var replacements = new ArrayList<E>(size());
        for (E value : rows) replacements.add(operator.apply(value));
        var old = observing() ? new ArrayList<>(rows) : null;
        Collections.copy(rows, replacements);
        modCount++;
        if (old != null) publish(() -> nextReplace(0, size(), old));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void sort(Comparator<? super E> comparator) {
        if (size() < 2) return;
        // Stable sort of original indices distinguishes repeated references.
        Comparator<? super E> order = comparator != null ? comparator
                : (a, b) -> ((Comparable<? super E>) a).compareTo(b);
        Integer[] indices = new Integer[size()];
        Arrays.setAll(indices, i -> i);
        Arrays.sort(indices, (a, b) -> order.compare(rows.get(a), rows.get(b)));
        int[] permutation = observing() ? new int[size()] : null;
        var sorted = new ArrayList<E>(size());
        boolean moved = false;
        for (int i = 0; i < indices.length; i++) {
            int original = indices[i];
            moved |= original != i;
            sorted.add(rows.get(original));
            if (permutation != null) permutation[original] = i;
        }
        if (!moved) return;
        Collections.copy(rows, sorted);
        modCount++;
        if (permutation != null) publish(() -> nextPermutation(0, size(), permutation));
    }
}
