package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(RefusingFilter.class)
class SecurityConfigurationTest extends SharedPostgres {

  private static final List<String> PUBLIC_ROUTES =
      """
      ANY /error
      GET /health
      POST /auth/forgot-password
      POST /auth/reset-password
      POST /auth/sign-in
      POST /auth/sign-in/native
      POST /auth/sign-up
      POST /auth/sign-up/native
      POST /auth/verify-email
      """
          .lines()
          .toList();

  private final MockMvcTester mvc;
  private final int port;
  private final RequestMappingHandlerMapping mappedRoutes;

  SecurityConfigurationTest(
      MockMvcTester mvc, @LocalServerPort int port, RequestMappingHandlerMapping mappedRoutes) {
    this.mvc = mvc;
    this.port = port;
    this.mappedRoutes = mappedRoutes;
  }

  private record Route(String method, String path) {

    static Stream<Route> of(RequestMappingInfo mapping) {
      Set<RequestMethod> methods = mapping.getMethodsCondition().getMethods();
      List<String> names =
          methods.isEmpty() ? List.of("ANY") : methods.stream().map(RequestMethod::name).toList();
      return mapping.getPatternValues().stream()
          .flatMap(path -> names.stream().map(name -> new Route(name, path)));
    }

    List<String> servedMethods() {
      return method.equals("GET") ? List.of("GET", "HEAD") : List.of(method);
    }

    String pathWithVariablesFilled() {
      return path.replaceAll("\\{[^/]+}", "any");
    }

    @Override
    public String toString() {
      return method + " " + path;
    }
  }

  @Test
  void every_route_off_the_public_list_refuses_a_caller_with_no_session() {
    List<String> openRoutes =
        mappedRoutes.getHandlerMethods().keySet().stream()
            .flatMap(Route::of)
            .filter(route -> !refusesACallerWithNoSession(route))
            .map(Route::toString)
            .toList();

    assertThat(openRoutes).containsExactlyInAnyOrderElementsOf(PUBLIC_ROUTES);
  }

  private boolean refusesACallerWithNoSession(Route route) {
    return route.servedMethods().stream()
        .map(HttpMethod::valueOf)
        .map(method -> mvc.method(method).uri(route.pathWithVariablesFilled()).exchange())
        .allMatch(SecurityConfigurationTest::isRefusedBeforeSpringMvc);
  }

  private static boolean isRefusedBeforeSpringMvc(MvcTestResult answer) {
    return answer.getResponse().getStatus() == 401
        && answer.getResponse().getContentAsByteArray().length == 0
        && answer.getMvcResult().getHandler() == null;
  }

  @Test
  void a_post_without_a_csrf_token_answers_404_not_403() {
    assertThat(mvc.post().uri("/health"))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/login", "/logout"})
  void no_login_or_logout_page_is_served(String path) {
    assertThat(mvc.get().uri(path))
        .hasStatus(404)
        .hasContentType("text/plain; charset=UTF-8")
        .hasBodyTextEqualTo("404 Not Found");
  }

  @Test
  void basic_credentials_are_ignored() {
    assertThat(
            mvc.get()
                .uri("/health")
                .headers(headers -> headers.setBasicAuth("nobody", "no password")))
        .hasStatus(200)
        .hasBodyTextEqualTo("{\"status\":\"ok\"}");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/health", "/nowhere", "/login", RefusingFilter.SIGNED_OUT})
  void no_answer_sets_a_cookie(String path) throws Exception {
    HttpResponse<String> answer = RealPort.send(RealPort.request(port, path).build());

    assertThat(answer.headers().allValues(HttpHeaders.SET_COOKIE)).isEmpty();
  }

  @Test
  void a_request_refused_for_want_of_a_session_answers_401_with_no_body() throws Exception {
    HttpResponse<String> answer =
        RealPort.send(RealPort.request(port, RefusingFilter.SIGNED_OUT).build());

    assertThat(answer.statusCode()).isEqualTo(401);
    assertThat(answer.body()).isEmpty();
    assertThat(answer.headers().firstValue(HttpHeaders.CONTENT_TYPE)).isEmpty();
  }

  @Test
  void a_player_held_in_the_servlet_session_is_ignored() {
    SecurityContext signedIn =
        new SecurityContextImpl(new TestingAuthenticationToken("player", "", "PLAYER"));

    assertThat(
            mvc.get()
                .uri(RefusingFilter.SIGNED_OUT)
                .sessionAttr(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, signedIn))
        .hasStatus(401);
  }

  @Test
  void a_method_the_firewall_rejects_answers_as_an_unknown_path() throws Exception {
    HttpRequest propfind =
        RealPort.request(port, "/health")
            .method("PROPFIND", HttpRequest.BodyPublishers.noBody())
            .build();

    RealPort.assertAnswersNotFound(RealPort.send(propfind));
  }

  @ParameterizedTest
  @ValueSource(strings = {"//health", "/health;x=1"})
  void a_path_the_firewall_rejects_answers_as_an_unknown_path(String path) throws Exception {
    RealPort.assertAnswersNotFound(RealPort.send(RealPort.request(port, path).build()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"//health", "/health;x=1"})
  void the_firewall_itself_refuses_a_path_with_a_404(String path) {
    assertThat(mvc.get().uri(URI.create(path))).hasStatus(404);
  }

  @ParameterizedTest
  @ValueSource(strings = {"/placement%2Fskip", "/health%00", "/health%"})
  void a_path_tomcat_refuses_before_the_firewall_answers_400_with_an_html_page(String path)
      throws Exception {
    assertThat(RealPort.readAnswerForPath(port, path))
        .startsWith("HTTP/1.1 400")
        .containsIgnoringCase("\r\nContent-Type: text/html");
  }
}
