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
 * <p>
 * A basis in the lexicographic order is often much slower to calculate than one in the graded reverse lexicographic
 * order, of which the polynomials have lower degrees. So that is calculated first, and if the polynomials have finitely
 * many common zeros, it is converted to one in the lexicographic order by the FGLM algorithm, which needs only linear
 * algebra in the quotient ring, of which the dimension is the number of zeros. Otherwise the basis in the
 * lexicographic order is calculated directly.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Gr%C3%B6bner_basis">Wikipedia: Gröbner basis</a>
 * @see <a href="https://en.wikipedia.org/wiki/Buchberger%27s_algorithm">Wikipedia: Buchberger's algorithm</a>
 * @see <a href="https://en.wikipedia.org/wiki/Monomial_order#Lexicographic_order">Wikipedia: Monomial order,
 * Lexicographic order</a>
 * @see <a href="https://en.wikipedia.org/wiki/Monomial_order#Graded_reverse_lexicographic_order">Wikipedia: Monomial
 * order, Graded reverse lexicographic order</a>
 * @see <a href="https://en.wikipedia.org/wiki/FGLM_algorithm">Wikipedia: FGLM algorithm</a>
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

    /**
     * The graded reverse lexicographic order, highest first: by the total degree, and then the one with the lowest
     * exponent of the last variable in which they differ.
     */
    static final Comparator<Exponents> GREVLEX = (a, b) -> {
        int compared = Integer.compare(b.degree(), a.degree());
        if (compared != 0) {
            return compared;
        }
        for (int i = a.exponents().length - 1; i >= 0; i--) {
            compared = Integer.compare(a.exponents()[i], b.exponents()[i]);
            if (compared != 0) {
                return compared;
            }
        }
        return 0;
    };

    private final int variables;
    private final Comparator<Exponents> order;

    private Groebner(int variables, Comparator<Exponents> order) {
        this.variables = variables;
        this.order = order;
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
        Groebner graded = new Groebner(variables, GREVLEX);
        List<SortedMap<Exponents, RationalNumber>> gradedBasis;
        try {
            gradedBasis = graded.reduced(graded.buchberger(graded.given(polynomials)));
        } catch (UnsupportedOperationException e) {
            gradedBasis = null;
        }
        Groebner lex = new Groebner(variables, LEX);
        List<SortedMap<Exponents, RationalNumber>> result;
        if (gradedBasis != null && graded.zeroDimensional(gradedBasis)) {
            result = graded.fglm(gradedBasis);
        } else {
            result = lex.reduced(lex.buchberger(lex.given(polynomials)));
        }
        return result.stream()
            .map(p -> new MultivariatePolynomial(variables, p))
            .toList();
    }

    private List<SortedMap<Exponents, RationalNumber>> given(List<MultivariatePolynomial> polynomials) {
        List<SortedMap<Exponents, RationalNumber>> given = new ArrayList<>();
        for (MultivariatePolynomial polynomial : polynomials) {
            SortedMap<Exponents, RationalNumber> p = sorted(polynomial.terms());
            if (!p.isEmpty()) {
                given.add(p);
            }
        }
        return given;
    }

    /**
     * Whether the polynomials of which this is the reduced basis have finitely many common zeros: if a power of every
     * variable is a leading term of it. Also if they have none, and the basis is {@code [1]}.
     */
    private boolean zeroDimensional(List<SortedMap<Exponents, RationalNumber>> basis) {
        boolean[] pure = new boolean[variables];
        for (SortedMap<Exponents, RationalNumber> p : basis) {
            int[] exponents = p.firstKey().exponents();
            int only = -1;
            int count = 0;
            for (int i = 0; i < exponents.length; i++) {
                if (exponents[i] > 0) {
                    only = i;
                    count++;
                }
            }
            if (count == 0) {
                return true;
            }
            if (count == 1) {
                pure[only] = true;
            }
        }
        for (boolean b : pure) {
            if (!b) {
                return false;
            }
        }
        return true;
    }

    /**
     * The reduced basis in the lexicographic order of the ideal of which this is the reduced basis, of finitely many
     * zeros, by the FGLM algorithm: the monomials are taken in increasing lexicographic order, and of each the normal
     * form by this basis is calculated. If it is a linear combination of those of the smaller monomials that are not
     * divisible by a leading term of the new basis, then the monomial minus that combination is in it, and otherwise the
     * monomial is such a one.
     */
    private List<SortedMap<Exponents, RationalNumber>> fglm(List<SortedMap<Exponents, RationalNumber>> basis) {
        if (basis.size() == 1 && basis.get(0).firstKey().degree() == 0) {
            SortedMap<Exponents, RationalNumber> one = new TreeMap<>(LEX);
            one.putAll(basis.get(0));
            return List.of(one);
        }
        record Row(Exponents pivot, RationalNumber pivotCoefficient, Map<Exponents, RationalNumber> normalForm, Map<Exponents, RationalNumber> combination) {
        }
        List<Row> rows = new ArrayList<>();
        Map<Exponents, SortedMap<Exponents, RationalNumber>> normalForms = new HashMap<>();
        List<SortedMap<Exponents, RationalNumber>> result = new ArrayList<>();
        // increasing in the lexicographic order
        TreeSet<Exponents> candidates = new TreeSet<>(LEX.reversed());
        candidates.add(new Exponents(new int[variables]));
        while (!candidates.isEmpty()) {
            Exponents monomial = candidates.pollFirst();
            if (result.stream().anyMatch(p -> monomial.dividedBy(p.firstKey()).isPresent())) {
                continue;
            }
            SortedMap<Exponents, RationalNumber> normalForm = normalForm(monomial, normalForms, basis);
            normalForms.put(monomial, normalForm);
            Map<Exponents, RationalNumber> vector = new HashMap<>(normalForm);
            Map<Exponents, RationalNumber> combination = new HashMap<>();
            combination.put(monomial, RationalNumber.ONE);
            for (Row row : rows) {
                RationalNumber c = vector.get(row.pivot());
                if (c != null) {
                    RationalNumber factor = c.dividedBy(row.pivotCoefficient());
                    row.normalForm().forEach((e, d) -> vector.merge(e, d.times(factor).negation(), RationalNumber::plus));
                    vector.values().removeIf(x -> x.signum() == 0);
                    row.combination().forEach((e, d) -> combination.merge(e, d.times(factor).negation(), RationalNumber::plus));
                    combination.values().removeIf(x -> x.signum() == 0);
                }
            }
            if (vector.isEmpty()) {
                SortedMap<Exponents, RationalNumber> polynomial = new TreeMap<>(LEX);
                polynomial.putAll(combination);
                result.add(polynomial);
            } else {
                Exponents pivot = vector.keySet().iterator().next();
                rows.add(new Row(pivot, vector.get(pivot), vector, combination));
                for (int i = 0; i < variables; i++) {
                    candidates.add(monomial.times(variable(i)));
                }
            }
        }
        result.sort((p, q) -> LEX.compare(p.firstKey(), q.firstKey()));
        return result;
    }

    private Exponents variable(int i) {
        int[] exponents = new int[variables];
        exponents[i] = 1;
        return new Exponents(exponents);
    }

    /**
     * The normal form of the monomial by the basis, from that of the monomial divided by one of its variables, which
     * was calculated before, as the monomials are taken in increasing order.
     */
    private SortedMap<Exponents, RationalNumber> normalForm(Exponents monomial, Map<Exponents, SortedMap<Exponents, RationalNumber>> normalForms, List<SortedMap<Exponents, RationalNumber>> basis) {
        for (int i = 0; i < variables; i++) {
            Optional<Exponents> smaller = monomial.dividedBy(variable(i));
            if (smaller.isPresent() && normalForms.containsKey(smaller.get())) {
                Exponents x = variable(i);
                SortedMap<Exponents, RationalNumber> times = new TreeMap<>(order);
                normalForms.get(smaller.get()).forEach((e, c) -> times.put(e.times(x), c));
                return remainder(times, basis);
            }
        }
        SortedMap<Exponents, RationalNumber> p = new TreeMap<>(order);
        p.put(monomial, RationalNumber.ONE);
        return remainder(p, basis);
    }

    private SortedMap<Exponents, RationalNumber> sorted(Map<Exponents, RationalNumber> terms) {
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(order);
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
        PriorityQueue<Pair> pairs = new PriorityQueue<>(Comparator.comparingInt((Pair p) -> p.lcm().degree()).thenComparing(Pair::lcm, order.reversed()));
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
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(order);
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
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(order);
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
        SortedMap<Exponents, RationalNumber> result = new TreeMap<>(order);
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
        result.sort((p, q) -> order.compare(p.firstKey(), q.firstKey()));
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
