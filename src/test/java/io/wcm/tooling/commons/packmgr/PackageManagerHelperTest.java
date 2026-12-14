/*
 * #%L
 * wcm.io
 * %%
 * Copyright (C) 2026 wcm.io
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */
package io.wcm.tooling.commons.packmgr;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.impl.client.CloseableHttpClient;
import org.jdom2.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.tomakehurst.wiremock.client.BasicCredentials;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

@WireMockTest
class PackageManagerHelperTest {

  private static final String JSON_PATH = "/test.json";
  private static final String BUNDLE_STATUS_PATH = "/system/console/bundles/.json";
  private static final String INSTALL_STATUS_PATH = "/crx/packmgr/installstatus.jsp";
  private static final String SYSTEM_READY_PATH = "/systemready";
  private static final String XML_PATH = "/test.xml";
  private static final String HTML_PATH = "/test.html";

  private String baseUrl;
  private PackageManagerProperties props;

  @BeforeEach
  void setUp(WireMockRuntimeInfo wm) {
    baseUrl = wm.getHttpBaseUrl();
    props = PackageManagerTestUtil.createProperties(baseUrl);
  }

  private JsonNode executeJson() throws Exception {
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    try (CloseableHttpClient httpClient = underTest.getHttpClient()) {
      return underTest.executePackageManagerMethodJson(httpClient, underTest.getPackageManagerHttpClientContext(),
          new HttpGet(baseUrl + JSON_PATH));
    }
  }

  @Test
  void testExecuteJson() throws Exception {
    stubFor(get(JSON_PATH).willReturn(okJson("{\"success\":true,\"msg\":\"ok\",\"nested\":{\"count\":5}}")));

    JsonNode result = executeJson();
    assertTrue(result.path("success").asBoolean());
    assertEquals("ok", result.path("msg").asText());
    assertEquals(5, result.path("nested").path("count").asInt());

    // preemptive basic authentication
    verify(getRequestedFor(urlEqualTo(JSON_PATH)).withBasicAuth(new BasicCredentials("admin", "admin")));
  }

  @Test
  void testExecuteJson_OAuth2AccessToken() throws Exception {
    props.setOAuth2AccessToken("token123");
    stubFor(get(JSON_PATH).willReturn(okJson("{}")));

    executeJson();

    verify(getRequestedFor(urlEqualTo(JSON_PATH))
      .withHeader("Authorization", equalTo("Bearer token123")));
  }

  @Test
  void testExecuteJson_InvalidJson() {
    stubFor(get(JSON_PATH).willReturn(aResponse().withStatus(200).withBody("<html>no json</html>")));
    PackageManagerHttpActionException ex = assertThrows(PackageManagerHttpActionException.class, this::executeJson);
    assertTrue(ex.getMessage().contains("JSON parse failure"), ex.getMessage());
  }

  @Test
  void testExecuteJson_JsonArray() {
    stubFor(get(JSON_PATH).willReturn(okJson("[1,2,3]")));
    assertThrows(PackageManagerHttpActionException.class, this::executeJson);
  }

  @Test
  void testExecuteJson_EmptyResponse() {
    stubFor(get(JSON_PATH).willReturn(aResponse().withStatus(200).withBody("")));
    assertThrows(PackageManagerHttpActionException.class, this::executeJson);
  }

  @Test
  void testExecuteJson_HttpError() {
    stubFor(get(JSON_PATH).willReturn(serverError().withBody("failure")));
    PackageManagerHttpActionException ex = assertThrows(PackageManagerHttpActionException.class, this::executeJson);
    assertTrue(ex.getMessage().contains("500"), ex.getMessage());
  }

  @Test
  void testExecuteJson_RetryAfterHttpError() throws Exception {
    props.setRetryCount(2);
    stubFor(get(JSON_PATH).inScenario("retry").whenScenarioStateIs(STARTED)
      .willReturn(serverError()).willSetStateTo("second"));
    stubFor(get(JSON_PATH).inScenario("retry").whenScenarioStateIs("second")
      .willReturn(okJson("{\"success\":true}")));

    JsonNode result = executeJson();
    assertTrue(result.path("success").asBoolean());
    verify(2, getRequestedFor(urlEqualTo(JSON_PATH)));
  }

