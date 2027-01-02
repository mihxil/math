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

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexNumbers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.*;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.operators.BasicFunction;
import org.meeuw.math.operators.SpecialFunction;

/**
 * Solves the problems of {@code src/test/comparison/problems}, to compare the answers and the speed with those of other
 * computer algebra systems. See {@code README.adoc}. It is in this package to get at the
 * polynomials, which are not public.
 */
public class MihxilComparison {

    private static final RealField REALS = RealField.INSTANCE;
    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();

    private static final long SECOND = 1_000_000_000L;
    private static final long LIMIT = 10 * SECOND;
    private static final long WALL_LIMIT = 40 * SECOND;

    private static final double TOLERANCE = 1e-6;
    private static final double[] POINTS = {-2.3, -1.3, -0.9, -0.4, 0.3, 0.6, 1.7, 2.9};

    /**
     * Values for the parameters of systems, and for variables that are left free.
     */
    private static final Map<String, Double> VALUES = new LinkedHashMap<>();
    static {
        double value = 1.37;
        for (String name : List.of("a", "b", "c", "d", "p", "q", "r", "m", "x", "y", "z", "k")) {
            VALUES.put(name, value);
            value += 0.31;
        }
        // a² > 4 b, so that x + y = a; x y = b has real solutions
        VALUES.put("a", 3.37);
    }

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(runnable -> {
        // a large stack, and a daemon, because a calculation that takes too long can't be stopped
        Thread thread = new Thread(null, runnable, "comparison", 256L << 20);
        thread.setDaemon(true);
        return thread;
    });

    /**
     * The fields in which equations can be solved, with the names that the notebook of the demo uses.
     */
    private static final Map<String, AlgebraicStructure<?>> FIELDS = Map.of(
        "real", REALS,
        "complex", ComplexNumbers.INSTANCE,
        "real-algebraic", RealAlgebraicNumbers.INSTANCE,
        "algebraic", ComplexAlgebraicNumbers.INSTANCE);

    private static AlgebraicStructure<?> field = REALS;

    private MihxilComparison() {
    }

    public static void main(String[] files) throws Exception {
        for (int i = 0; i < files.length; i++) {
            if (files[i].equals("--field")) {
                field = FIELDS.get(files[++i]);
            } else {
                run(Path.of(files[i]));
            }
        }
    }

