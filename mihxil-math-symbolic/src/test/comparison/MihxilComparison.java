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

import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.*;
import org.meeuw.math.arithmetic.ast.*;

/**
 * Solves the problems of {@code src/test/comparison/problems}, to compare the answers and the speed with those of other
 * computer algebra systems. See {@code README.adoc}. It is in this package to get at the
 * polynomials, which are not public.
 */
public class MihxilComparison {

    private static final RealField REALS = RealField.INSTANCE;
    private static final ComplexAlgebraicNumbers ALGEBRAIC = ComplexAlgebraicNumbers.INSTANCE;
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
     * Whether to solve equations over the complex algebraic numbers.
     */
    private static boolean complex = false;

    private MihxilComparison() {
    }

    public static void main(String[] files) throws Exception {
        for (String file : files) {
            if (file.equals("--complex")) {
                complex = true;
                continue;
            }
            run(Path.of(file));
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
            case "solve" -> complex ? complexEquation(problem) : equation(AST.equation(problem, REALS));
            case "sys" -> {
                String[] parts = problem.split("#");
                List<String> variables = List.of(parts[1].split(","));
                yield complex ? complexSystem(parts[0], variables) : system(parts[0], variables);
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
     * The solutions of an equation, which are checked by filling them in. Solutions that are missing are not detected.
     */
    private static String equation(Equation<RealNumber> equation) {
        Solver.Solutions<RealNumber> solutions = Solver.solve(equation, "x", REALS);
        String answer = ExpressionFormatter.format(
            solutions.equations(), solutions.integers(), ExpressionFormatter.Style.UNICODE);
        for (Equation<RealNumber> solution : solutions.equations()) {
            Map<String, Double> values = new LinkedHashMap<>(VALUES);
            solutions.integers().forEach(n -> values.put(n, 1d));
            try {
                values.put("x", value(solution.right(), values));
                if (!holds(equation, values)) {
                    return answer + "   [WRONG for x = " + values.get("x") + "]";
                }
            } catch (RuntimeException e) {
                return answer + "   [UNCHECKED, or no solution: " + e.getMessage() + "]";
            }
        }
        return answer + summary(solutions.equations().size());
    }

    private static String system(String system, List<String> variables) {
        List<Equation<RealNumber>> equations = Arrays.stream(system.split(";"))
            .map(e -> AST.equation(e.strip(), REALS))
            .toList();
        Solver.SystemSolutions<RealNumber> solutions = Solver.solve(equations, variables, REALS);
        String answer = ExpressionFormatter.formatSolutions(solutions.solutions(), ExpressionFormatter.Style.UNICODE);
        for (List<Equation<RealNumber>> solution : solutions.solutions()) {
            Map<String, Double> values = new LinkedHashMap<>(VALUES);
            try {
                // solutions may be expressed in each other
                for (int i = 0; i < variables.size(); i++) {
                    solution.forEach(e -> values.put(e.left().toString(), value(e.right(), values)));
                }
                if (!equations.stream().allMatch(e -> holds(e, values))) {
                    return answer + "   [WRONG for " + values + "]";
                }
            } catch (RuntimeException e) {
                return answer + "   [UNCHECKED, or no solution: " + e.getMessage() + "]";
            }
        }
        return answer + summary(solutions.solutions().size());
    }

    private static String summary(int solutions) {
        return solutions == 0 ? "   [NO SOLUTIONS]" : "   [" + solutions + " ok]";
    }

    // over the complex numbers. These are checked by compare_complex.py

    private static String complexEquation(String problem) {
        Solver.Solutions<ComplexAlgebraicNumber> solutions =
            Solver.solve(AST.equation(problem, ALGEBRAIC), "x", ALGEBRAIC);
        return ExpressionFormatter.format(solutions.equations(), solutions.integers(),
            ExpressionFormatter.Style.UNICODE)
            + numbers(solutions.equations().stream().map(List::of).toList(), List.of("x"));
    }

    private static String complexSystem(String system, List<String> variables) {
        List<Equation<ComplexAlgebraicNumber>> equations = Arrays.stream(system.split(";"))
            .map(e -> AST.equation(e.strip(), ALGEBRAIC))
            .toList();
        List<List<Equation<ComplexAlgebraicNumber>>> solutions =
            Solver.solve(equations, variables, ALGEBRAIC).solutions();
        return ExpressionFormatter.formatSolutions(solutions, ExpressionFormatter.Style.UNICODE)
            + numbers(solutions, variables);
    }

    /**
     * The solutions as JSON, without those that are only for certain values of the parameters.
     */
    private static String numbers(List<List<Equation<ComplexAlgebraicNumber>>> solutions, List<String> variables) {
        StringJoiner result = new StringJoiner(", ", "\n      numbers: [", "]");
        for (List<Equation<ComplexAlgebraicNumber>> solution : solutions) {
            if (!solution.stream().allMatch(e -> variables.contains(e.left().toString()))) {
                continue;
            }
            Map<String, Complex> values = new HashMap<>();
            VALUES.forEach((name, value) -> values.put(name, new Complex(value, 0)));
            for (int i = 0; i < variables.size(); i++) {
                solution.forEach(e -> values.put(e.left().toString(), complex(e.right(), values)));
            }
            result.add(variables.stream().map(values::get).toList().toString());
        }
        return result.toString();
    }

    private static Complex complex(Expression<ComplexAlgebraicNumber> expression, Map<String, Complex> values) {
        if (expression instanceof Value<ComplexAlgebraicNumber> value) {
            return new Complex(value.getValue().getReal().doubleValue(), value.getValue().getImaginary().doubleValue());
        } else if (expression instanceof Variable<ComplexAlgebraicNumber> variable) {
            return values.get(variable.getName());
        } else if (expression instanceof BinaryOperation<ComplexAlgebraicNumber> operation) {
            Complex left = complex(operation.getLeft(), values);
            Complex right = complex(operation.getRight(), values);
            return switch (operation.getOperator().name()) {
                case "ADDITION" -> left.plus(right);
                case "SUBTRACTION" -> left.plus(right.times(new Complex(-1, 0)));
                case "MULTIPLICATION" -> left.times(right);
                case "DIVISION" -> left.times(right.power(new Complex(-1, 0)));
                case "POWER" -> left.power(right);
                default -> throw new IllegalArgumentException("Unknown operator " + operation.getOperator().name());
            };
        } else if (expression instanceof UnaryOperation<ComplexAlgebraicNumber> operation) {
            Complex operand = complex(operation.getOperand(), values);
            return switch (operation.getOperator().name()) {
                case "IDENTIFY" -> operand;
                case "NEGATION" -> operand.times(new Complex(-1, 0));
                case "RECIPROCAL", "INVERSION" -> operand.power(new Complex(-1, 0));
                case "SQR" -> operand.times(operand);
                case "SQRT" -> operand.power(new Complex(0.5, 0));
                default -> throw new IllegalArgumentException("Unknown operator " + operation.getOperator().name());
            };
        }
        return Simplifier.approximation(expression)
            .map(c -> new Complex(c.getReal().doubleValue(), c.getImaginary().doubleValue()))
            .orElseThrow(() -> new IllegalArgumentException("Can't evaluate " + expression));
    }

    private record Complex(double real, double imaginary) {

        Complex plus(Complex other) {
            return new Complex(real + other.real, imaginary + other.imaginary);
        }

        Complex times(Complex other) {
            return new Complex(
                real * other.real - imaginary * other.imaginary,
                real * other.imaginary + imaginary * other.real);
        }

        /**
         * The principal value of this to a real power.
         */
        Complex power(Complex exponent) {
            if (exponent.imaginary != 0) {
                throw new IllegalArgumentException("Not a real exponent " + exponent);
            }
            double modulus = Math.pow(Math.hypot(real, imaginary), exponent.real);
            double argument = Math.atan2(imaginary, real) * exponent.real;
            return new Complex(modulus * Math.cos(argument), modulus * Math.sin(argument));
        }

        @Override
        public String toString() {
            return "[" + real + ", " + imaginary + "]";
        }
    }

    private static boolean holds(Equation<RealNumber> equation, Map<String, Double> values) {
        return Math.abs(value(equation.left(), values) - value(equation.right(), values)) < TOLERANCE;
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
