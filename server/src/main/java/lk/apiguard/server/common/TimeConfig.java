package lk.apiguard.server.common;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    /** Classes ask this clock for the time, so a test can use its own clock and does not have to wait. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
