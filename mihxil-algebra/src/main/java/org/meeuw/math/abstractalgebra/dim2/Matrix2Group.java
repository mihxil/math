/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.math.abstractalgebra.dim2;

import java.util.Random;

import org.meeuw.math.Equivalence;
import org.meeuw.math.Singleton;
import org.meeuw.math.abstractalgebra.*;

/**
 * @author Michiel Meeuwissen
 * @since 0.14
 * @see org.meeuw.math.abstractalgebra.linear.GeneralLinearGroup
 * @see RingMatrix2Group
 */
@Singleton
public class Matrix2Group extends AbstractAlgebraicStructure<Matrix2>
    implements Ring<Matrix2> {

    public static final Matrix2Group INSTANCE = new Matrix2Group();

    private final Matrix2 zero = new Matrix2(new double[][] {
        {0, 0},
        {0, 0}
    });

    private final Matrix2 one = new Matrix2(new double[][] {
        {1, 0},
        {0, 1}
    });

    @FunctionalInterface
    public interface DoubleEquivalence {
        boolean test(double t, double u);
    }

    final ThreadLocal<DoubleEquivalence> doubleEquivalence = ThreadLocal.withInitial(() -> (t, u) -> t == u);


    private Matrix2Group() {
        super(Matrix2.class);
    }

    @Override
    public Matrix2 zero() {
        return zero;
    }

    @Override
    public Matrix2 one() {
        return one;
    }

     @Override
    public Matrix2 nextRandom(Random r) {
        return new Matrix2(new double[][]{
            {r.nextDouble(), r.nextDouble()},
            {r.nextDouble(), r.nextDouble()}
        });
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.C;
    }

    @Override
    public Equivalence<Matrix2> getEquivalence() {
        return (m1, m2 ) -> {
            DoubleEquivalence equivalence = this.doubleEquivalence.get();
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 2; j++) {
                    if (!equivalence.test(m1.values[i][j], m2.values[i][j])) {
                        return false;
                    }
                }
            }
            return true;
        };
    }

    public void setDoubleEquivalence(DoubleEquivalence doubleEquivalence) {
        this.doubleEquivalence.set(doubleEquivalence);
    }
    public void clearDoubleEquivalence() {
        this.doubleEquivalence.remove();
    }
}
