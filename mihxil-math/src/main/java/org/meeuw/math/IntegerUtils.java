package org.meeuw.math;

import jakarta.validation.constraints.*;

import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongConsumer;
import java.util.stream.LongStream;
import java.util.stream.StreamSupport;

import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.validation.NotZero;

/**
 * Utils related to integer arithmetic.
 * @since 0.9
 */
public final class IntegerUtils {

    /**
     * {@link BigInteger#TWO}, but for java 8.
     */
    public static final BigInteger TWO = BigInteger.valueOf(2);

    public static final BigInteger MINUS_TWO = BigInteger.valueOf(-2);

    public static final BigInteger MINUS_ONE = BigInteger.valueOf(-1);

    private IntegerUtils() {}


    private static final Map<Integer, Integer> maxExponents = new  HashMap<>();

    private static final long[] POWERS = {
        1L, 10L, 100L, 1_000L, 10_000L, 100_000L, 1_000_000L,
        10_000_000L, 100_000_000L, 1_000_000_000L, 10_000_000_000L,
        100_000_000_000L, 1_000_000_000_000L, 10_000_000_000_000L,
        100_000_000_000_000L, 1_000_000_000_000_000L, 10_000_000_000_000_000L,
        100_000_000_000_000_000L, 1_000_000_000_000_000_000L
    };
    /**
     * Returns 10 to the power i, a utility in java.lang.Math for that lacks.
     *
     * @see #positivePow(int, int)
     * @param e  the exponent
     * @return 10<sup>e</sup>
     */
    @Synonym("pow10")
    @Positive
    public static long positivePow10(@PositiveOrZero @Max(18) int e) {
        if (e < 0) {
            throw new IllegalPowerException("Cannot raise to negative", 10 + TextUtils.superscript( e));
        }
        if (e >= POWERS.length) {
            throw new IllegalPowerException("Result cannot fit long", 10 + TextUtils.superscript( e));
        }
        return POWERS[e];
    }
    @Synonym("positivePow10")
    @Positive
    public static long pow10(@PositiveOrZero int e){
        return positivePow10(e);
    }



    /**
     * Returns base to the power i, a utility in java.lang.Math for that lacks.
     * <p>
     * This is more exact than {@link Math#pow(double, double)} (though probably not faster)
     * @param base the base
     * @param e  the exponent
     * @return base<sup>e</sup>
     */
    public static long positivePow(@NotZero int base, @PositiveOrZero int e) {
        if (base == 10) {
            return pow10(e);
        }
        if (e < 0) {
            throw new IllegalPowerException("Cannot raise to negative", base + TextUtils.superscript( e));
        }
        int maxExponent = maxExponents.computeIfAbsent(base, (b) -> (int) Math.floor(Math.log(Long.MAX_VALUE) / Math.log(b)));
        if (e > maxExponent) {
            throw new IllegalPowerException("Result cannot fit long", base + TextUtils.superscript( e));
        }

        long result = 1;
        while (e > 0) {
            result *= base;
            e--;
        }
        return result;
    }

    public static BigInteger positivePow(@NotNull @NotZero BigInteger base, @PositiveOrZero int e) {
        if (e < 0) {
            throw new IllegalPowerException("Cannot raise to negative",  base +  TextUtils.superscript(e));
        }
        return base.pow(e);
    }

    /**
     * A crude order of magnitude implementation
     * <p>
     * This is like {@code Math.log10(Mat.abs(l))}
     *
     * @param l a long
     * @return round(<sup>10</sup>log(d))
     */
    public static int log10(long l) {
        // it's hard to improve performance of Math.log.
        return (int) Math.log10(Math.abs(l));

        // this branchless version would just be 'approximately' correct, and it is only just a bit faster.

        //return (63 - Long.numberOfLeadingZeros(l)) >> 2;
    }



    public static final long MAX_SQUARABLE = BigInteger.valueOf(Long.MAX_VALUE ).sqrt().longValueExact();

