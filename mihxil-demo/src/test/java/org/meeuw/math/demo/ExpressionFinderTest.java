package org.meeuw.math.demo;

import lombok.extern.log4j.Log4j2;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.logging.Level;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.statistics.time.StatisticalDurationImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Log4j2
class ExpressionFinderTest {

    ExpressionFinder<RationalNumber> finder = new ExpressionFinder.Impl<>(RationalNumbers.INSTANCE, Level.INFO);

    @Test
    void find24() {
        ExpressionFinder.Result found = finder.find("24", "8 8 3 3");
        List<ExpressionFinder.Match> list = found.stream().toList();
        log.info(() -> "Found %s -> %s".formatted(found, list));
    }

    @Test
    void findWith() {
        List<String> found = new ArrayList<>();
        List<String> mathml = new ArrayList<>();
        long[] progress = new long[1];
        ExpressionFinder.Summary summary = ExpressionFinder.findWith("24", "8 8 3 3", new ExpressionFinder.Listener() {
            @Override
            public void progress(long considered, long tried, long total) {
                progress[0] = tried;
            }

            @Override
            public void match(ExpressionFinder.Match match) {
                found.add(match.text());
                mathml.add(match.mathml());
            }
        });
        assertThat(found).containsExactly("8 / (3 - (8 / 3)) = 24");
        assertThat(mathml).containsExactly(
            "<math xmlns=\"http://www.w3.org/1998/Math/MathML\"><mfrac><mrow><mn>8</mn></mrow><mrow><mrow><mn>3</mn><mo>−</mo><mfrac><mrow><mn>8</mn></mrow><mrow><mn>3</mn></mrow></mfrac></mrow></mrow></mfrac></math>");
        assertThat(summary.field()).isEqualTo("ℚ");
        assertThat(summary.matches()).isEqualTo(1);
        assertThat(summary.tries()).isEqualTo(progress[0]);
    }

    @Test
    void powers() {
        assertThat(finder.find("8", "2 3").stream().map(ExpressionFinder.Match::text)).containsExactly("2 ^ 3 = 8");
        assertThat(finder.find("1/8", "2 -3").stream().map(ExpressionFinder.Match::text)).containsExactly("2 ^ -3 = ¹⁄₈");
        // the example of the demo, which needs a power
        assertThat(finder.find("24", "6 6 9 9").stream().map(ExpressionFinder.Match::text)).containsExactly("(6 ^ (9 - 6)) / 9 = 24");
        // only with an integer exponent
        assertThat(finder.find("2", "4 1/2").stream().map(ExpressionFinder.Match::text)).containsExactly("4 ⋅ ¹⁄₂ = 2");
    }

    /**
     * {@code 9^(9^9)} is among what is tried, but not calculated: its exponent is larger than
     * {@link ExpressionFinder#MAX_EXPONENT}.
     */
    @Test
    @Timeout(10)
    void largePowers() {
        assertThat(finder.find("1", "9 9 9").stream().map(ExpressionFinder.Match::text)).contains("(9 / 9) ^ 9 = 1", "9 ^ (9 - 9) = 1");
    }

    @Test
    void findWithCancelled() {
        assertThatThrownBy(() -> ExpressionFinder.findWith("24", "8 8 3 3", new ExpressionFinder.Listener() {
            @Override
            public void match(ExpressionFinder.Match match) {
            }

            @Override
            public boolean cancelled() {
                return true;
            }
        })).isInstanceOf(CancellationException.class);
    }

    @Test
    @Disabled("no assertions, takes a bit long")
    void find120() {
        StatisticalDurationImpl duration = new StatisticalDurationImpl();
        for (int i = 0; i < 5; i++) {
            Instant start = Instant.now();
            ExpressionFinder.Result found = finder.find("120", "4 7 7 7 8");
            List<ExpressionFinder.Match> list = found.stream()
                .toList();
            Duration d = Duration.between(start, Instant.now());
            duration.enter(d);
            log.info(() -> "Found %s ->%s (%s)".formatted(found, list, d));
        }
        log.info(() -> "Found: %s".formatted(duration.toString()));
    }
}
