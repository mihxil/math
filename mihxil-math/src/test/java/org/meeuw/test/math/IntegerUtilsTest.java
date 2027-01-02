package org.meeuw.test.math;

import lombok.extern.java.Log;

import java.math.*;
import java.util.Map;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.*;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.text.TextUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.IntegerUtils.MINUS_ONE;

@Log
class IntegerUtilsTest {



    @Test
    void checkPower() {
        assertThat(IntegerUtils.checkPower(128, 2)).isEqualTo(7);
        assertThat(IntegerUtils.checkPower(127, 2)).isEqualTo(-1);
        assertThat(IntegerUtils.checkPower(128)).containsExactly(2, 7);
        assertThat(IntegerUtils.checkPower(IntegerUtils.positivePow(7, 3))).containsExactly(7, 3);
        assertThat(IntegerUtils.checkPower(13)).containsExactly(0, 0);
    }

    @Test
    void checkPower2() {
        assertThat(IntegerUtils.checkPower(4)).containsExactly(2, 2);
    }

    @Test
    void gcd() {
        assertThat(IntegerUtils.gcd(123L, 13L)).isEqualTo(1L);
        assertThat(IntegerUtils.gcd(169L, 26L)).isEqualTo(13L);
        assertThat(IntegerUtils.gcd(10, 8)).isEqualTo(2);
        assertThat(IntegerUtils.gcd(8, 12)).isEqualTo(4);
        assertThat(IntegerUtils.gcd(-8, 12)).isEqualTo(4);
        assertThat(IntegerUtils.gcd(-8, -12)).isEqualTo(4);
        assertThat(IntegerUtils.gcd(8, -12)).isEqualTo(4);
        // never negative, also if the last remainder is of a negative number, and 0 only of two zeros
        assertThat(IntegerUtils.gcd(4L, -2L)).isEqualTo(2L);
        assertThat(IntegerUtils.gcd(-4L, 0L)).isEqualTo(4L);
        assertThat(IntegerUtils.gcd(0, 0)).isEqualTo(0);
    }

