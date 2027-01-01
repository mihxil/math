/*
 *  Copyright 2027 Michiel Meeuwissen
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
package org.meeuw.math.symbolic;

import java.util.*;

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.symbolic.MultivariatePolynomial.Exponents;

/**
 * Gröbner bases of the ideals of polynomials with rational coefficients, in the lexicographic order of their terms, by
 * the algorithm of Buchberger: a polynomial is in the ideal if and only if what remains of it after division by the
 * basis is zero, and, in the lexicographic order, the basis is triangular, like the rows of a matrix after Gaussian
 * elimination, so that the polynomials of a system of equations that are in the last variables only can be solved
 * first, see {@link Solver#solve(List, List, org.meeuw.math.abstractalgebra.AlgebraicStructure)}.
 * <p>
 * The pairs of polynomials whose S-polynomials are reduced are chosen by the lowest degree of the least common multiple
 * of their leading terms (the normal strategy), and are skipped by the two criteria of Buchberger: if their leading
 * terms have no variables in common, or if a third one of which the leading term divides their least common multiple has
 * been paired with both already.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Gr%C3%B6bner_basis">Wikipedia: Gröbner basis</a>
 * @see <a href="https://en.wikipedia.org/wiki/Buchberger%27s_algorithm">Wikipedia: Buchberger's algorithm</a>
 * @see <a href="https://en.wikipedia.org/wiki/Monomial_order#Lexicographic_order">Wikipedia: Monomial order,
 * Lexicographic order</a>
 * @since 1.1
 */
final class Groebner {

    /**
     * How many S-polynomials are reduced at most, before it is given up. Our choice, as the basis can be large, and
     * slow to calculate, with large coefficients.
     */
    private static final int MAX_REDUCTIONS = 2_000;

    /**
     * The lexicographic order, highest first: by the exponent of the first variable, then of the second, and so on.
     */
    static final Comparator<Exponents> LEX = (a, b) -> {
        for (int i = 0; i < a.exponents().length; i++) {
            int compared = Integer.compare(b.exponents()[i], a.exponents()[i]);
            if (compared != 0) {
                return compared;
            }
        }
        return 0;
    };

    private final int variables;

    private Groebner(int variables) {
        this.variables = variables;
    }

    /**
     * The reduced Gröbner basis, in the lexicographic order with the first variable highest, of the ideal of the
     * polynomials: monic, none of the terms of one divisible by the leading term of another, sorted by their leading
     * terms, highest first. It is {@code [1]} if the polynomials have no common zeros, and empty if they are all zero.
     *
     * @param variables how many variables the polynomials have
     * @throws UnsupportedOperationException if it takes too long, see {@link #MAX_REDUCTIONS}
     */
    static List<MultivariatePolynomial> basis(List<MultivariatePolynomial> polynomials, int variables) {
        Groebner groebner = new Groebner(variables);
        List<SortedMap<Exponents, RationalNumber>> given = new ArrayList<>();
        for (MultivariatePolynomial polynomial : polynomials) {
            SortedMap<Exponents, RationalNumber> p = groebner.lex(polynomial.terms());
            if (!p.isEmpty()) {
                given.add(p);
            }
        }
        return groebner.reduced(groebner.buchberger(given)).stream()
            .map(p -> new MultivariatePolynomial(variables, p))
            .toList();
    }

    private SortedMap<Exponents, RationalNumber> lex(Map<Exponents, RationalNumber> terms) {
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(LEX);
        terms.forEach((exponents, coefficient) -> {
            if (coefficient.signum() != 0) {
                result.put(exponents, coefficient);
            }
        });
        return result;
    }

    private record Pair(int i, int j, Exponents lcm) {
    }

    private List<SortedMap<Exponents, RationalNumber>> buchberger(List<SortedMap<Exponents, RationalNumber>> given) {
        List<SortedMap<Exponents, RationalNumber>> basis = new ArrayList<>();
        PriorityQueue<Pair> pairs = new PriorityQueue<>(Comparator.comparingInt((Pair p) -> p.lcm().degree()).thenComparing(Pair::lcm, LEX.reversed()));
        Set<Long> done = new HashSet<>();
        for (SortedMap<Exponents, RationalNumber> p : given) {
            add(basis, pairs, monic(p));
        }
        int reductions = 0;
        while (!pairs.isEmpty()) {
            Pair pair = pairs.poll();
            done.add(key(pair.i(), pair.j()));
            Exponents a = basis.get(pair.i()).firstKey();
            Exponents b = basis.get(pair.j()).firstKey();
            if (coprime(a, b) || chain(basis, pair, pairs, done)) {
                continue;
            }
            if (++reductions > MAX_REDUCTIONS) {
                throw new UnsupportedOperationException("The Gröbner basis takes too long to calculate");
            }
            SortedMap<Exponents, RationalNumber> remainder = remainder(sPolynomial(basis.get(pair.i()), basis.get(pair.j()), pair.lcm()), basis);
            if (remainder.isEmpty()) {
                continue;
            }
            if (remainder.firstKey().degree() == 0) {
                // a constant: no common zeros
                return List.of(monic(remainder));
            }
            add(basis, pairs, monic(remainder));
        }
        return basis;
    }

    private void add(List<SortedMap<Exponents, RationalNumber>> basis, PriorityQueue<Pair> pairs, SortedMap<Exponents, RationalNumber> p) {
        int n = basis.size();
        basis.add(p);
        for (int i = 0; i < n; i++) {
            pairs.add(new Pair(i, n, lcm(basis.get(i).firstKey(), p.firstKey())));
        }
    }

