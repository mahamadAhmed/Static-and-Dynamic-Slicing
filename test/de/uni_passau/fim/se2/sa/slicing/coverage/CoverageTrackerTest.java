package de.uni_passau.fim.se2.sa.slicing.coverage;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CoverageTrackerTest {
  // Generated via LLM (see LLM/prompt_11.txt)

    @BeforeEach
    void setUp() {
        CoverageTracker.reset();
    }

    @Test
    void testTrackLineVisit() {
        CoverageTracker.trackLineVisit(10);
        CoverageTracker.trackLineVisit(20);
        CoverageTracker.trackLineVisit(10);

        Set<Integer> visited = CoverageTracker.getVisitedLines();
        assertThat(visited).containsExactly(10, 20);
    }

    @Test
    void testReset() {
        CoverageTracker.trackLineVisit(5);
        CoverageTracker.reset();
        
        Set<Integer> visited = CoverageTracker.getVisitedLines();
        assertThat(visited).isEmpty();
    }
}
