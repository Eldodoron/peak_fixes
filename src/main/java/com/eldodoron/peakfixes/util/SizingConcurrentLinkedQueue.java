package com.eldodoron.peakfixes.util;

import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

/**
 * {@link ConcurrentLinkedQueue} subclass that tracks an approximate O(1) element count
 * via an {@link AtomicInteger}, avoiding full O(N) linked-list traversals on {@link #size()}.
 */
public class SizingConcurrentLinkedQueue<E> extends ConcurrentLinkedQueue<E> {
    private final AtomicInteger size = new AtomicInteger(0);

    @Override
    public boolean offer(E e) {
        boolean added = super.offer(e);
        if (added) {
            size.incrementAndGet();
        }
        return added;
    }

    @Override
    public boolean addAll(Collection<? extends E> c) {
        boolean modified = false;
        for (E element : c) {
            if (offer(element)) {
                modified = true;
            }
        }
        return modified;
    }

    @Override
    public E poll() {
        E item = super.poll();
        if (item != null) {
            size.decrementAndGet();
        }
        return item;
    }

    @Override
    public boolean remove(Object o) {
        boolean removed = super.remove(o);
        if (removed) {
            size.decrementAndGet();
        }
        return removed;
    }

    @Override
    public void clear() {
        while (poll() != null) {
            // Drain via poll() so the counter stays synchronized with removals.
        }
    }

    @Override
    public boolean removeIf(Predicate<? super E> filter) {
        Objects.requireNonNull(filter);
        boolean removedAny = false;
        for (E element : this) {
            if (filter.test(element) && super.remove(element)) {
                size.decrementAndGet();
                removedAny = true;
            }
        }
        return removedAny;
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c);
        return removeIf(c::contains);
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        Objects.requireNonNull(c);
        return removeIf(e -> !c.contains(e));
    }

    @Override
    public Iterator<E> iterator() {
        Iterator<E> delegate = super.iterator();
        return new Iterator<>() {
            private E lastReturned = null;
            private boolean canRemove = false;

            @Override
            public boolean hasNext() {
                return delegate.hasNext();
            }

            @Override
            public E next() {
                E next = delegate.next();
                lastReturned = next;
                canRemove = true;
                return next;
            }

            @Override
            public void remove() {
                if (!canRemove) {
                    throw new IllegalStateException();
                }
                E target = lastReturned;
                lastReturned = null;
                canRemove = false;
                if (SizingConcurrentLinkedQueue.super.remove(target)) {
                    size.decrementAndGet();
                }
            }
        };
    }

    @Override
    public int size() {
        return Math.max(0, size.get());
    }
}
