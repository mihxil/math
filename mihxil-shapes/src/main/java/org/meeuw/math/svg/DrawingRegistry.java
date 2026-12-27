/*
 *  Copyright 2026 Michiel Meeuwissen
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.meeuw.math.svg;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which drawing to use for which kind of shape: the documents use it to draw any figure or solid (like
 * {@link org.meeuw.math.svg.dim2.SVGFiguresDocument#addFigure} and
 * {@link org.meeuw.math.svg.dim3.SVGSolidsDocument#addSolid}). A shape is drawn by the drawing registered for its own
 * class, or else for the nearest class or interface it extends or implements.
 *
 * @param <D> what a drawing is
 * @since 1.1
 */
public final class DrawingRegistry<D> {

    private final Class<?> shapes;

    private final Map<Class<?>, D> drawings = new ConcurrentHashMap<>();

    /**
     * @param shapes the class or interface of all shapes that can be registered
     */
    public DrawingRegistry(Class<?> shapes) {
        this.shapes = shapes;
    }

    /**
     * Registers how to draw a kind of shape.
     *
     * @param type the class or interface of the shapes
     * @param drawing how to draw them; it replaces the drawing registered for the type before, if any
     * @throws IllegalArgumentException if the type is not a kind of the shapes of this registry
     */
    public void register(Class<?> type, D drawing) {
        if (!shapes.isAssignableFrom(type)) {
            throw new IllegalArgumentException(type + " is not a " + shapes.getSimpleName());
        }
        drawings.put(type, drawing);
    }

    /**
     * The drawing registered for the class, or for the nearest class or interface it extends or implements.
     */
    public Optional<D> get(Class<?> type) {
        Deque<Class<?>> todo = new ArrayDeque<>(List.of(type));
        Set<Class<?>> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            Class<?> c = todo.poll();
            if (!seen.add(c)) {
                continue;
            }
            D drawing = drawings.get(c);
            if (drawing != null) {
                return Optional.of(drawing);
            }
            if (c.getSuperclass() != null) {
                todo.add(c.getSuperclass());
            }
            todo.addAll(List.of(c.getInterfaces()));
        }
        return Optional.empty();
    }
}
