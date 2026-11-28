package com.ecoenergy.ecoenergyapi.domain.energy;

import java.time.Duration;
import java.time.Instant;

public record TimeInterval(Instant left, Instant right) implements Comparable<TimeInterval> {
    public TimeInterval {
        if (left == null || right == null || left.compareTo(right) >= 0) {
            throw new IllegalArgumentException("Improper time interval");
        }
    }

    @Override
    public int compareTo(TimeInterval other) {
        if (left.compareTo(other.left) == 0) {
            return right.compareTo(other.right);
        } else {
            return left.compareTo(other.left);
        }
    }

    public Duration duration() {
        return Duration.between(left, right);
    }

    public boolean overlap(TimeInterval other) {
        if (other == null) {
            return false;
        }
        return left.isBefore(other.right) && other.left.isBefore(right);
    }

    public boolean isAdjacentTo(TimeInterval other) {
        if (other == null) {
            return false;
        }
        return right.equals(other.left);
    }

    public TimeInterval spanUntil(TimeInterval last) {
        if (last == null || last.left.isBefore(left) || last.right.isBefore(right)) {
            throw new IllegalArgumentException("last interval must not precede this interval");
        }
        return new TimeInterval(left, last.right);
    }
}
