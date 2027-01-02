///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 21+
//DEPS org.matheclipse:matheclipse-core:3.2.0
//RUNTIME_OPTIONS -Xmx2g

import java.io.IOException;
import java.lang.management.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;
import org.matheclipse.core.eval.ExprEvaluator;
import org.matheclipse.core.interfaces.IExpr;

/**
 * Solves the problems of the given file with Symja. See README.adoc
 */
public class SymjaComparison {
    static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
    static final long SECOND = 1_000_000_000L;
    static final long LIMIT = 10 * SECOND;
    static final long WALL_LIMIT = 40 * SECOND;
    static final Map<String, String> FUNCTIONS = Map.ofEntries(
        Map.entry("sin", "Sin"), Map.entry("cos", "Cos"), Map.entry("tan", "Tan"),
        Map.entry("asin", "ArcSin"), Map.entry("acos", "ArcCos"), Map.entry("atan", "ArcTan"),
        Map.entry("sinh", "Sinh"), Map.entry("cosh", "Cosh"), Map.entry("tanh", "Tanh"),
        Map.entry("exp", "Exp"), Map.entry("ln", "Log"), Map.entry("sqrt", "Sqrt"), Map.entry("abs", "Abs"));

    static String symja(String expression) {
        return Pattern.compile("([a-z]+)\\(").matcher(expression)
            .replaceAll(m -> FUNCTIONS.getOrDefault(m.group(1), m.group(1)) + "(")
            .replace("=", "==");
    }

    static String polynomial(String string) {
        StringJoiner sum = new StringJoiner("+");
        for (String term : string.split(";")) {
            String[] parts = term.split(":");
            StringBuilder product = new StringBuilder("(" + parts[0] + ")");
            String[] exponents = parts[1].split(",");
            for (int i = 0; i < exponents.length; i++) {
                if (!exponents[i].equals("0")) {
                    product.append('*').append("xyzt".charAt(i)).append('^').append(exponents[i]);
                }
            }
            sum.add(product);
        }
        return sum.toString();
    }

    /** The same values as in compare.py, for parameters, and for variables that are left free. */
    static final String VALUES = "{a->3.37,b->1.68,c->1.99,d->2.3,p->2.61,q->2.92,r->3.23,m->3.54,"
        + "x->3.85,y->4.16,z->4.47,k->4.78}";

    /** The solutions as JSON, to be checked by compare.py. Those with C(1) in them for some integers. */
    static String numbers(ExprEvaluator evaluator, String[] problem, String solutions) {
        String variables = problem[0].equals("sys") ? problem[1].split("#")[1] : "x";
        String numbers = "Map(Function(s1,Map(Function(v1,{Re(v1),Im(v1)}),N({" + variables + "}/.s1/.s1/."
            + VALUES + "))),N(";
        String finite = evaluator.eval(numbers + "Select(" + solutions + ",FreeQ(#,C)&)))").toString();
        String families = evaluator.eval(numbers + "Flatten(Table(Select(" + solutions
            + ",!FreeQ(#,C)&)/.{C(1)->n1,C(2)->n1},{n1,-6,6}),1)))").toString();
        return "\n      numbers: " + json(finite) + "\n      families: " + json(families);
    }

    static String json(String numbers) {
        return numbers.replace("\n", "").replace("*10^", "e").replace('{', '[').replace('}', ']');
    }

    static String command(String[] p) {
        return switch (p[0]) {
            case "simplify" -> "FullSimplify(" + symja(p[1]) + ")";
            case "factor" -> "Factor(" + symja(p[1]) + ")";
            case "diff" -> "D(" + symja(p[1]) + ",x)";
            case "int" -> "Integrate(" + symja(p[1]) + ",x)";
            case "solve" -> "Solve(" + symja(p[1]) + ",x)";
            case "sys" -> {
                String[] parts = p[1].split("#");
                yield "Solve({" + symja(parts[0]).replace(";", ",") + "},{" + parts[1] + "})";
            }
            case "polyfactor" -> "Factor(p1)";
            case "polygcd" -> "PolynomialGCD(p1,p2)";
            case "groebner" -> "GroebnerBasis({" + p[3].replace(";", ",") + "},{" + p[2] + "})";
            default -> throw new IllegalArgumentException(p[0]);
        };
    }

    /** What is given is not expanded, so a sum is a polynomial that is irreducible, or that was not factored. */
    static String describe(IExpr result) {
        String text = result.toString().replace("\n", "");
        return result.head() + " of " + result.argSize() + ": " + text.substring(0, Math.min(100, text.length()));
    }