  @Test
  void testWaitForPackageManagerInstallStatusFinished() throws Exception {
    props.setPackageManagerInstallStatusURL(baseUrl + INSTALL_STATUS_PATH);
    stubFor(get(INSTALL_STATUS_PATH).willReturn(okJson("{\"status\":{\"finished\":true,\"itemCount\":0}}")));

    waitForPackageManagerInstallStatusFinished();
    verify(1, getRequestedFor(urlPathEqualTo(INSTALL_STATUS_PATH)));
  }

  @Test
  void testWaitForPackageManagerInstallStatusFinished_InvalidJson() {
    props.setPackageManagerInstallStatusURL(baseUrl + INSTALL_STATUS_PATH);
    stubFor(get(INSTALL_STATUS_PATH).willReturn(okJson("{invalid")));

    assertThrows(PackageManagerHttpActionException.class, this::waitForPackageManagerInstallStatusFinished);
  }

  @Test
  void testWaitForPackageManagerInstallStatusFinished_EmptyResponse() {
    props.setPackageManagerInstallStatusURL(baseUrl + INSTALL_STATUS_PATH);
    stubFor(get(INSTALL_STATUS_PATH).willReturn(aResponse().withStatus(200).withBody("")));

    assertThrows(PackageManagerHttpActionException.class, this::waitForPackageManagerInstallStatusFinished);
  }

  @Test
  void testWaitForPackageManagerInstallStatusFinished_NotConfigured() throws Exception {
    waitForPackageManagerInstallStatusFinished();
    verify(0, getRequestedFor(urlPathEqualTo(INSTALL_STATUS_PATH)));
  }

  private void waitForPackageManagerInstallStatusFinished() throws Exception {
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    try (CloseableHttpClient httpClient = underTest.getHttpClient()) {
      underTest.waitForPackageManagerInstallStatusFinished(httpClient, underTest.getPackageManagerHttpClientContext());
    }
  }

  @Test
  void testWaitForBundlesActivation() throws Exception {
    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    stubFor(get(BUNDLE_STATUS_PATH).willReturn(okJson("{\"status\":\"Bundle information: 2 bundles in total - all 2 bundles active.\","
        + "\"data\":[{\"symbolicName\":\"bundle1\",\"state\":\"Active\"},"
        + "{\"symbolicName\":\"fragment1\",\"state\":\"Resolved\",\"fragment\":true}]}")));

    waitForBundlesActivation();
    verify(1, getRequestedFor(urlPathEqualTo(BUNDLE_STATUS_PATH)));
  }

  @Test
  void testWaitForBundlesActivation_MissingData() {
    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    stubFor(get(BUNDLE_STATUS_PATH).willReturn(okJson("{\"status\":\"Bundle information\"}")));

    assertThrows(PackageManagerHttpActionException.class, this::waitForBundlesActivation);
  }

  @Test
  void testWaitForBundlesActivation_InvalidJson() {
    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    stubFor(get(BUNDLE_STATUS_PATH).willReturn(okJson("no json")));

    assertThrows(PackageManagerHttpActionException.class, this::waitForBundlesActivation);
  }

  private void waitForBundlesActivation() throws Exception {
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    try (CloseableHttpClient httpClient = underTest.getHttpClient()) {
      underTest.waitForBundlesActivation(httpClient, underTest.getConsoleHttpClientContext());
    }
  }

  @FunctionalInterface
  private interface HelperCall<T> {

    T execute(PackageManagerHelper pkgmgr, CloseableHttpClient httpClient, HttpRequestBase method);
  }

  private <T> T execute(String path, HelperCall<T> call) throws Exception {
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    try (CloseableHttpClient httpClient = underTest.getHttpClient()) {
      return call.execute(underTest, httpClient, new HttpGet(baseUrl + path));
    }
  }

  private Document executeXml() throws Exception {
    return execute(XML_PATH, (pkgmgr, httpClient, method) -> pkgmgr.executePackageManagerMethodXml(httpClient,
        pkgmgr.getPackageManagerHttpClientContext(), method));
  }

  @Test
  void testExecuteXml() throws Exception {
    stubFor(get(XML_PATH).willReturn(ok("<crx><response><status code=\"200\">ok</status></response></crx>")));
    Document result = executeXml();
    assertEquals("ok", result.getRootElement().getChild("response").getChildText("status"));
  }

