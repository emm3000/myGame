package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RealPortTest extends SharedPostgres {

  private final int port;

  RealPortTest(@LocalServerPort int port) {
    this.port = port;
  }

  @Test
  void no_other_program_can_take_the_servers_address() throws Exception {
    try (ServerSocket otherProgram = new ServerSocket()) {
      assertThatThrownBy(() -> otherProgram.bind(new InetSocketAddress(RealPort.ADDRESS, port)))
          .isInstanceOf(BindException.class);
    }
  }
}