    /**
     *
     * <p>A quick square root implementation for integers.</p>
     * <p>
     * Returns the biggest integer that is smaller than or equal to the square root of an integer.
     * </p>
     * <p>
     * Using a binary search algorithm.
     * </p>
     */
    public static long floorSqrt(@NonNegative final long radicand) {
        // The optimizations of BigInteger are very good, so even though we don't need big numbers, it is still much faster than anything I can come up with quickly
        if (radicand < 0) {
            throw new IllegalSqrtException("Cannot take square root of negative number", "" + radicand);
        }
        return BigInteger.valueOf(radicand).sqrt().longValueExact();
    }

    /**
     * <p>A quick square root implementation for integers.</p>
     * @see #floorSqrt(long)
     * @throws NotASquareException If the given argument is not a square.
     */
    @NonNegative
    public static long sqrt(@NonNegative final long radicand) throws NotASquareException {
        BigInteger[] sqrtAndRemainder = BigInteger.valueOf(radicand).sqrtAndRemainder();
        if (! sqrtAndRemainder[1].equals(BigInteger.ZERO)) {
            throw new NotASquareException(radicand + " is not a square");
        }
        return sqrtAndRemainder[0].longValueExact();
    }

     public static boolean isSquare(final long radicand) {
        if (radicand < 0) {
            return false;
        }
        long proposal = floorSqrt(radicand);
        if (proposal * proposal < radicand) {
            return false;
        }
        return true;
    }

    public static boolean isSquare(@NonNull final BigInteger radicand) {
        if (radicand.signum() < 0) {
            return false;
        }
        BigInteger[] proposal = radicand.sqrtAndRemainder();
        return proposal[1].equals(BigInteger.ZERO);
    }

    /**
     *
     * @see #sqrt(long)
     */
    @NonNegative
    public static int sqrt(@NonNegative final int radicand) throws NotASquareException {
        return (int) sqrt((long) radicand);
    }

    /**
     * Below this, {@link #isPrime(long)} divides by the candidates {@code 6k ± 1}, and above it, it uses the test of
     * Miller–Rabin. Our choice.
     */
    private static final long TRIAL_DIVISION_LIMIT = 1L << 24;