  @Test
  void testExecuteXml_InvalidXml() {
    stubFor(get(XML_PATH).willReturn(ok("<crx><unclosed>")));
    assertThrows(PackageManagerException.class, this::executeXml);
  }

  @Test
  void testExecuteXml_HttpError() {
    stubFor(get(XML_PATH).willReturn(serverError()));
    assertThrows(PackageManagerHttpActionException.class, this::executeXml);
  }

  private String executeHtml() throws Exception {
    return execute(HTML_PATH, (pkgmgr, httpClient, method) -> pkgmgr.executePackageManagerMethodHtml(httpClient,
        pkgmgr.getPackageManagerHttpClientContext(), method));
  }

  @Test
  void testExecuteHtml() throws Exception {
    stubFor(get(HTML_PATH).willReturn(ok("<html>content</html>")));
    assertEquals("<html>content</html>", executeHtml());
  }

  @Test
  void testExecuteHtml_HttpError() {
    stubFor(get(HTML_PATH).willReturn(serverError()));
    assertThrows(PackageManagerHttpActionException.class, this::executeHtml);
  }

  private void executeHtmlOutputResponse() throws Exception {
    execute(HTML_PATH, (pkgmgr, httpClient, method) -> {
      pkgmgr.executePackageManagerMethodHtmlOutputResponse(httpClient, pkgmgr.getPackageManagerHttpClientContext(), method);
      return null;
    });
  }

  @Test
  void testExecuteHtmlOutputResponse() {
    stubFor(get(HTML_PATH).willReturn(ok("<html><head><style>body{}</style><script>alert(1)</script></head>"
        + "<body>Installing&nbsp;content<br>done</body></html>")));
    assertDoesNotThrow(this::executeHtmlOutputResponse);
  }

  @Test
  void testExecuteHtmlOutputResponse_DebugLogLevel() {
    props.setPackageManagerOutputLogLevel("DEBUG");
    stubFor(get(HTML_PATH).willReturn(ok("<pre>Package installed.</pre>")));
    assertDoesNotThrow(this::executeHtmlOutputResponse);
  }

  @Test
  void testExecuteHtmlOutputResponse_ErrorIndication() {
    stubFor(get(HTML_PATH).willReturn(ok("<pre>Installing content\nError during processing.\n</pre>")));
    assertThrows(PackageManagerException.class, this::executeHtmlOutputResponse);
  }

  @Test
  void testExecuteHtmlOutputResponse_HttpError() {
    stubFor(get(HTML_PATH).willReturn(serverError()));
    assertThrows(PackageManagerHttpActionException.class, this::executeHtmlOutputResponse);
  }

  private void executeStatus() throws Exception {
    execute(HTML_PATH, (pkgmgr, httpClient, method) -> {
      pkgmgr.executePackageManagerMethodStatus(httpClient, pkgmgr.getPackageManagerHttpClientContext(), method);
      return null;
    });
  }

  @Test
  void testExecuteStatus() {
    stubFor(get(HTML_PATH).willReturn(ok("ok")));
    assertDoesNotThrow(this::executeStatus);
  }

  @Test
  void testExecuteStatus_HttpError() {
    stubFor(get(HTML_PATH).willReturn(notFound()));
    assertThrows(PackageManagerHttpActionException.class, this::executeStatus);
  }

  private void waitForSystemReady() throws Exception {
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    try (CloseableHttpClient httpClient = underTest.getHttpClient()) {
      underTest.waitForSystemReady(httpClient, underTest.getConsoleHttpClientContext());
    }
  }

  private static String systemReadyResponse(String name) throws Exception {
    return Files.readString(Path.of("src/test/resources/packmgr/" + name));
  }

  @Test
  void testWaitForSystemReady() throws Exception {
    props.setSystemReadyUrl(baseUrl + SYSTEM_READY_PATH);
    stubFor(get(SYSTEM_READY_PATH).willReturn(okJson(systemReadyResponse("systemReadyResponse-ok.json"))));

    waitForSystemReady();
    verify(1, getRequestedFor(urlPathEqualTo(SYSTEM_READY_PATH)));
  }

