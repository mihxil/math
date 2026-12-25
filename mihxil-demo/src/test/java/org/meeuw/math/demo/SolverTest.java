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

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.statistics.time.StatisticalDurationImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Log4j2
class SolverTest {

    Solver<RationalNumber> solver = new Solver.Impl<>(RationalNumbers.INSTANCE, Level.INFO);

    @Test
    void solve1() {
        Solver.SolverResult solve = solver.solve("24", "8 8 3 3");
        List<String> list = solve.stream().toList();
        log.info(() -> "Solved %s -> %s".formatted(solve, list));
    }

    @Test
    void solveWith() {
        List<String> found = new ArrayList<>();
        long[] progress = new long[1];
        Solver.Summary summary = Solver.solveWith("24", "8 8 3 3", new Solver.Listener() {
            @Override
            public void progress(long considered, long tried, long total) {
                progress[0] = tried;
            }

            @Override
            public void match(String expression) {
                found.add(expression);
            }
        });
        assertThat(found).containsExactly("8 / (3 - (8 / 3)) = 24");
        assertThat(summary.field()).isEqualTo("ℚ");
        assertThat(summary.matches()).isEqualTo(1);
        assertThat(summary.tries()).isEqualTo(progress[0]);
    }

    @Test
    void solveWithCancelled() {
        assertThatThrownBy(() -> Solver.solveWith("24", "8 8 3 3", new Solver.Listener() {
            @Override
            public void match(String expression) {
            }

            @Override
            public boolean cancelled() {
                return true;
            }
        })).isInstanceOf(CancellationException.class);
    }

    @Test
    @Disabled("no assertions, takes a bit long")
    void solve2() {
        StatisticalDurationImpl duration = new StatisticalDurationImpl();
        for (int i = 0; i < 5; i++) {
            Instant start = Instant.now();
            Solver.SolverResult solve = solver.solve("120", "4 7 7 7 8");
            List<String> list = solve.stream()
                .toList();
            Duration d = Duration.between(start, Instant.now());
            duration.enter(d);
            log.info(() -> "Solved %s ->%s (%s)".formatted(solve, list, d));
        }
        log.info(() -> "Solved: %s".formatted(duration.toString()));
    }
}