    /**
     * The bases with which the test of Miller–Rabin is exact for every {@code long}: the primes up to {@code 37}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Miller%E2%80%93Rabin_primality_test#Testing_against_small_sets_of_bases">Wikipedia: Miller–Rabin primality test, Testing against small sets of bases</a>
     */
    private static final long[] MILLER_RABIN_BASES = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37};

    /**
     * Whether the number is prime: of small numbers by trial division by {@code 6k ± 1}, of larger ones by the test of
     * Miller–Rabin, with bases for which it is exact for every {@code long}, see {@link #MILLER_RABIN_BASES}.
     * @param n an integer to test for primeness
     * @return whether the argument is prime or not
     */
    public static boolean isPrime(long n) {
        if (n <= 3) {
            return n > 1;
        } else if (n % 2 == 0 || n % 3 == 0) {
            return false;
        }
        if (n >= TRIAL_DIVISION_LIMIT) {
            return millerRabin(n);
        }
        long i = 5;
        while (i * i <= n) {
            if (n % i == 0 || n % (i + 2) == 0) {
                return false;
            }
            i += 6;
        }
        return true;
    }

    /**
     * The test of Miller–Rabin of an odd {@code n > 37}, with the bases {@link #MILLER_RABIN_BASES}: {@code n - 1 = d 2ˢ},
     * with {@code d} odd, and {@code n} is prime if for each base {@code a}, {@code aᵈ ≡ 1}, or {@code a^(d 2ʳ) ≡ -1}
     * for some {@code r < s}, modulo {@code n}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Miller%E2%80%93Rabin_primality_test">Wikipedia: Miller–Rabin primality test</a>
     */
    private static boolean millerRabin(long n) {
        BigInteger bn = BigInteger.valueOf(n);
        BigInteger minusOne = bn.subtract(BigInteger.ONE);
        int s = minusOne.getLowestSetBit();
        BigInteger d = minusOne.shiftRight(s);
        for (long a : MILLER_RABIN_BASES) {
            BigInteger x = BigInteger.valueOf(a).modPow(d, bn);
            if (x.equals(BigInteger.ONE) || x.equals(minusOne)) {
                continue;
            }
            boolean composite = true;
            for (int r = 1; r < s; r++) {
                x = x.multiply(x).mod(bn);
                if (x.equals(minusOne)) {
                    composite = false;
                    break;
                }
            }
            if (composite) {
                return false;
            }
        }
        return true;
    }

    /**
     * The primes that {@link #previousPrime} found: the same ones are asked for again and again, as by modular
     * algorithms, which use the primes below {@code 2³¹} one after another.
     */
    private static final Map<Long, Long> PREVIOUS_PRIMES = new ConcurrentHashMap<>();

    /**
     * The largest prime below {@code n}. Remembered, see {@link #PREVIOUS_PRIMES}.
     *
     * @param n a number larger than {@code 2}
     * @return the largest prime smaller than it
     * @throws IllegalArgumentException if there is none, if {@code n ≤ 2}
     * @since 1.1
     */
    public static long previousPrime(long n) {
        if (n <= 2) {
            throw new IllegalArgumentException("There is no prime below " + n);
        }
        return PREVIOUS_PRIMES.computeIfAbsent(n, m -> {
            long candidate = m - 1;
            while (!isPrime(candidate)) {
                candidate--;
            }
            return candidate;
        });
    }

    public static long nextPrime(long n) {
        if (n < 2) {
            return 2;
        }
        if (n % 2 == 0) {
            n++;
        } else {
            n += 2;
        }
        while (!isPrime(n)) {
            n += 2;
        }
        return n;
    }

    /**
     * Returns a stream of the prime factors of the given number.
     * <p>
     * The stream is ordered and contains each prime factor as many times as it occurs in the factorization.
     * </p>
     * <p>
     * For example, {@code primeFactorization(12)} will return {@code 2, 2, 3}.
     * </p>
     *
     * @param number the number to factorize
     * @return a stream of the prime factors
     */
    public static LongStream primeFactorization(long number) {
        final long argument = Math.abs(number);
        if (argument <= 1) {
            return LongStream.empty();
        }
        Spliterator.OfLong spliterator = new Spliterators.AbstractLongSpliterator(Long.MAX_VALUE,
               Spliterator.ORDERED | Spliterator.IMMUTABLE | Spliterator.NONNULL) {
            long n = argument;
            boolean evens = true;
            long sqrt;
            long i;

            @Override
            public boolean tryAdvance(LongConsumer action) {
                if (evens) {
                    if (n % 2 == 0) {
                        action.accept(2);
                        n /= 2;
                        return true;
                    }
                    evens = false;
                    sqrt = (long) Math.sqrt(n);
                    i = 3;
                }
                while (i <= sqrt) {
                    if (n % i == 0) {
                        action.accept(i);
                        n /= i;
                        return true;
                    }
                    i += 2;
                }
                if (n > 2) {
                    action.accept(n);
                    n = 1;
                    return true;
                }
                return false;
            }

        };
        return StreamSupport.longStream(spliterator, false);
    }

    public static boolean isPrimePower(long argument) {
        return primeFactorization(argument)
            .distinct()
            .limit(2)
            .count() == 1;
    }

    /**
     * Checks whether {@code n} is a power of {@code p}.
     * @return the exponent, or {@code -1} if it's not.
     */
    public static long checkPower(long n, final long p) {
        int k = 0;
        while (n > 1 && n % p == 0) {
            n /= p;
            k++;
        }
        if (n == 1) {
            return k;
        } else {
            return -1;
        }
    }

    /**
     * Finds out which integer power the argument can be.
     * @return an array of 2 ints {@code (i, j)}, such that {@code i^j == n},  for smallest possible {@code i}. If there is no such combination, then {@code (0,0)}
     * @param n The number to check
     *
     */
    public static int[] checkPower(final long n) {
        long p = 2;
        while(p * p <= n) {
            long found = checkPower(n, p);
            if (found > 0) {
                return new int[]{(int) p, (int)found};
            }
            p++;
        }
        return new int[] {0, 0};
    }

    /**
     * Returns the greatest common divisor of two long integers.
     * <p>
     * Uses <a href="https://en.wikipedia.org/wiki/Euclidean_algorithm">Euclid's algorithm</a>.

     * @param n1 the first integer
     * @param n2 the second integer
     * @return the greatest common divisor of {@code n1} and {@code n2}, not negative, and {@code 0} only of two zeros
     */
    public static long gcd(long n1, long n2) {
        return gcdByEuclidsAlgorithm(n1, n2);
    }

     /**
     * Returns the greatest common divisor of two integers.
     * <p>
     * Uses <a href="https://en.wikipedia.org/wiki/Euclidean_algorithm">Euclid's algorithm</a>.
     *
     * @param n1 the first integer
     * @param n2 the second integer
     * @return the greatest common divisor of {@code n1} and {@code n2}
     */
    public static int gcd(int n1, int n2) {
        return (int) gcdByEuclidsAlgorithm(n1, n2);
    }

    /**
     * The largest integer that is at most {@code a / b}, like {@link Math#floorDiv(long, long)}, but of
     * {@link BigInteger}s, of which {@link BigInteger#divide(BigInteger)} rounds towards zero: {@code ⌊-7 / 2⌋ = -4}.
     *
     * @param a the dividend
     * @param b the divisor
     * @return {@code ⌊a / b⌋}
     * @throws ArithmeticException if {@code b} is zero
     * @see <a href="https://en.wikipedia.org/wiki/Floor_and_ceiling_functions">Wikipedia: Floor and ceiling functions</a>
     * @since 1.1
     */
    public static BigInteger floorDiv(BigInteger a, BigInteger b) {
        BigInteger[] division = a.divideAndRemainder(b);
        return division[1].signum() != 0 && division[1].signum() != b.signum() ? division[0].subtract(BigInteger.ONE) : division[0];
    }

    /**
     * The integer {@code n}-th root, rounded down: the largest {@code r} with {@code rⁿ ≤ a}. Found by bisection,
     * between {@code 0} and {@code 2^(⌊log₂ a⌋ / n + 1)}.
     *
     * @param a a non-negative integer
     * @param n the index of the root, at least {@code 1}
     * @throws IllegalArgumentException if {@code a} is negative, or {@code n} is smaller than {@code 1}
     * @see <a href="https://en.wikipedia.org/wiki/Integer_square_root#Algorithm_using_binary_search">Wikipedia: Integer square root, Algorithm using binary search</a>
     * @see <a href="https://en.wikipedia.org/wiki/Bisection_method">Wikipedia: Bisection method</a>
     * @since 1.1
     */
    public static BigInteger floorRoot(BigInteger a, int n) {
        if (a.signum() < 0 || n < 1) {
            throw new IllegalArgumentException("No integer root " + n + " of " + a);
        }
        if (n == 1 || a.signum() == 0) {
            return a;
        }
        BigInteger low = BigInteger.ZERO;
        BigInteger high = BigInteger.ONE.shiftLeft((a.bitLength() - 1) / n + 1);
        // low^n <= a < high^n
        while (high.subtract(low).compareTo(BigInteger.ONE) > 0) {
            BigInteger middle = low.add(high).shiftRight(1);
            if (middle.pow(n).compareTo(a) <= 0) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    /**
     * A simplified {@code n}-th root of a positive integer: {@code ⁿ√d = outside ∏ ᵐ√radicands[m]}, for {@code m}
     * dividing {@code n}, see {@link #simplifiedRoot(BigInteger, int, long)}.
     *
     * @param outside   the integer before the roots
     * @param radicands for each index {@code m} of a root, at least {@code 2}, the integer under it, which has no
     *                  {@code p}-th power as a factor, for any prime {@code p} that divides {@code m}
     * @since 1.1
     */
    public record SimplifiedRoot(BigInteger outside, SortedMap<Integer, BigInteger> radicands) {
    }

    /**
     * The {@code n}-th root of a positive integer, simplified: as an integer times a product of roots of different
     * indices. For {@code d = ∏ pᵉ}, each {@code p^(e / n)} is {@code p^⌊e / n⌋} times {@code ᵐ√(pᵏ)}, for
     * {@code e mod n = k n / m}, with {@code k} and {@code m} coprime, and those of the same index {@code m} are one root.
     * So {@code √8} is {@code 2 √2}, {@code ∜4} is {@code √2}, and {@code ⁶√108 = ⁶√(2² 3³)} is {@code √3 ∛2}. Then each
     * {@code xᵐ - radicand} is irreducible.
     * <p>
     * The primes are looked for below {@code maxPrime}; what is left of {@code d} is taken as the power of an integer
     * that is not a power itself, as if it were prime.
     *
     * @param d        a positive integer
     * @param n        the index of the root, at least {@code 1}
     * @param maxPrime below which primes are looked for
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Simplified_form_of_a_radical_expression">Wikipedia: nth root, Simplified form of a radical expression</a>
     * @since 1.1
     */
    public static SimplifiedRoot simplifiedRoot(BigInteger d, int n, long maxPrime) {
        if (d.signum() <= 0 || n < 1) {
            throw new IllegalArgumentException("No simplified root " + n + " of " + d);
        }
        BigInteger outside = BigInteger.ONE;
        SortedMap<Integer, BigInteger> radicands = new TreeMap<>();
        for (Map.Entry<BigInteger, Integer> factor : factors(d, maxPrime).entrySet()) {
            BigInteger p = factor.getKey();
            int e = factor.getValue();
            outside = outside.multiply(p.pow(e / n));
            int k = e % n;
            if (k > 0) {
                int g = gcd(k, n);
                radicands.merge(n / g, p.pow(k / g), BigInteger::multiply);
            }
        }
        return new SimplifiedRoot(outside, Collections.unmodifiableSortedMap(radicands));
    }

    /**
     * The factors of a positive integer, with their exponents: the primes below {@code maxPrime}, and what is left, as
     * a power of an integer that is not a power itself.
     */
    private static SortedMap<BigInteger, Integer> factors(BigInteger d, long maxPrime) {
        SortedMap<BigInteger, Integer> result = new TreeMap<>();
        for (long p = 2; p < maxPrime && BigInteger.valueOf(p).pow(2).compareTo(d) <= 0; p++) {
            BigInteger bp = BigInteger.valueOf(p);
            while (d.mod(bp).signum() == 0) {
                d = d.divide(bp);
                result.merge(bp, 1, Integer::sum);
            }
        }
        if (d.compareTo(BigInteger.ONE) > 0) {
            int exponent = 1;
            for (int k = d.bitLength(); k >= 2; k--) {
                BigInteger root = floorRoot(d, k);
                if (root.compareTo(BigInteger.ONE) > 0 && root.pow(k).equals(d)) {
                    d = root;
                    exponent = k;
                    break;
                }
            }
            result.merge(d, exponent, Integer::sum);
        }
        return result;
    }


    /**
     * Straightforward implementation of the factorial function.
     * @param value the value to take the factorial of
     * @return the factorial: {@code value!}
    */
    public static long factorial(@Min(0) int value) {
        if (value < 0) {
            throw new InvalidFactorial("Cannot take factorial of negative", Integer.toString(value));
        }
        long i = 1;
        long answer = 1;
        while(++i <= value) {
            Utils.checkInterrupted();
            answer *= i;
        }
        return answer;
    }


    public static BigInteger bigIntegerFactorial(BigInteger value)  {
        if (value.signum() == -1) {
            throw new InvalidFactorial("Cannot take factorial of negative integer", value.toString());
        }
        return product(1, value.longValueExact(), 1);
    }

    /**
     * Below how many factors {@link #product(long, long, long)} multiplies them one by one. Our choice.
     */
    private static final int PRODUCT_TREE_LEAF = 16;

    /**
     * The product of {@code from}, {@code from + step}, ..., up to {@code to}, of positive numbers, as a product tree:
     * the products of both halves, multiplied, so that mostly numbers of about the same size are multiplied, which
     * {@link BigInteger#multiply(BigInteger)} does much faster (by the algorithms of Karatsuba and Toom–Cook) than
     * multiplying by the factors one by one.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Factorial#Computation">Wikipedia: Factorial, Computation</a>
     */
    private static BigInteger product(long from, long to, long step) {
        if (to < from) {
            return BigInteger.ONE;
        }
        long count = (to - from) / step + 1;
        if (count <= PRODUCT_TREE_LEAF) {
            Utils.checkInterrupted();
            BigInteger result = BigInteger.ONE;
            for (long i = from; i <= to; i += step) {
                result = result.multiply(BigInteger.valueOf(i));
            }
            return result;
        }
        long middle = from + (count / 2) * step;
        return product(from, middle - step, step).multiply(product(middle, to, step));
    }
    /**
     * Using a cache for already calculated sub factorials, will because of the recursive nature of the calculation speed
     * up things a lot for bigger values.
     */
    private static final Map<BigInteger, BigInteger> SUBFACT_CACHE = new HashMap<>();


    public static  BigInteger bigIntegerSubfactorial(BigInteger value) {
        if (value.signum() == -1) {
            throw new InvalidFactorial("Cannot take subfactorial of negative integer", value.toString());
        }
        return bigIntegerSubfactorial(value, SUBFACT_CACHE);
    }

    public static BigInteger pow(BigInteger base, BigInteger e) {


        if (base.equals(BigInteger.ZERO)) {
           if (e.signum() == 0) {
               return BigInteger.ONE;
           }
           if (e.signum() < 0) {
               throw new IllegalPowerException("Cannot raise to negative power", base + TextUtils.superscript(e.toString()));
           }

           return BigInteger.ZERO;
        }
        if (base.equals(BigInteger.ONE)) {
            return BigInteger.ONE;
        }
        BigInteger result = BigInteger.ONE;
        long maxBits = ConfigurationService.getConfigurationAspect(MathContextConfiguration.class).getMaxBits();
        // branching will make this slow
       while (e.signum() > 0) {
           Utils.checkInterrupted();
           result = result.multiply(base);
           if (result.bitLength() > maxBits) {
               throw new OverflowException("Too big", base + TextUtils.superscript(e.toString()));
           }
           e = e.add(BigInteger.ONE.negate());
       }
       return result;
   }

   public static long modPow(long base, long exponent, long modulus){
       if (modulus == 1) return 0;
       long result = 1;
       base = Math.floorMod(base, modulus);
       while (exponent > 0) {
           if ((exponent & 1) == 1) {
               result = (result * base) % modulus;
           }
           exponent >>= 1;
           base = (base * base) % modulus;
       }
       return result;
   }

    private static synchronized  BigInteger bigIntegerSubfactorial(BigInteger n, Map<BigInteger, BigInteger> answers) {
        if (n.equals(BigInteger.ZERO)) {
            return BigInteger.ONE;
        }
        if (n.equals(BigInteger.ONE)) {
            return BigInteger.ZERO;
        }
        Utils.checkInterrupted();
        BigInteger nMinusOne = n.add(MINUS_ONE);
        BigInteger nMinusOneSub = answers.get(nMinusOne);
        if (nMinusOneSub == null) {
            nMinusOneSub =  bigIntegerSubfactorial(nMinusOne, answers);
            answers.put(nMinusOne, nMinusOneSub);
        }
        BigInteger nMinusTwo = n.add(MINUS_TWO);
        BigInteger nMinusTwoSub = answers.get(nMinusTwo);
        if (nMinusTwoSub == null) {
             nMinusTwoSub = bigIntegerSubfactorial(nMinusTwo, answers);
             answers.put(nMinusTwo, nMinusTwoSub);
        }
        return nMinusOne.multiply(nMinusOneSub.add(nMinusTwoSub));
    }

    public static  BigInteger bigIntegerDoubleFactorial(BigInteger value) {
        if (value.signum() == -1) {
            throw new InvalidFactorial("Cannot take subfactorial of negative integer", value.toString());
        }
        long n = value.longValueExact();
        return product(n % 2 == 0 ? 2 : 1, n, 2);

    }

    static long gcdByEuclidsAlgorithm(final long n1, final long n2) {
        long a = Math.abs(n1);
        long b = Math.abs(n2);
        while (b != 0) {
            long remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    /**
     * The least common multiple of two integers, not negative: {@code |a b| / gcd(a, b)}, and {@code 0} if one of them
     * is {@code 0}.
     *
     * @param a the first integer
     * @param b the second integer
     * @return the least common multiple of {@code a} and {@code b}
     * @throws ArithmeticException if it doesn't fit in a {@code long}
     * @see <a href="https://en.wikipedia.org/wiki/Least_common_multiple">Wikipedia: Least common multiple</a>
     * @since 1.1
     */
    public static long lcm(long a, long b) {
        if (a == 0 || b == 0) {
            return 0;
        }
        return Math.multiplyExact(Math.abs(a) / gcd(a, b), Math.abs(b));
    }

    /**
     * The least common multiple of two integers, not negative, see {@link #lcm(long, long)}.
     *
     * @param a the first integer
     * @param b the second integer
     * @return the least common multiple of {@code a} and {@code b}
     * @since 1.1
     */
    public static BigInteger lcm(BigInteger a, BigInteger b) {
        if (a.signum() == 0 || b.signum() == 0) {
            return BigInteger.ZERO;
        }
        return a.divide(a.gcd(b)).multiply(b).abs();
    }

    /**
     * The inverse of {@code a} modulo {@code m}: the {@code x} from {@code 0} to {@code m - 1} with
     * {@code a x ≡ 1 (mod m)}, by the extended Euclidean algorithm.
     *
     * @param a the number, which must be coprime to {@code m}
     * @param m the modulus, positive
     * @return the inverse of {@code a} modulo {@code m}
     * @throws ArithmeticException if {@code a} and {@code m} are not coprime
     * @see <a href="https://en.wikipedia.org/wiki/Modular_multiplicative_inverse#Extended_Euclidean_algorithm">Wikipedia: Modular multiplicative inverse, Extended Euclidean algorithm</a>
     * @since 1.1
     */
    public static long modInverse(long a, long m) {
        ExtendedGcd extended = extendedGcd(Math.floorMod(a, m), m);
        if (extended.gcd() != 1) {
            throw new ArithmeticException(a + " has no inverse modulo " + m);
        }
        return Math.floorMod(extended.x(), m);
    }

    /**
     * The greatest common divisor of two numbers, with Bézout coefficients for it.
     *
     * @param gcd the greatest common divisor, never negative
     * @param x the coefficient of the first number
     * @param y the coefficient of the second number
     * @see #extendedGcd(long, long)
     * @since 1.1
     */
    public record ExtendedGcd(long gcd, long x, long y) {
    }

    /**
     * The greatest common divisor {@code g} of {@code a} and {@code b}, and integers {@code x} and {@code y} with
     * {@code a x + b y = g}, by the extended Euclidean algorithm.
     *
     * @param a a number
     * @param b another number
     * @return {@code g}, {@code x} and {@code y}, with {@code g} not negative
     * @see <a href="https://en.wikipedia.org/wiki/Extended_Euclidean_algorithm">Wikipedia: Extended Euclidean algorithm</a>
     * @since 1.1
     */
    public static ExtendedGcd extendedGcd(long a, long b) {
        long oldR = a;
        long r = b;
        long oldX = 1;
        long x = 0;
        long oldY = 0;
        long y = 1;
        while (r != 0) {
            long q = oldR / r;
            long next = oldR - q * r;
            oldR = r;
            r = next;
            next = oldX - q * x;
            oldX = x;
            x = next;
            next = oldY - q * y;
            oldY = y;
            y = next;
        }
        return oldR < 0 ? new ExtendedGcd(-oldR, -oldX, -oldY) : new ExtendedGcd(oldR, oldX, oldY);
    }

    /**
     * The symmetric remainder of {@code a} modulo {@code m}: the {@code r ≡ a (mod m)} with {@code -m / 2 < r ≤ m / 2},
     * so that small negative numbers are recognized as such, e.g. in the coefficients of a polynomial calculated modulo
     * a number larger than twice their absolute values.
     *
     * @param a the number
     * @param m the modulus, positive
     * @return {@code a} modulo {@code m}, from {@code -m / 2} (exclusive) to {@code m / 2}
     * @see <a href="https://en.wikipedia.org/wiki/Modular_arithmetic#Integers_modulo_m">Wikipedia: Modular arithmetic, Integers modulo m</a>
     * @since 1.1
     */
    public static BigInteger symmetricRemainder(BigInteger a, BigInteger m) {
        // already reduced numbers, which is often so, need no division
        BigInteger result = a.signum() >= 0 && a.compareTo(m) < 0 ? a : a.mod(m);
        return result.compareTo(m.shiftRight(1)) > 0 ? result.subtract(m) : result;
    }

    /**
     * {@link #symmetricRemainder(BigInteger, BigInteger)} of {@code long}s.
     *
     * @param a the number
     * @param m the modulus, positive
     * @return {@code a} modulo {@code m}, from {@code -m / 2} (exclusive) to {@code m / 2}
     * @since 1.1
     */
    public static long symmetricRemainder(long a, long m) {
        long result = Math.floorMod(a, m);
        return result > m / 2 ? result - m : result;
    }

    /**
     * By the Chinese remainder theorem, the number {@code x} from {@code 0} to {@code m p - 1} with {@code x ≡ u (mod m)}
     * and {@code x ≡ v (mod p)}, for {@code m} and {@code p} coprime: {@code x = u + m ((v - u) m⁻¹ mod p)}, of
     * {@code u} modulo {@code m}. This is how results calculated modulo several primes are combined, one prime at a time.
     *
     * @param u the remainder modulo {@code m}
     * @param m the modulus (the product of the primes so far), positive
     * @param v the remainder modulo {@code p}
     * @param p the (prime) modulus, from {@code 2} to {@code 2³¹}
     * @param inverse the inverse of {@code m} modulo {@code p}, see {@link #modInverse(long, long)}, which is the same
     *                for many numbers combined with the same moduli
     * @return the remainder modulo {@code m p}
     * @see <a href="https://en.wikipedia.org/wiki/Chinese_remainder_theorem#Using_the_existence_construction">Wikipedia: Chinese remainder theorem, Using the existence construction</a>
     * @since 1.1
     */
    public static BigInteger chineseRemainder(BigInteger u, BigInteger m, long v, long p, long inverse) {
        BigInteger reduced = u.signum() < 0 || u.compareTo(m) >= 0 ? u.mod(m) : u;
        long pu = reduced.mod(BigInteger.valueOf(p)).longValue();
        // both factors are below p ≤ 2³¹, so their product fits in a long
        long k = Math.floorMod(v - pu, p) * inverse % p;
        return reduced.add(m.multiply(BigInteger.valueOf(k)));
    }

    /**
     * {@link #chineseRemainder(BigInteger, BigInteger, long, long, long)}, of which the inverse of {@code m} modulo {@code p}
     * is calculated.
     *
     * @param u the remainder modulo {@code m}
     * @param m the modulus, positive
     * @param v the remainder modulo {@code p}
     * @param p the (prime) modulus, from {@code 2} to {@code 2³¹}
     * @return the remainder modulo {@code m p}
     * @throws ArithmeticException if {@code m} and {@code p} are not coprime
     * @since 1.1
     */
    public static BigInteger chineseRemainder(BigInteger u, BigInteger m, long v, long p) {
        return chineseRemainder(u, m, v, p, modInverse(m.mod(BigInteger.valueOf(p)).longValue(), p));
    }


    /**
     * @see ComparableUtils#max(Comparable, Comparable[])
     */
    public static int max(int value, int... values) {
        int result = value;
        for (int v : values) {
            if (v > result) {
                result = v;
            }
        }
        return result;
    }
    public static BigInteger catalan(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("Catalan number undefined for negative n");
        }
        if (n <= 1) {
            return BigInteger.ONE;
        }

        BigInteger numerator = BigInteger.ONE;
        BigInteger denominator = BigInteger.ONE;

        for (int i = 2; i <= n; i++) {
            numerator = numerator.multiply(BigInteger.valueOf(n + i));
            denominator = denominator.multiply(BigInteger.valueOf(i));
        }

        return numerator.divide(denominator);
    }

}