    @Test
    void lcm() {
        assertThat(IntegerUtils.lcm(4L, 6L)).isEqualTo(12L);
        assertThat(IntegerUtils.lcm(-4L, 6L)).isEqualTo(12L);
        assertThat(IntegerUtils.lcm(0L, 6L)).isEqualTo(0L);
        assertThat(IntegerUtils.lcm(BigInteger.valueOf(4), BigInteger.valueOf(-6))).isEqualTo(BigInteger.valueOf(12));
        assertThatThrownBy(() -> IntegerUtils.lcm(Long.MAX_VALUE, Long.MAX_VALUE - 1)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void extendedGcd() {
        assertThat(IntegerUtils.extendedGcd(240, 46)).isEqualTo(new IntegerUtils.ExtendedGcd(2, -9, 47));
        assertThat(IntegerUtils.extendedGcd(-4, 6)).isEqualTo(new IntegerUtils.ExtendedGcd(2, 1, 1));
        assertThat(IntegerUtils.extendedGcd(0, -5)).isEqualTo(new IntegerUtils.ExtendedGcd(5, 0, -1));
        assertThat(IntegerUtils.extendedGcd(0, 0)).isEqualTo(new IntegerUtils.ExtendedGcd(0, 1, 0));
    }

    @Test
    void modInverseAndModPow() {
        assertThat(IntegerUtils.modInverse(3, 7)).isEqualTo(5);
        assertThat(IntegerUtils.modInverse(-3, 7)).isEqualTo(2);
        assertThat(IntegerUtils.modInverse(2147483628L, 2147483629L)).isEqualTo(2147483628L);
        assertThatThrownBy(() -> IntegerUtils.modInverse(4, 8)).isInstanceOf(ArithmeticException.class);
        // of a negative base, not negative
        assertThat(IntegerUtils.modPow(-2, 3, 7)).isEqualTo(6);
    }

    @Test
    void floorDiv() {
        for (long a = -12; a <= 12; a++) {
            for (long b = -5; b <= 5; b++) {
                if (b != 0) {
                    assertThat(IntegerUtils.floorDiv(BigInteger.valueOf(a), BigInteger.valueOf(b)))
                        .as("⌊%d / %d⌋", a, b)
                        .isEqualTo(BigInteger.valueOf(Math.floorDiv(a, b)));
                }
            }
        }
        assertThatThrownBy(() -> IntegerUtils.floorDiv(BigInteger.ONE, BigInteger.ZERO)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void floorRoot() {
        for (int n = 1; n <= 7; n++) {
            for (long a = 0; a <= 3000; a++) {
                BigInteger r = IntegerUtils.floorRoot(BigInteger.valueOf(a), n);
                assertThat(r.pow(n)).as("⌊%d^(1/%d)⌋ = %s", a, n, r).isLessThanOrEqualTo(BigInteger.valueOf(a));
                assertThat(r.add(BigInteger.ONE).pow(n)).as("⌊%d^(1/%d)⌋ = %s", a, n, r).isGreaterThan(BigInteger.valueOf(a));
            }
        }
        BigInteger big = BigInteger.TEN.pow(60).add(BigInteger.ONE);
        assertThat(IntegerUtils.floorRoot(big.pow(3), 3)).isEqualTo(big);
        assertThat(IntegerUtils.floorRoot(big.pow(3).subtract(BigInteger.ONE), 3)).isEqualTo(big.subtract(BigInteger.ONE));
        assertThatThrownBy(() -> IntegerUtils.floorRoot(BigInteger.valueOf(-8), 3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> IntegerUtils.floorRoot(BigInteger.TEN, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "8     | 2 | 2 | {2=2}",
        "4     | 4 | 1 | {2=2}",
        "16    | 4 | 2 | {}",
        "108   | 6 | 1 | {2=3, 3=2}",
        "12    | 6 | 1 | {3=2, 6=3}",
        "72    | 3 | 2 | {3=9}",
        "1     | 5 | 1 | {}",
        "1000003000003000001 | 3 | 1000001 | {}",
    })
    void simplifiedRoot(String d, int n, String outside, String radicands) {
        IntegerUtils.SimplifiedRoot root = IntegerUtils.simplifiedRoot(new BigInteger(d), n, 10_000);
        assertThat(root.outside()).isEqualTo(new BigInteger(outside));
        assertThat(root.radicands().toString()).isEqualTo(radicands);
        BigInteger product = root.outside().pow(n);
        for (Map.Entry<Integer, BigInteger> r : root.radicands().entrySet()) {
            assertThat(n % r.getKey()).isZero();
            product = product.multiply(r.getValue().pow(n / r.getKey()));
        }
        assertThat(product).isEqualTo(new BigInteger(d));
    }


    @Test
    void digits() {
        assertThat(DigitUtils.fromDigits(1, 2, 3)).isEqualTo(123);

        assertThatThrownBy(() -> DigitUtils.fromDigitsInBase(4, 1, 2, 4)).isInstanceOf(IllegalArgumentException.class);

    }



    @ParameterizedTest
    @ValueSource(ints = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97, 101, 103, 107, 109, 113, 127, 131, 137, 139, 149, 151, 157, 163, 167, 173, 179, 181, 191, 193, 197, 199})
    void isPrime(int prime) {
        assertThat(IntegerUtils.isPrime(prime)).isTrue();
    }
    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 4, 6, 8, 9, 10, 12, 14, 15, 16, 18, 20, 21, 22, 24, 25, 26, 27, 28, 30, 32, 33, 34, 35, 36, 38, 39, 40, 42, 44, 45, 46, 48, 49, 50, 51, 52, 54, 55, 56, 57, 58, 60, 62, 63, 64, 65, 66, 68, 69, 70, 72, 74, 75, 76, 77, 78, 80, 81,82, 84, 85, 86, 87, 88, 90, 91, 92, 93, 94, 95, 96, 98, 99, 100})
    void isNotPrime(int composite) {
        assertThat(IntegerUtils.isPrime(composite)).isFalse();
    }


    @Test
    void factorization() {
        assertThat(IntegerUtils.primeFactorization(25)).containsExactly(5L, 5L);
        assertThat(IntegerUtils.primeFactorization(13)).containsExactly(13L);
        assertThat(IntegerUtils.primeFactorization(64)).containsExactly(2L, 2L, 2L, 2L, 2L, 2L);
        assertThat(IntegerUtils.primeFactorization(12345L)).containsExactly(3L, 5L, 823L);
        assertThat(IntegerUtils.primeFactorization(-12345L)).containsExactly(3L, 5L, 823L);
        assertThat(IntegerUtils.primeFactorization(1)).containsExactly();
        assertThat(IntegerUtils.primeFactorization(0)).containsExactly();
    }

    @Test
    void isNotPrimePower() {
        assertThat(IntegerUtils.isPrimePower(13 * 13 * 2 * 2)).isFalse();
    }
    @Test
    void isPrimePower() {
        assertThat(IntegerUtils.isPrimePower(13 * 13)).isTrue();
    }


    /**
     * Above {@code 2²⁴}, by the test of Miller–Rabin: the composites are strong pseudoprimes to the bases up to
     * {@code 7} and {@code 17}, and a Fermat number.
     */
    @ParameterizedTest
    @CsvSource({
        "16777259, true",
        "2147483647, true",
        "2305843009213693951, true",
        "9223372036854775783, true",
        "3215031751, false",
        "341550071728321, false",
        "4294967297, false",
    })
    void isPrimeOfLargeNumbers(long n, boolean prime) {
        assertThat(IntegerUtils.isPrime(n)).isEqualTo(prime);
    }

    @Test
    void previousPrime() {
        assertThat(IntegerUtils.previousPrime(3)).isEqualTo(2);
        assertThat(IntegerUtils.previousPrime(100)).isEqualTo(97);
        assertThat(IntegerUtils.previousPrime(2147483647L)).isEqualTo(2147483629L);
        assertThat(IntegerUtils.previousPrime(16777259L)).isEqualTo(16777213L);
        assertThatThrownBy(() -> IntegerUtils.previousPrime(2)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nextPrime() {
        assertThat(IntegerUtils.nextPrime(1)).isEqualTo(2);
        assertThat(IntegerUtils.nextPrime(13)).isEqualTo(17);
        assertThat(IntegerUtils.nextPrime(22)).isEqualTo(23);

    }



    @Test
    void positivePower10() {
        assertThatThrownBy(() -> IntegerUtils.positivePow10(-1)).isInstanceOf(IllegalPowerException.class);
        assertThat(IntegerUtils.positivePow10(2)).isEqualTo(100);
    }

    @Test
    void positivePower10TooBig() {
        assertThatThrownBy(() -> IntegerUtils.positivePow10(19)).isInstanceOf(IllegalPowerException.class);
        assertThat(IntegerUtils.positivePow10(18)).isEqualTo(1000000000000000000L);
    }

    @Test
    void positivePowerTooBig() {
        assertThat(IntegerUtils.positivePow(11, 18)).isEqualTo(5_559_917_313_492_231_481L);
        assertThatThrownBy( () -> IntegerUtils.positivePow(11, 19)).isInstanceOf(IllegalPowerException.class);

    }


    @Test
    void positivePower() {
        assertThatThrownBy(() -> IntegerUtils.positivePow(BigInteger.TEN, -1)).isInstanceOf(IllegalPowerException.class);
        assertThat(IntegerUtils.positivePow(BigInteger.TEN, 2)).isEqualTo(BigInteger.valueOf(100));
    }

    @Test
    void pow() {
        assertThat(IntegerUtils.pow(BigInteger.ZERO, BigInteger.ZERO)).isEqualTo(BigInteger.ONE);
        assertThat(IntegerUtils.pow(BigInteger.ZERO, BigInteger.ONE)).isEqualTo(BigInteger.ZERO);
        assertThat(IntegerUtils.pow(BigInteger.ZERO, BigInteger.TWO)).isEqualTo(BigInteger.ZERO);
        assertThatThrownBy(() -> IntegerUtils.pow(BigInteger.ZERO, BigInteger.valueOf(-1)))
            .isInstanceOf(IllegalPowerException.class)
        ;
    }

    @Property
    void factorization(@ForAll("positiveLongs") long random) {
        StringBuilder builder = new StringBuilder();

        assertThat(IntegerUtils.primeFactorization(random)
            .reduce(1L, (l1, l2) -> {
                if (!builder.isEmpty()) {
                    builder.append(" " + TextUtils.TIMES + " ");
                }
                builder.append(l2);
                return l1 * l2;
            })).isEqualTo(random);
        log.info("%s = %s (%s %s)".formatted(random, builder.toString(), IntegerUtils.isPrime((int) random), IntegerUtils.isPrimePower(random)));
    }


   @Test
   void sqrt() {
       assertThat(IntegerUtils.sqrt(4)).isEqualTo(2);
       assertThatThrownBy(() -> IntegerUtils.sqrt(5)).isInstanceOf(MathException.class);
   }
   @ParameterizedTest
   @ValueSource(longs = {0, 5, 2564287193236147620L, 9223372036854775806L, Long.MAX_VALUE })
   void floorSqrt(long value) {
       assertThat(IntegerUtils.floorSqrt(value)).isEqualTo(BigInteger.valueOf(value).sqrt().longValue());
   }
   @Test
   void floorSqrtNegative() {
       assertThatThrownBy(() -> IntegerUtils.floorSqrt(-1)).isInstanceOf(IllegalSqrtException.class);
   }

   @Test
   void timeTest() {
       {// warm up
           for (int i = 0; i < 10000000; i++) {
               BigInteger.valueOf(9223372036854775806L - i).sqrt().longValueExact();
           }
       }
       {
           long start = System.currentTimeMillis();
           for (int i = 0; i < 10000000; i++) {
               BigInteger.valueOf(9223372036854775806L - i).sqrt().longValueExact();
           }

           log.info("Time for 1 million floorSqrt calls: %s ms".formatted(System.currentTimeMillis() - start));
       }
       {
           long start = System.currentTimeMillis();
           for (int i = 0; i < 10000000; i++) {
               IntegerUtils.floorSqrt(9223372036854775806L - i);
           }
           log.info("Time for 1 million floorSqrt calls (using IntegerUtils): %s ms".formatted( System.currentTimeMillis() - start));
       }


   }

    @Test
    void factorial() {
        assertThat(IntegerUtils.factorial(4)).isEqualTo(24);
        assertThat(IntegerUtils.factorial(0)).isEqualTo(1);
        assertThatThrownBy(() -> IntegerUtils.factorial(-1)).isInstanceOf(InvalidFactorial.class);
    }

    @Test
    void bigfactorial() {
        assertThat(IntegerUtils.bigIntegerFactorial(BigInteger.valueOf(4L))).isEqualTo(24);
        assertThat(IntegerUtils.bigIntegerFactorial(BigInteger.ZERO)).isEqualTo(1);
        assertThatThrownBy(() -> IntegerUtils.bigIntegerFactorial(MINUS_ONE)).isInstanceOf(InvalidFactorial.class);
    }

    @Test
    void factorialsAsProductTree() {
        BigInteger factorial = BigInteger.ONE;
        BigInteger[] doubleFactorials = {BigInteger.ONE, BigInteger.ONE};
        for (int n = 1; n <= 200; n++) {
            factorial = factorial.multiply(BigInteger.valueOf(n));
            doubleFactorials[n % 2] = doubleFactorials[n % 2].multiply(BigInteger.valueOf(n));
            assertThat(IntegerUtils.bigIntegerFactorial(BigInteger.valueOf(n))).isEqualTo(factorial);
            assertThat(IntegerUtils.bigIntegerDoubleFactorial(BigInteger.valueOf(n))).isEqualTo(doubleFactorials[n % 2]);
        }
        assertThat(IntegerUtils.bigIntegerDoubleFactorial(BigInteger.ZERO)).isEqualTo(1);
    }

    @Test
    void subfactorial() {
        assertThat(IntegerUtils.bigIntegerSubfactorial(BigInteger.valueOf(4L))).isEqualTo(9);
        assertThat(IntegerUtils.bigIntegerSubfactorial(BigInteger.valueOf(9L))).isEqualTo(133_496L);
        assertThat(IntegerUtils.bigIntegerSubfactorial(BigInteger.ZERO)).isEqualTo(1);
        assertThatThrownBy(() -> IntegerUtils.bigIntegerSubfactorial(MINUS_ONE)).isInstanceOf(InvalidFactorial.class);
    }

    @Test
    void doubleFactorial() {
        assertThat(IntegerUtils.bigIntegerDoubleFactorial(BigInteger.valueOf(9L))).isEqualTo(945);
        assertThat(IntegerUtils.bigIntegerDoubleFactorial(BigInteger.valueOf(8L))).isEqualTo(384);

        assertThat(IntegerUtils.bigIntegerDoubleFactorial(BigInteger.ZERO)).isEqualTo(1);
        assertThatThrownBy(() -> IntegerUtils.bigIntegerDoubleFactorial(BigInteger.valueOf(-1))).isInstanceOf(InvalidFactorial.class);
    }


    @Test
    void log10() {
        long start = System.currentTimeMillis();
        int d = 0;
        for (int i = 0; i < 1000000L; i++) {
            d = IntegerUtils.log10(123456789);
        }
        log.info("%s : %s".formatted(d, System.currentTimeMillis() - start));
        assertThat(IntegerUtils.log10(10)).isEqualTo(1);
        assertThat(IntegerUtils.log10(100)).isEqualTo(2);
        assertThat(IntegerUtils.log10(20)).isEqualTo(1);
    }

    @Test
    void max() {
        assertThat(IntegerUtils.max(1, 2, 3)).isEqualTo(3);
        assertThat(IntegerUtils.max(1, 2, 3, 4, 5)).isEqualTo(5);
        assertThat(IntegerUtils.max(1, 2, -3)).isEqualTo(2);
        assertThat(IntegerUtils.max(-1, -2, -3)).isEqualTo(-1);
    }


    @ParameterizedTest
    @ValueSource(ints = {0, 1, 4, 9, 16, 25})
    void isSquare(int i) {
        assertThat(IntegerUtils.isSquare(i)).isTrue();
        assertThat(IntegerUtils.isSquare(BigInteger.valueOf(i))).isTrue();
    }
    @ParameterizedTest
    @ValueSource(ints = {-25, -24, 27, 27})
    void isNotSquare(int i) {
        assertThat(IntegerUtils.isSquare(i)).isFalse();
        assertThat(IntegerUtils.isSquare(BigInteger.valueOf(i))).isFalse();
    }

    @Provide
    Arbitrary<Long> positiveLongs() {
        return Arbitraries.randomValue(random -> (long) random.nextInt(1_000_000_000));
    }

    @Test
    void symmetricRemainder() {
        assertThat(IntegerUtils.symmetricRemainder(6, 7)).isEqualTo(-1);
        assertThat(IntegerUtils.symmetricRemainder(3, 7)).isEqualTo(3);
        assertThat(IntegerUtils.symmetricRemainder(-4, 7)).isEqualTo(3);
        // of an even modulus, m / 2 itself, and not -m / 2
        assertThat(IntegerUtils.symmetricRemainder(5, 10)).isEqualTo(5);
        assertThat(IntegerUtils.symmetricRemainder(-5, 10)).isEqualTo(5);
        assertThat(IntegerUtils.symmetricRemainder(BigInteger.valueOf(16), BigInteger.TEN)).isEqualTo(BigInteger.valueOf(-4));
        assertThat(IntegerUtils.symmetricRemainder(BigInteger.valueOf(-16), BigInteger.TEN)).isEqualTo(BigInteger.valueOf(4));
    }

    @Test
    void chineseRemainder() {
        // x ≡ 2 (mod 3), x ≡ 3 (mod 5), x ≡ 2 (mod 7): x = 23, one prime at a time
        BigInteger x = IntegerUtils.chineseRemainder(BigInteger.TWO, BigInteger.valueOf(3), 3, 5);
        assertThat(x).isEqualTo(BigInteger.valueOf(8));
        x = IntegerUtils.chineseRemainder(x, BigInteger.valueOf(15), 2, 7);
        assertThat(x).isEqualTo(BigInteger.valueOf(23));
        // also of a remainder that is negative, or not reduced, and of primes near 2³¹
        long p = 2147483647L;
        long q = 2147483629L;
        BigInteger value = BigInteger.valueOf(-123456789012345L);
        BigInteger combined = IntegerUtils.chineseRemainder(value, BigInteger.valueOf(p), value.mod(BigInteger.valueOf(q)).longValue(), q);
        BigInteger pq = BigInteger.valueOf(p).multiply(BigInteger.valueOf(q));
        assertThat(combined).isEqualTo(value.mod(pq));
        assertThat(IntegerUtils.symmetricRemainder(combined, pq)).isEqualTo(value);
    }
}