    private static long key(int i, int j) {
        return ((long) Math.min(i, j) << 32) | Math.max(i, j);
    }

    /**
     * Buchberger's second criterion: a third polynomial, of which the leading term divides the least common multiple of
     * theirs, whose pairs with both are reduced already.
     */
    private boolean chain(List<SortedMap<Exponents, RationalNumber>> basis, Pair pair, PriorityQueue<Pair> pairs, Set<Long> done) {
        for (int k = 0; k < basis.size(); k++) {
            if (k == pair.i() || k == pair.j()) {
                continue;
            }
            if (pair.lcm().dividedBy(basis.get(k).firstKey()).isPresent()
                && done.contains(key(pair.i(), k)) && done.contains(key(pair.j(), k))) {
                return true;
            }
        }
        return false;
    }

    private static boolean coprime(Exponents a, Exponents b) {
        for (int i = 0; i < a.exponents().length; i++) {
            if (a.exponents()[i] > 0 && b.exponents()[i] > 0) {
                return false;
            }
        }
        return true;
    }

    private static Exponents lcm(Exponents a, Exponents b) {
        int[] result = new int[a.exponents().length];
        for (int i = 0; i < result.length; i++) {
            result[i] = Math.max(a.exponents()[i], b.exponents()[i]);
        }
        return new Exponents(result);
    }

    /**
     * {@code (lcm / lt(p)) p - (lcm / lt(q)) q}, of monic {@code p} and {@code q}, in which their leading terms cancel.
     */
    private SortedMap<Exponents, RationalNumber> sPolynomial(SortedMap<Exponents, RationalNumber> p, SortedMap<Exponents, RationalNumber> q, Exponents lcm) {
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(LEX);
        Exponents u = lcm.dividedBy(p.firstKey()).orElseThrow();
        Exponents v = lcm.dividedBy(q.firstKey()).orElseThrow();
        p.forEach((e, c) -> result.merge(e.times(u), c, RationalNumber::plus));
        q.forEach((e, c) -> result.merge(e.times(v), c.negation(), RationalNumber::plus));
        result.values().removeIf(c -> c.signum() == 0);
        return result;
    }

    /**
     * What remains of {@code p} after division by the polynomials: none of its terms is divisible by a leading term of
     * them.
     */
    private SortedMap<Exponents, RationalNumber> remainder(SortedMap<Exponents, RationalNumber> p, List<SortedMap<Exponents, RationalNumber>> divisors) {
        SortedMap<Exponents, RationalNumber> rest = new TreeMap<>(p);
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(LEX);
        while (!rest.isEmpty()) {
            Exponents lead = rest.firstKey();
            RationalNumber coefficient = rest.get(lead);
            boolean divided = false;
            for (SortedMap<Exponents, RationalNumber> divisor : divisors) {
                Optional<Exponents> quotient = lead.dividedBy(divisor.firstKey());
                if (quotient.isPresent()) {
                    // the divisors are monic
                    RationalNumber c = coefficient.dividedBy(divisor.get(divisor.firstKey()));
                    divisor.forEach((e, d) -> rest.merge(e.times(quotient.get()), d.times(c).negation(), RationalNumber::plus));
                    rest.values().removeIf(x -> x.signum() == 0);
                    divided = true;
                    break;
                }
            }
            if (!divided) {
                result.put(lead, coefficient);
                rest.remove(lead);
            }
        }
        return result;
    }

    private SortedMap<Exponents, RationalNumber> monic(SortedMap<Exponents, RationalNumber> p) {
        RationalNumber leading = p.get(p.firstKey());
        if (leading.isOne()) {
            return p;
        }
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(LEX);
        p.forEach((e, c) -> result.put(e, c.dividedBy(leading)));
        return result;
    }

    /**
     * The reduced basis: without the polynomials of which the leading term is divisible by that of another, and each
     * of the others reduced by the rest, sorted by their leading terms.
     */
    private List<SortedMap<Exponents, RationalNumber>> reduced(List<SortedMap<Exponents, RationalNumber>> basis) {
        List<SortedMap<Exponents, RationalNumber>> minimal = new ArrayList<>();
        for (int i = 0; i < basis.size(); i++) {
            boolean redundant = false;
            for (int j = 0; j < basis.size() && !redundant; j++) {
                if (i != j && basis.get(i).firstKey().dividedBy(basis.get(j).firstKey()).isPresent()
                    && (!basis.get(j).firstKey().equals(basis.get(i).firstKey()) || j < i)) {
                    redundant = true;
                }
            }
            if (!redundant) {
                minimal.add(basis.get(i));
            }
        }
        List<SortedMap<Exponents, RationalNumber>> result = new ArrayList<>();
        for (int i = 0; i < minimal.size(); i++) {
            List<SortedMap<Exponents, RationalNumber>> others = new ArrayList<>(minimal);
            others.remove(i);
            result.add(monic(remainder(minimal.get(i), others)));
        }
        result.sort((p, q) -> LEX.compare(p.firstKey(), q.firstKey()));
        return result;
    }

    /**
     * The first variable that the polynomial has, in which it is highest in the lexicographic order, or {@code -1} if
     * it is constant.
     */
    static int leadingVariable(MultivariatePolynomial polynomial) {
        int result = -1;
        for (Exponents exponents : polynomial.terms().keySet()) {
            for (int v = 0; v < exponents.exponents().length; v++) {
                if (exponents.exponents()[v] > 0) {
                    if (result < 0 || v < result) {
                        result = v;
                    }
                    break;
                }
            }
        }
        return result;
    }
}
