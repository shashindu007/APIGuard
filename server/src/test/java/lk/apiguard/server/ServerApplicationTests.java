package lk.apiguard.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.InetAddress;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@ServerTest
class ServerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Value("${server.address}")
    private InetAddress address;

    @Test
    void healthIsOpenAndShowsNoDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        { "status": "UP" }""", JsonCompareMode.STRICT));
    }

    @Test
    void onlyThisComputerCanReachTheServer() {
        assertThat(address.isLoopbackAddress()).isTrue();
    }
}
