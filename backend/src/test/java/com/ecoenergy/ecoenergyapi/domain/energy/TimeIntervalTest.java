package com.ecoenergy.ecoenergyapi.domain.energy;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class TimeIntervalTest {

    private static Instant t(String isoTime) {
        return Instant.parse(isoTime);
    }

    private static void expectInvalidInterval(Instant left, Instant right) {
        try {
            new TimeInterval(left, right);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("Improper time interval", e.getMessage());
        }
    }

    private static void expectInvalidSpan(TimeInterval base, TimeInterval target) {
        try {
            base.spanUntil(target);
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertFalse(e.getMessage().isBlank());
        }
    }

    @Test
    public void shouldCreateValidIntervalAndComputeDuration() {
        Instant start = t("2026-06-01T10:00:00Z");
        Instant end = t("2026-06-01T10:30:00Z");

        TimeInterval interval = new TimeInterval(start, end);

        assertEquals(start, interval.left());
        assertEquals(end, interval.right());
        assertEquals(Duration.ofMinutes(30), interval.duration());
    }

    @Test
    public void shouldRejectNullEqualOrReversedBounds() {
        Instant noon = t("2026-06-01T12:00:00Z");
        Instant earlier = t("2026-06-01T11:00:00Z");

        expectInvalidInterval(null, noon);
        expectInvalidInterval(noon, null);
        expectInvalidInterval(noon, noon);
        expectInvalidInterval(noon, earlier);
    }

    @Test
    public void shouldSortChronologicallyByStartThenEnd() {
        TimeInterval middayLong = new TimeInterval(t("2026-06-01T12:00:00Z"), t("2026-06-01T14:00:00Z"));
        TimeInterval morningLong = new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T12:00:00Z"));
        TimeInterval morningShort = new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T11:00:00Z"));

        List<TimeInterval> sorted = Stream.of(middayLong, morningLong, morningShort).sorted().toList();

        assertEquals(List.of(morningShort, morningLong, middayLong), sorted);
        assertEquals(0, morningShort.compareTo(morningShort));
    }

    @Test
    public void shouldDetectOverlapsForHalfOpenIntervals() {
        TimeInterval base = new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T12:00:00Z"));
        TimeInterval partial = new TimeInterval(t("2026-06-01T11:00:00Z"), t("2026-06-01T13:00:00Z"));
        TimeInterval contained = new TimeInterval(t("2026-06-01T10:30:00Z"), t("2026-06-01T11:30:00Z"));
        TimeInterval adjacentAfter = new TimeInterval(t("2026-06-01T12:00:00Z"), t("2026-06-01T13:00:00Z"));
        TimeInterval disjoint = new TimeInterval(t("2026-06-01T14:00:00Z"), t("2026-06-01T15:00:00Z"));

        assertTrue(base.overlap(partial));
        assertTrue(partial.overlap(base));
        assertTrue(base.overlap(contained));
        assertFalse(base.overlap(adjacentAfter));
        assertFalse(adjacentAfter.overlap(base));
        assertFalse(base.overlap(disjoint));
        assertFalse(base.overlap(null));
    }

    @Test
    public void shouldDetectAdjacentIntervals() {
        TimeInterval first = new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T10:30:00Z"));
        TimeInterval second = new TimeInterval(t("2026-06-01T10:30:00Z"), t("2026-06-01T11:00:00Z"));
        TimeInterval withGap = new TimeInterval(t("2026-06-01T11:00:00Z"), t("2026-06-01T11:30:00Z"));

        assertTrue(first.isAdjacentTo(second));
        assertFalse(second.isAdjacentTo(first));
        assertFalse(first.isAdjacentTo(withGap));
        assertFalse(first.isAdjacentTo(null));
    }

    @Test
    public void shouldSpanUntilLaterOrEqualInterval() {
        TimeInterval first = new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T10:30:00Z"));
        TimeInterval last = new TimeInterval(t("2026-06-01T11:30:00Z"), t("2026-06-01T12:00:00Z"));

        TimeInterval spanned = first.spanUntil(last);
        TimeInterval selfSpan = first.spanUntil(first);

        assertEquals(new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T12:00:00Z")), spanned);
        assertEquals(first, selfSpan);
    }

    @Test
    public void shouldRejectNullOrPrecedingIntervalInSpanUntil() {
        TimeInterval base = new TimeInterval(t("2026-06-01T10:00:00Z"), t("2026-06-01T12:00:00Z"));
        TimeInterval startsEarlier = new TimeInterval(t("2026-06-01T09:30:00Z"), t("2026-06-01T13:00:00Z"));
        TimeInterval endsEarlier = new TimeInterval(t("2026-06-01T10:30:00Z"), t("2026-06-01T11:30:00Z"));

        expectInvalidSpan(base, null);
        expectInvalidSpan(base, startsEarlier);
        expectInvalidSpan(base, endsEarlier);
    }
}
