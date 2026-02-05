package com.airasia.universalcart.helper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TimeProviderTest {

    private TimeProvider timeProvider;

    @BeforeEach
    void setUp() {
        timeProvider = new TimeProvider();
    }

    @Test
    void getUtcTimeNowReturnsCurrentInstant() {
        Instant beforeCall = Instant.now();
        Instant result = timeProvider.getUtcTimeNow();
        Instant afterCall = Instant.now();

        assertThat(result)
                .isNotNull()
                .isBetween(beforeCall.minus(Duration.ofMillis(5)), afterCall.plus(Duration.ofMillis(5)));
    }
}