    /** The absolute differences of the function and the slope of its integral, in a few points. */
    static String check(ExprEvaluator evaluator, String function, String integral) {
        return evaluator.eval("With({F=Function(x,Evaluate(" + integral + ")),f=Function(x," + symja(function) + ")},"
            + "Map(Function(w,Abs(N((F(w+0.0001)-F(w-0.0001))/0.0002-f(w)))),{-1.3,-0.4,0.6,1.7}))")
            .toString().replace("\n", "");
    }

    /** Expressions, equations and systems. Symja can stop these itself, so that it doesn't keep its locks. */
    static boolean solve(ExprEvaluator evaluator, String[] problem) {
        long start = System.nanoTime();
        String answer;
        try {
            IExpr result = evaluator.evaluateWithTimeout(
                command(problem), LIMIT / SECOND, TimeUnit.SECONDS, true, null);
            answer = String.valueOf(result).replace("\n", "");
        } catch (Throwable e) {
            answer = "FAIL " + e;
        }
        // it uses a thread of its own, so this is not CPU time
        double milliseconds = (System.nanoTime() - start) / 1e6;
        boolean finished = !answer.contains("$Aborted");
        if (finished && !problem[0].equals("int") && answer.startsWith("{")) {
            answer += numbers(evaluator, problem, answer);
        }
        if (finished && problem[0].equals("int")) {
            try {
                answer += "   [" + check(evaluator, problem[1], answer) + "]";
            } catch (Throwable e) {
                answer += "   [UNCHECKED " + e + "]";
            }
        }
        print(problem, milliseconds, finished ? answer : "TIMEOUT");
        return finished;
    }

    /** The median of the CPU times of at most 200 runs, in another thread, because this doesn't always stop in time. */
    static boolean time(String[] problem) throws InterruptedException {
        List<Long> times = Collections.synchronizedList(new ArrayList<>());
        String[] answer = {"TIMEOUT"};
        Thread thread = new Thread(() -> {
            try {
                ExprEvaluator evaluator = new ExprEvaluator(false, (short) 10);
                for (int i = 3; problem[0].startsWith("poly") && i < problem.length; i++) {
                    evaluator.eval("p" + (i - 2) + "=Expand(" + polynomial(problem[i]) + ")");
                }
                String command = command(problem);
                long begin = System.nanoTime();
                IExpr result;
                do {
                    long start = THREADS.getCurrentThreadCpuTime();
                    result = evaluator.eval(command);
                    times.add(THREADS.getCurrentThreadCpuTime() - start);
                } while (times.size() < 200 && System.nanoTime() - begin < 2 * SECOND);
                answer[0] = describe(result);
            } catch (Throwable e) {
                answer[0] = "FAIL " + e;
            }
        });
        thread.setDaemon(true);
        long start = System.nanoTime();
        thread.start();
        while (thread.isAlive()
            && THREADS.getThreadCpuTime(thread.threadId()) < LIMIT && System.nanoTime() - start < WALL_LIMIT) {
            thread.join(20);
        }
        thread.interrupt();
        List<Long> sorted = List.copyOf(times).stream().sorted().toList();
        print(problem, sorted.isEmpty() ? Double.NaN : sorted.get(sorted.size() / 2) / 1e6, answer[0]);
        return !answer[0].equals("TIMEOUT");
    }

    static void print(String[] problem, double milliseconds, String answer) {
        System.out.printf(Locale.ROOT, "%s %s  (%.3f ms)%n      %s%n", problem[0], problem[1], milliseconds, answer);
    }

    /** After a timeout the state of Symja is not reliable any more, so the rest is done by a new JVM. */
    static int restart(String file, int line) throws IOException, InterruptedException {
        return new ProcessBuilder(ProcessHandle.current().info().command().orElse("java"), "-Xmx2g",
            "-cp", System.getProperty("java.class.path"), "SymjaComparison", file, String.valueOf(line))
            .inheritIO().start().waitFor();
    }

    /** The arguments are a file, and optionally the number of the line to start at. */
    public static void main(String[] args) throws Exception {
        ExprEvaluator evaluator = new ExprEvaluator(false, (short) 100);
        List<String> lines = Files.readAllLines(Path.of(args[0]));
        for (int i = args.length > 1 ? Integer.parseInt(args[1]) : 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] problem = line.split("\\|");
            boolean finished = problem[0].startsWith("poly") || problem[0].equals("groebner")
                ? time(problem) : solve(evaluator, problem);
            if (!finished) {
                System.out.flush();
                Runtime.getRuntime().halt(restart(args[0], i + 1));
            }
        }
        System.exit(0);
    }
}
