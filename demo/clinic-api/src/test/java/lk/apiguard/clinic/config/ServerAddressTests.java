package lk.apiguard.clinic.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ServerAddressTests {

    @Value("${server.address}")
    private InetAddress address;

    /** This API can have bugs on purpose, so other devices in the network must not reach it. */
    @Test
    void onlyThisComputerCanReachTheApi() {
        assertThat(address.isLoopbackAddress()).isTrue();
    }
}