  @Test
  void testWaitForSystemReady_NotSupported() throws Exception {
    props.setSystemReadyUrl(baseUrl + SYSTEM_READY_PATH);
    stubFor(get(SYSTEM_READY_PATH).willReturn(notFound()));

    waitForSystemReady();
    verify(1, getRequestedFor(urlPathEqualTo(SYSTEM_READY_PATH)));
  }

  @Test
  void testWaitForSystemReady_Critical() throws Exception {
    props.setSystemReadyUrl(baseUrl + SYSTEM_READY_PATH);
    // allow only a single check without waiting
    props.setSystemReadyWaitLimitSec(3);
    stubFor(get(SYSTEM_READY_PATH).willReturn(serviceUnavailable()
      .withHeader("Content-Type", "application/json")
      .withBody(systemReadyResponse("systemReadyResponse-critical.json"))));

    PackageManagerException ex = assertThrows(PackageManagerException.class, this::waitForSystemReady);
    assertTrue(ex.getMessage().contains("System is NOT ready"), ex.getMessage());
  }

  @Test
  void testWaitForSystemReady_InvalidJson() {
    props.setSystemReadyUrl(baseUrl + SYSTEM_READY_PATH);
    stubFor(get(SYSTEM_READY_PATH).willReturn(okJson("{invalid")));
    assertThrows(PackageManagerHttpActionException.class, this::waitForSystemReady);
  }

  @Test
  void testWaitForSystemReady_HttpError() {
    props.setSystemReadyUrl(baseUrl + SYSTEM_READY_PATH);
    stubFor(get(SYSTEM_READY_PATH).willReturn(aResponse().withStatus(403)));
    assertThrows(PackageManagerHttpActionException.class, this::waitForSystemReady);
  }

  @Test
  void testWaitForSystemReady_NotConfigured() throws Exception {
    waitForSystemReady();
    verify(0, getRequestedFor(urlPathEqualTo(SYSTEM_READY_PATH)));
  }

  @Test
  void testConsoleHttpClientContext() {
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    assertNull(underTest.getConsoleHttpClientContext());

    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    props.setConsoleUserId("console");
    props.setConsolePassword("secret");
    assertNotNull(underTest.getConsoleHttpClientContext());
  }

  @Test
  void testConsoleOAuth2AccessToken() throws Exception {
    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    props.setConsoleOAuth2AccessToken("consoleToken");
    stubFor(get(BUNDLE_STATUS_PATH).willReturn(okJson("{\"status\":\"Bundle information\",\"data\":[]}")));

    waitForBundlesActivation();

    verify(getRequestedFor(urlEqualTo(BUNDLE_STATUS_PATH))
      .withHeader("Authorization", equalTo("Bearer consoleToken")));
  }

  @Test
  void testInvalidUrl() {
    props.setPackageManagerUrl("http://invalid url");
    PackageManagerHelper underTest = new PackageManagerHelper(props);
    assertThrows(PackageManagerException.class, underTest::getPackageManagerHttpClientContext);
  }

  @Test
  void testRelaxedSSLCheck() throws Exception {
    props.setRelaxedSSLCheck(true);
    stubFor(get(JSON_PATH).willReturn(okJson("{\"success\":true}")));
    assertTrue(executeJson().path("success").asBoolean());
  }

  @Test
  void testProxy() throws Exception {
    // route requests to a non-existing host through WireMock acting as proxy
    String proxyPort = baseUrl.substring(baseUrl.lastIndexOf(':') + 1);
    props.setPackageManagerUrl("http://aem.invalid" + PackageManagerTestUtil.CRX_SERVICE_PATH);
    props.setProxies(List.of(
        new Proxy("noproxy", "http", "localhost", 1, null, null, "*.invalid"),
        new Proxy("proxy", "http", "localhost", Integer.parseInt(proxyPort), "proxyuser", "proxypwd", null)));
    stubFor(get(JSON_PATH).willReturn(okJson("{\"success\":true}")));

    PackageManagerHelper underTest = new PackageManagerHelper(props);
    try (CloseableHttpClient httpClient = underTest.getHttpClient()) {
      JsonNode result = underTest.executePackageManagerMethodJson(httpClient, underTest.getPackageManagerHttpClientContext(),
          new HttpGet("http://aem.invalid" + JSON_PATH));
      assertTrue(result.path("success").asBoolean());
    }
  }

}
