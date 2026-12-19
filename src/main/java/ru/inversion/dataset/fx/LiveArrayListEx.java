package ru.inversion.dataset.fx;

import javafx.application.Platform;
import org.reactfx.Subscription;
import org.reactfx.collection.ListChangeAccumulator;
import org.reactfx.collection.LiveListBase;
import org.reactfx.collection.ProperLiveList;
import org.reactfx.collection.QuasiListChange;
import org.reactfx.collection.QuasiListModification;

import java.util.*;
import java.util.function.Function;

/**
 * by org.reactfx.collection.LiveArrayList
 */
public final class LiveArrayListEx<E> extends LiveListBase<E> {

    static private Function<Integer, List<?>> g_defaultListFactory = new Function<Integer, List<?>>() {
        @Override
        public List<?> apply( Integer size ) {
            return size == null || size == 0 ? new ArrayList<>() : new ArrayList<>(size);
        }
    };

    public static void setDefaultListFactory( Function<Integer, List<?>> factory ) {

        if( factory == null )
            throw new IllegalArgumentException("'factory' is null");

        g_defaultListFactory = factory;
    }

    private List<E> list;

    public LiveArrayListEx( ) {
        this.list = (List< E >)g_defaultListFactory.apply(0);
    }

    @Override
    public void fireModification( QuasiListModification< ? extends E > mod )
    {
        publish(mod.asListChange());
    }

    private boolean publishing;

    boolean isPublishing() {
        return publishing;
    }

    private void publish(QuasiListChange<? extends E> change) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> publish(change));
            return;
        }
        boolean previous = publishing;
        publishing = true;
        try {
            notifyObservers(change);
        } finally {
            publishing = previous;
        }
    }

    @Override
    public int size() {
        return list.size();
    }

    @Override
    public E get(int index) {
        return list.get(index);
    }

    @Override
    public E set(int index, E element) {
        E replaced = list.set(index, element);
        fireElemReplacement(index, replaced);
        return replaced;
    }

    @Override
    public boolean setAll(Collection<? extends E> c) {
        List<E> removed = list;
        List<E> replacement = (List<E>) g_defaultListFactory.apply(c.size());
        replacement.addAll(c);
        list = replacement;
        fireContentReplacement(removed);
        return true;
    }

    @SafeVarargs
    @Override
    public final boolean setAll(E... elems) {
        return setAll(Arrays.asList(elems));
    }

    @Override
    public void add(int index, E element) {
        list.add(index, element);
        fireElemInsertion(index);
    }

    @Override
    public boolean add(E e) {
        add(size(), e);
        return true;
    }

    @Override
    public boolean addAll(int index, Collection<? extends E> c) {
        int before = size();
        if (!list.addAll(index, c)) return false;
        fireRangeInsertion(index, size() - before);
        return true;
    }

    @Override
    public boolean addAll(Collection<? extends E> c) {
        return addAll(size(), c);
    }

    @SafeVarargs
    @Override
    public final boolean addAll(E... elems) {
        return addAll(Arrays.asList(elems));
    }

    @Override
    public E remove(int index) {
        E removed = list.remove(index);
        fireElemRemoval(index, removed);
        return removed;
    }

    @Override
    public void remove(int from, int to) {
        List<E> sublist = list.subList(from, to);
        List<E> removed = new ArrayList<>(sublist);
        sublist.clear();
        fireRemoveRange(from, removed);
    }

    @Override
    public boolean remove(Object o) {
        int i = list.indexOf(o);
        if(i != -1) {
            remove(i);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        return filter(c, false);
    }

    @SafeVarargs
    @Override
    public final boolean removeAll(E... elems) {
        return removeAll(Arrays.asList(elems));
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        return filter(c, true);
    }

    private boolean filter(Collection<?> c, boolean retain) {
        Objects.requireNonNull(c);
        ListChangeAccumulator<E> acc = new ListChangeAccumulator<E>();
        for(int i = size() - 1; i >= 0; --i) {
            E elem = list.get(i);
            if(c.contains(elem) != retain) {
                list.remove(i);
                acc.add(ProperLiveList.elemRemoval(i, elem));
            }
        }
        if(acc.isEmpty()) {
            return false;
        } else {
            publish(acc.fetch());
            return true;
        }
    }

    @SafeVarargs
    @Override
    public final boolean retainAll(E... elems) {
        return retainAll(Arrays.asList(elems));
    }

    @Override
    public void clear() {
        setAll(Collections.emptyList());
    }

    @Override
    protected Subscription observeInputs() {
        return Subscription.EMPTY;
    }
}
