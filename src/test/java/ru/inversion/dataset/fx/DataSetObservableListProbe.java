package ru.inversion.dataset.fx;

import javafx.beans.InvalidationListener;
import javafx.collections.ListChangeListener;

import java.util.*;
import java.util.concurrent.FutureTask;
import java.util.stream.IntStream;

public final class DataSetObservableListProbe {
    private final DataSetObservableList<String> list = new DataSetObservableList<>();
    private final Thread owner = Thread.currentThread();
    private final ArrayList<String> mirror = new ArrayList<>();
    private final List<String> segments = new ArrayList<>();
    private int invalidations;
    private int changes;

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static void fails(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (type.isInstance(ex)) return;
            throw ex;
        }
        throw new AssertionError(type);
    }

    private void delivery() {
        check(Thread.currentThread() == owner && list.isPublishing() && !list.isSuspended());
        fails(IllegalStateException.class, list::suspend);
        fails(IllegalStateException.class, list::resume);
    }

    private void verify() {
        check(mirror.size() == list.size());
        for (int i = 0; i < mirror.size(); i++) check(mirror.get(i) == list.get(i));
    }

    private void listen() {
        list.addListener((InvalidationListener) source -> {
            delivery();
            invalidations++;
        });
        list.addListener((ListChangeListener<String>) change -> {
            delivery();
            changes++;
            while (change.next()) {
                int from = change.getFrom(), to = change.getTo();
                boolean add = change.wasAdded(), remove = change.wasRemoved();
                check(change.wasReplaced() == (add && remove));
                String kind;
                if (change.wasPermutated()) {
                    check(!add && !remove && !change.wasUpdated());
                    var old = new ArrayList<>(mirror);
                    var destinations = new ArrayList<Integer>();
                    for (int i = from; i < to; i++) {
                        int dest = change.getPermutation(i);
                        destinations.add(dest);
                        mirror.set(dest, old.get(i));
                    }
                    kind = "P" + destinations;
                } else if (change.wasUpdated()) {
                    check(!add && !remove);
                    kind = "U";
                } else {
                    check(add || remove);
                    kind = add ? (remove ? "R" : "A") : "D";
                }
                check(remove == !change.getRemoved().isEmpty());
                int end = from;
                for (String old : change.getRemoved()) check(mirror.get(end++) == old);
                mirror.subList(from, end).clear();
                if (add) mirror.addAll(from, change.getAddedSubList());
                segments.add(kind + from + "-" + to);
            }
            verify();
        });
    }

    private void expect(String... expected) {
        if (!segments.equals(Arrays.asList(expected))) throw new AssertionError(segments);
        int count = expected.length == 0 ? 0 : 1;
        check(invalidations == count && changes == count && !list.isPublishing());
        invalidations = changes = 0;
        segments.clear();
    }

    private void core() {
        String a = new String("a"), twin = new String("a");
        check(!list.isSuspended() && !list.isPublishing());
        fails(IllegalStateException.class, list::resume);
        list.clear();
        check(!list.addAll(List.of()) && !list.setAll(List.of()));
        fails(IndexOutOfBoundsException.class, () -> list.addAll(1, List.of()));
        fails(IndexOutOfBoundsException.class, () -> list.refreshRow(0));
        fails(NullPointerException.class, () -> list.removeIf(null));
        expect();
        check(list.addAll("b", a, twin, a));
        expect("A0-4");
        fails(IllegalArgumentException.class, () -> list.sort((x, y) -> { throw new IllegalArgumentException(); }));
        fails(IllegalArgumentException.class, () -> list.removeIf(x -> {
            if (x == twin) throw new IllegalArgumentException();
            return true;
        }));
        fails(IllegalArgumentException.class, () -> list.replaceAll(x -> {
            if (x == twin) throw new IllegalArgumentException();
            return null;
        }));
        verify();
        expect();
        list.sort(null);
        expect("P[3, 0, 1, 2]0-4");
        list.sort(null);
        expect();
        var it = list.iterator();
        list.refreshRow(2);
        expect("U2-3");
        check(list.set(0, twin) == a && it.next() == twin);
        expect("R0-1");
        list.addAll(1, Arrays.asList(null, "c"));
        expect("A1-3");
        fails(ConcurrentModificationException.class, it::next);
        check(list.removeAll("b", "c"));
        expect("D2-2", "D4-4");
        check(list.retainAll("a"));
        expect("D1-1");
        check(!list.removeIf(x -> false));
        check(!list.retainAll("a"));
        fails(IndexOutOfBoundsException.class, () -> list.set(list.size(), null));
        fails(IndexOutOfBoundsException.class, () -> list.remove(-1));
        expect();
        list.replaceAll(x -> null);
        expect("R0-3");
        list.remove(0, 2);
        expect("D0-0");
        check(list.setAll(a, twin, "b"));
        expect("R0-3");
        list.setAll(list.reversed());
        expect("R0-3");
        check(list.get(0).equals("b") && list.get(1) == twin);
        list.clear();
        expect("D0-0");
    }

    private static void edits(List<String> values) {
        check(values.addAll(Arrays.asList("x", null, "y", "x")));
        var it = values.listIterator();
        check(it.next().equals("x"));
        it.set("z");
        it.add("b");
        check(it.next() == null);
        it.remove();
        values.reversed().addFirst("a");
        values.reversed().set(1, "c");
        values.subList(1, 3).clear();
        var cursor = values.iterator();
        cursor.next();
        cursor.remove();
    }

    private void views(boolean silent) {
        var reference = new ArrayList<String>();
        edits(reference);
        edits(list);
        check(list.equals(reference));
        if (silent) expect();
        else {
            check(invalidations == 8 && changes == 8 && segments.size() == 8);
            segments.clear();
            invalidations = changes = 0;
        }
    }

    private void handoff() throws Exception {
        list.suspend();
        fails(IllegalStateException.class, list::suspend);
        fails(IndexOutOfBoundsException.class, () -> list.refreshRow(-1));
        var it = list.iterator();
        list.clear();
        fails(ConcurrentModificationException.class, it::next);
        views(true);
        list.refreshRow(0);
        list.setAll("z", "a", "b", "a");
        list.sort(null);
        check(list.equals(List.of("a", "a", "b", "z")));
        check(list.removeAll("a") && list.retainAll("z"));
        list.replaceAll(String::toUpperCase);
        check(list.equals(List.of("Z")));
        list.remove(0, 1);
        check(list.isEmpty() && list.addAll(0, List.of("one", "two")));
        check(list.set(0, null).equals("one") && list.remove(0) == null);
        check(list.removeIf("two"::equals) && list.isEmpty());
        list.setAll(List.of("old"));
        expect();
        var batch = IntStream.range(0, 100000).mapToObj(Integer::toString).toList();
        var task = new FutureTask<Void>(() -> {
            check(Thread.currentThread() != owner && list.isSuspended());
            for (int i = 0; i < 3; i++) {
                list.clear();
                check(list.addAll(batch) && list.equals(batch));
            }
            return null;
        });
        Thread worker = Thread.ofPlatform().start(task);
        worker.join();
        task.get();
        expect();
        list.resume();
        expect();
        check(list.equals(batch));
        mirror.clear();
        mirror.addAll(batch);
        list.add("new");
        expect("A100000-100001");
        list.clear();
        expect("D0-0");
        list.addAll(batch);
        expect("A0-100000");
    }

    private void listenerFailure() {
        Thread.UncaughtExceptionHandler saved = owner.getUncaughtExceptionHandler();
        var problem = new IllegalStateException();
        var errors = new ArrayList<Throwable>();
        InvalidationListener bad = source -> { throw problem; };
        try {
            owner.setUncaughtExceptionHandler((t, e) -> errors.add(e));
            list.addListener(bad);
            list.refreshRow(0);
            expect("U0-1");
            check(errors.equals(List.of(problem)));
        } finally {
            list.removeListener(bad);
            owner.setUncaughtExceptionHandler(saved);
        }
    }

    public static void main(String[] args) throws Exception {
        var probe = new DataSetObservableListProbe();
        probe.listen();
        probe.core();
        probe.views(false);
        probe.handoff();
        probe.listenerFailure();
        System.out.println("PASS core, changes, views, failures, handoff, 3 x 100000 suspended and active reload");
    }
}