    private static void run(Path file) throws IOException, InterruptedException {
        boolean warm = false;
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] problem = line.split("\\|");
            switch (problem[0]) {
                case "polyfactor", "polygcd", "groebner" -> {
                    if (!warm) {
                        warmUp();
                        warm = true;
                    }
                    print(problem, limited(() -> timed(polynomials(problem))));
                }
                default -> print(problem, limited(() -> {
                    long start = System.nanoTime();
                    String answer = solve(problem[0], problem[1]);
                    return new Answer((System.nanoTime() - start) / 1e6, answer);
                }));
            }
        }
    }

    private record Answer(double milliseconds, String text) {
    }

    private static void print(String[] problem, Answer answer) {
        System.out.printf(Locale.ROOT, "%s %s  (%.3f ms)%n      %s%n",
            problem[0], problem[1], answer.milliseconds(), answer.text());
    }

    /**
     * Calculates an answer in another thread, until that used more CPU time than {@link #LIMIT}.
     */
    @SuppressWarnings("deprecation") // Thread#threadId is not available in java 17
    private static Answer limited(Callable<Answer> callable) throws InterruptedException {
        CompletableFuture<long[]> started = new CompletableFuture<>();
        Future<Answer> future = EXECUTOR.submit(() -> {
            // threads are reused, so the time that it used already doesn't count
            started.complete(new long[]{Thread.currentThread().getId(), THREADS.getCurrentThreadCpuTime()});
            return callable.call();
        });
        long[] thread = started.join();
        long start = System.nanoTime();
        while (true) {
            try {
                return future.get(20, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                if (THREADS.getThreadCpuTime(thread[0]) - thread[1] > LIMIT || System.nanoTime() - start > WALL_LIMIT) {
                    return new Answer(Double.NaN, "TIMEOUT");
                }
            } catch (ExecutionException e) {
                return new Answer(Double.NaN, "FAIL " + e.getCause());
            }
        }
    }

    // polynomials

    /**
     * The median of the CPU times of at most 50 runs.
     */
    private static Answer timed(Supplier<Supplier<String>> calculation) {
        List<Long> times = new ArrayList<>();
        long begin = THREADS.getCurrentThreadCpuTime();
        Supplier<String> result;
        do {
            long start = THREADS.getCurrentThreadCpuTime();
            result = calculation.get();
            times.add(THREADS.getCurrentThreadCpuTime() - start);
        } while (times.size() < 50 && THREADS.getCurrentThreadCpuTime() - begin < SECOND * 2 / 5);
        Collections.sort(times);
        return new Answer(times.get(times.size() / 2) / 1e6, result.get());
    }

    private static void warmUp() {
        Supplier<Supplier<String>> factor = polynomials("polyfactor", "", "2", "1:4,0;4:0,4");
        Supplier<Supplier<String>> gcd = polynomials("polygcd", "", "2", "1:2,0;-1:0,2", "1:2,0;2:1,1;1:0,2");
        long start = System.nanoTime();
        while (System.nanoTime() - start < SECOND) {
            factor.get();
            gcd.get();
        }
    }

    /**
     * The calculation itself, which supplies what describes (and checks) its result.
     */
    private static Supplier<Supplier<String>> polynomials(String... problem) {
        if (problem[0].equals("groebner")) {
            List<String> names = List.of(problem[2].split(","));
            List<MultivariatePolynomial> polynomials = Arrays.stream(problem[3].split(";"))
                .map(p -> Simplifier.multivariate(AST.formula(p, REALS), names, REALS).orElseThrow())
                .toList();
            return () -> {
                int size = Groebner.basis(polynomials, names.size()).size();
                return () -> size + " polynomials";
            };
        }
        int variables = Integer.parseInt(problem[2]);
        MultivariatePolynomial polynomial = parse(variables, problem[3]);
        if (problem[0].equals("polygcd")) {
            MultivariatePolynomial other = parse(variables, problem[4]);
            return () -> {
                MultivariatePolynomial gcd = MultivariatePolynomial.gcd(polynomial, other);
                return () -> gcd.terms().size() + " terms"
                    + (polynomial.dividedBy(gcd).isPresent() && other.dividedBy(gcd).isPresent() ? "" : "   [WRONG]");
            };
        }
        return () -> {
            MultivariatePolynomial.Factorization factorization = MultivariatePolynomial.factor(polynomial);
            return () -> {
                MultivariatePolynomial product = MultivariatePolynomial.constant(variables, factorization.content());
                int count = 0;
                for (Map.Entry<MultivariatePolynomial, Integer> factor : factorization.factors().entrySet()) {
                    for (int i = 0; i < factor.getValue(); i++) {
                        product = product.times(factor.getKey());
                        count++;
                    }
                }
                return count + " factors" + (product.equals(polynomial) ? "" : "   [WRONG]");
            };
        };
    }

    private static MultivariatePolynomial parse(int variables, String string) {
        Map<MultivariatePolynomial.Exponents, RationalNumber> terms = new HashMap<>();
        for (String term : string.split(";")) {
            String[] parts = term.split(":");
            int[] exponents = Arrays.stream(parts[1].split(",")).mapToInt(Integer::parseInt).toArray();
            terms.put(new MultivariatePolynomial.Exponents(exponents), RationalNumber.of(new BigInteger(parts[0])));
        }
        return new MultivariatePolynomial(variables, terms);
    }

    // expressions, equations and systems

    private static String solve(String kind, String problem) {
        return switch (kind) {
            case "simplify" -> unicode(Simplifier.simplify(AST.formula(problem, REALS), REALS));
            case "factor" -> unicode(Simplifier.factor(AST.formula(problem, REALS), REALS));
            case "diff" -> unicode(Differentiator.derivative(AST.formula(problem, REALS), "x", REALS));
            case "int" -> integral(AST.formula(problem, REALS));
            case "solve" -> equation(problem, field);
            case "sys" -> {
                String[] parts = problem.split("#");
                yield system(parts[0], List.of(parts[1].split(",")), field);
            }
            default -> throw new IllegalArgumentException("Unknown kind of problem " + kind);
        };
    }

    /**
     * An integral, which is checked by differentiating it numerically.
     */
    private static String integral(Expression<RealNumber> expression) {
        Expression<RealNumber> integral = Integrator.integral(expression, "x", REALS);
        double h = 1e-4;
        int checked = 0;
        for (double x : POINTS) {
            try {
                double value = value(expression, Map.of("x", x));
                double slope = (value(integral, Map.of("x", x + h)) - value(integral, Map.of("x", x - h))) / (2 * h);
                if (Math.abs(slope - value) > 1e-5 * (1 + Math.abs(value))) {
                    return unicode(integral) + "   [WRONG at " + x + "]";
                }
                if (Double.isFinite(slope)) {
                    checked++;
                }
            } catch (RuntimeException e) {
                // the function, or its integral, has no real value here
            }
        }
        String check = checked == 0 ? "UNCHECKED" : "ok at " + checked + " of " + POINTS.length + " points";
        return unicode(integral) + "   [" + check + "]";
    }

    /**
     * The solutions of an equation. These are checked by compare.py.
     */
    private static <E extends AlgebraicElement<E>> String equation(String equation, AlgebraicStructure<E> structure) {
        Solver.Solutions<E> solutions = Solver.solve(AST.equation(equation, structure), "x", structure);
        return ExpressionFormatter.format(
            solutions.equations(), solutions.integers(), ExpressionFormatter.Style.UNICODE)
            + numbers(solutions.equations().stream().map(List::of).toList(), List.of("x"), solutions.integers());
    }

    private static <E extends AlgebraicElement<E>> String system(
        String system, List<String> variables, AlgebraicStructure<E> structure) {
        List<Equation<E>> equations = Arrays.stream(system.split(";"))
            .map(e -> AST.equation(e.strip(), structure))
            .toList();
        Solver.SystemSolutions<E> result = Solver.solve(equations, variables, structure);
        List<List<Equation<E>>> solutions = result.solutions();
        return ExpressionFormatter.formatSolutions(solutions, result.integers(), ExpressionFormatter.Style.UNICODE)
            + numbers(solutions, variables, result.integers());
    }

    /**
     * The solutions as JSON, without those that are only for certain values of the parameters. Those with one of the
     * integers in them for some values of that.
     */
    private static <E extends AlgebraicElement<E>> String numbers(
        List<List<Equation<E>>> solutions, List<String> variables, List<String> integers) {
        StringJoiner numbers = new StringJoiner(", ", "\n      numbers: [", "]");
        StringJoiner families = new StringJoiner(", ", "\n      families: [", "]");
        for (List<Equation<E>> solution : solutions) {
            if (!solution.stream().allMatch(e -> variables.contains(e.left().toString()))) {
                continue;
            }
            String zero = values(solution, variables, integers, 0);
            if (zero.equals(values(solution, variables, integers, 1))) {
                numbers.add(zero);
            } else {
                for (int n = -6; n <= 6; n++) {
                    families.add(values(solution, variables, integers, n));
                }
            }
        }
        return numbers.toString() + families;
    }

    private static <E extends AlgebraicElement<E>> String values(
        List<Equation<E>> solution, List<String> variables, List<String> integers, int n) {
        Map<String, Complex> values = new HashMap<>();
        VALUES.forEach((name, value) -> values.put(name, new Complex(value, 0)));
        integers.forEach(integer -> values.put(integer, new Complex(n, 0)));
        // solutions may be expressed in each other
        for (int i = 0; i < variables.size(); i++) {
            solution.forEach(e -> values.put(e.left().toString(), complex(e.right(), values)));
        }
        return variables.stream().map(values::get).toList().toString();
    }

    private static <E extends AlgebraicElement<E>> Complex complex(
        Expression<E> expression, Map<String, Complex> values) {
        if (expression instanceof Variable<E> variable && values.containsKey(variable.getName())) {
            return values.get(variable.getName());
        } else if (expression instanceof BinaryOperation<E> operation) {
            Complex left = complex(operation.getLeft(), values);
            Complex right = complex(operation.getRight(), values);
            return switch (operation.getOperator().name()) {
                case "ADDITION" -> left.plus(right);
                case "SUBTRACTION" -> left.minus(right);
                case "MULTIPLICATION" -> left.times(right);
                case "DIVISION" -> left.dividedBy(right);
                case "POWER" -> left.power(right);
                default -> throw new IllegalArgumentException("Unknown operator " + operation.getOperator().name());
            };
        } else if (expression instanceof UnaryOperation<E> operation) {
            return complex(operation.getOperand(), values).apply(operation.getOperator().name());
        } else if (expression instanceof FunctionApplication<E> application) {
            Complex argument = complex(application.getArgument(), values);
            if (application.getFunction() instanceof SpecialFunction special && Math.abs(argument.imaginary) < 1e-9) {
                return new Complex(special.applyAsDouble(argument.real), 0);
            } else if (application.getFunction() == BasicFunction.ABS) {
                return new Complex(argument.modulus(), 0);
            }
        }  else if (expression instanceof ProductLog<E> productLog) {
            Complex branch = complex(productLog.getBranch(), values);
            Complex argument = complex(productLog.getArgument(), values);
            double[] w = SpecialFunction.lambertW(Math.round(branch.real), argument.real, argument.imaginary);
            return new Complex(w[0], w[1]);
        }
        return Simplifier.approximation(expression)
            .map(c -> new Complex(c.getReal().doubleValue(), c.getImaginary().doubleValue()))
            .orElseThrow(() -> new IllegalArgumentException("Can't evaluate " + expression));
    }

    /**
     * Calculates with doubles, independent of what is compared. Roots, logarithms and powers have their principal
     * value.
     */
    private record Complex(double real, double imaginary) {

        private static final Complex ONE = new Complex(1, 0);
        private static final Complex TWO = new Complex(2, 0);
        private static final Complex I = new Complex(0, 1);

        double modulus() {
            return Math.hypot(real, imaginary);
        }

        Complex plus(Complex other) {
            return new Complex(real + other.real, imaginary + other.imaginary);
        }

        Complex minus(Complex other) {
            return new Complex(real - other.real, imaginary - other.imaginary);
        }

        Complex times(Complex other) {
            return new Complex(
                real * other.real - imaginary * other.imaginary,
                real * other.imaginary + imaginary * other.real);
        }

        Complex dividedBy(Complex other) {
            double square = other.real * other.real + other.imaginary * other.imaginary;
            return times(new Complex(other.real / square, -other.imaginary / square));
        }

        Complex exp() {
            return new Complex(Math.exp(real) * Math.cos(imaginary), Math.exp(real) * Math.sin(imaginary));
        }

        Complex ln() {
            return new Complex(Math.log(modulus()), Math.atan2(imaginary, real));
        }

        Complex power(Complex exponent) {
            return modulus() == 0 ? new Complex(exponent.modulus() == 0 ? 1 : 0, 0) : exponent.times(ln()).exp();
        }

        Complex sqrt() {
            return power(ONE.dividedBy(TWO));
        }

        Complex sinh() {
            return exp().minus(ONE.dividedBy(exp())).dividedBy(TWO);
        }

        Complex cosh() {
            return exp().plus(ONE.dividedBy(exp())).dividedBy(TWO);
        }

        Complex sin() {
            return times(I).sinh().dividedBy(I);
        }

        Complex cos() {
            return times(I).cosh();
        }

        Complex asin() {
            return times(I).plus(ONE.minus(times(this)).sqrt()).ln().dividedBy(I);
        }

        Complex atan() {
            return ONE.plus(times(I)).ln().minus(ONE.minus(times(I)).ln()).dividedBy(TWO.times(I));
        }

        Complex apply(String operator) {
            return switch (operator) {
                case "IDENTIFY" -> this;
                case "NEGATION" -> new Complex(-real, -imaginary);
                case "RECIPROCAL", "INVERSION" -> ONE.dividedBy(this);
                case "SQR" -> times(this);
                case "SQRT" -> sqrt();
                case "EXP" -> exp();
                case "LN" -> ln();
                case "SIN" -> sin();
                case "COS" -> cos();
                case "TAN" -> sin().dividedBy(cos());
                case "COT" -> cos().dividedBy(sin());
                case "SINH" -> sinh();
                case "COSH" -> cosh();
                case "TANH" -> sinh().dividedBy(cosh());
                case "ASIN" -> asin();
                case "ACOS" -> new Complex(Math.PI / 2, 0).minus(asin());
                case "ATAN" -> atan();
                default -> throw new IllegalArgumentException("Unknown operator " + operator);
            };
        }

        @Override
        public String toString() {
            return "[" + real + ", " + imaginary + "]";
        }
    }

    private static double value(Expression<RealNumber> expression, Map<String, Double> values) {
        for (Map.Entry<String, Double> value : values.entrySet()) {
            expression = Simplifier.substitute(
                expression, value.getKey(), new Value<>(DoubleElement.exactly(value.getValue())));
        }
        try {
            return expression.eval().doubleValue();
        } catch (UnsupportedOperationException e) {
            // a Root can't be evaluated exactly
            Expression<RealNumber> root = expression;
            return Simplifier.approximation(root)
                .filter(c -> Math.abs(c.getImaginary().doubleValue()) < TOLERANCE)
                .orElseThrow(() -> new IllegalArgumentException("No real value for " + unicode(root)))
                .getReal().doubleValue();
        }
    }

    private static String unicode(Expression<RealNumber> expression) {
        return ExpressionFormatter.unicode(expression);
    }
}
