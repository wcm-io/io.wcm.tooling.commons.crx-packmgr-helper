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
package io.wcm.tooling.commons.packmgr.install.crx;

import static com.github.tomakehurst.wiremock.client.WireMock.aMultipart;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notContaining;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.CRX_SERVICE_PATH;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.EXAMPLE_PACKAGE;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.http.impl.client.CloseableHttpClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import io.wcm.tooling.commons.packmgr.PackageManagerException;
import io.wcm.tooling.commons.packmgr.PackageManagerHelper;
import io.wcm.tooling.commons.packmgr.PackageManagerHttpActionException;
import io.wcm.tooling.commons.packmgr.PackageManagerProperties;
import io.wcm.tooling.commons.packmgr.PackageManagerTestUtil;
import io.wcm.tooling.commons.packmgr.install.PackageFile;

/**
 * Tests the CRX package installer against simulated package manager HTTP responses.
 */
@WireMockTest
class CrxPackageInstallerHttpTest {

  private static final String LIST_PATH = "/crx/packmgr/list.jsp";
  private static final String HELP_PATH = "/crx/packmgr/service.jsp";
  private static final String UPLOAD_URL = CRX_SERVICE_PATH + "/.json?cmd=upload";
  private static final String PACKAGE_PATH = "/etc/packages/sample/mapping-sample-1-SNAPSHOT.zip";
  private static final String INSTALL_URL = CRX_SERVICE_PATH + "/console.html" + PACKAGE_PATH + "?cmd=install&recursive=true";
  private static final String REPLICATE_URL = CRX_SERVICE_PATH + "/console.html" + PACKAGE_PATH + "?cmd=replicate";
  private static final String BUNDLE_STATUS_PATH = "/system/console/bundles/.json";
  private static final String INSTALL_STATUS_PATH = "/crx/packmgr/installstatus.jsp";

  private static final String LIST_NOT_FOUND = "{\"results\":[{\"group\":\"other\",\"name\":\"other\",\"version\":\"1.0\",\"lastUnpacked\":1000}]}";
  private static final String LIST_INSTALLED = "{\"results\":[{\"group\":\"sample\",\"name\":\"mapping-sample\",\"version\":\"1-SNAPSHOT\",\"lastUnpacked\":1000}]}";
  private static final String LIST_UPLOADED = "{\"results\":[{\"group\":\"sample\",\"name\":\"mapping-sample\",\"version\":\"1-SNAPSHOT\"}]}";
  private static final String UPLOAD_SUCCESS = "{\"success\":true,\"msg\":\"Package uploaded\",\"path\":\"" + PACKAGE_PATH + "\"}";
  private static final String BUNDLES_ACTIVE = "{\"status\":\"Bundle information: 1 bundle in total - all 1 bundles active.\","
      + "\"data\":[{\"symbolicName\":\"bundle1\",\"state\":\"Active\"}]}";

  private String baseUrl;
  private PackageManagerProperties props;
  private PackageFile packageFile;

  @BeforeEach
  void setUp(WireMockRuntimeInfo wm) {
    baseUrl = wm.getHttpBaseUrl();
    props = PackageManagerTestUtil.createProperties(baseUrl);
    packageFile = new PackageFile();
    packageFile.setFile(EXAMPLE_PACKAGE);
    packageFile.setForce(false);
  }

  private void install(boolean replicate) throws Exception {
    PackageManagerHelper pkgmgr = new PackageManagerHelper(props);
    CrxPackageInstaller underTest = new CrxPackageInstaller(props.getPackageManagerUrl());
    try (CloseableHttpClient httpClient = pkgmgr.getHttpClient()) {
      underTest.installPackage(packageFile, replicate, pkgmgr, httpClient,
          pkgmgr.getPackageManagerHttpClientContext(), pkgmgr.getConsoleHttpClientContext(), props);
    }
  }

  private void install() throws Exception {
    install(false);
  }

  @Test
  void testInstall_NotFound() throws Exception {
    packageFile.setHttpSocketTimeoutSec(30);
    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    props.setPackageManagerInstallStatusURL(baseUrl + INSTALL_STATUS_PATH);
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_NOT_FOUND)));
    stubFor(post(UPLOAD_URL).willReturn(okJson(UPLOAD_SUCCESS)));
    stubFor(post(INSTALL_URL).willReturn(ok("<pre>Package installed in 123ms.</pre>")));
    stubFor(get(BUNDLE_STATUS_PATH).willReturn(okJson(BUNDLES_ACTIVE)));
    stubFor(get(INSTALL_STATUS_PATH).willReturn(okJson("{\"status\":{\"finished\":true,\"itemCount\":0}}")));

    install();

    // not in force mode
    verify(postRequestedFor(urlEqualTo(UPLOAD_URL)).withRequestBody(notContaining("name=\"force\"")));
    verify(postRequestedFor(urlEqualTo(INSTALL_URL)));
    verify(getRequestedFor(urlPathEqualTo(BUNDLE_STATUS_PATH)));
    verify(getRequestedFor(urlPathEqualTo(INSTALL_STATUS_PATH)));
  }

  @Test
  void testInstall_AlreadyInstalled() throws Exception {
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_INSTALLED)));

    install();

    // skipped after package list check
    verify(1, anyRequestedFor(anyUrl()));
  }

  @Test
  void testInstall_UploadedNotInstalled() throws Exception {
    packageFile.setInstall(false);
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_UPLOADED)));
    stubFor(post(UPLOAD_URL).willReturn(okJson(UPLOAD_SUCCESS)));

    install();

    // switches to force mode
    verify(postRequestedFor(urlEqualTo(UPLOAD_URL))
      .withRequestBodyPart(aMultipart("force").withBody(equalTo("true")).build()));
  }

  @Test
  void testInstall_ListMissingResults() {
    stubFor(get(LIST_PATH).willReturn(okJson("{\"other\":[]}")));

    PackageManagerException ex = assertThrows(PackageManagerException.class, this::install);
    assertTrue(ex.getMessage().contains("'results'"), ex.getMessage());
  }

  @Test
  void testInstall_ListInvalidJson() {
    stubFor(get(LIST_PATH).willReturn(okJson("<html>login</html>")));

    assertThrows(PackageManagerHttpActionException.class, this::install);
  }

  @Test
  void testInstall_Force_UploadOnly() throws Exception {
    packageFile.setForce(true);
    packageFile.setInstall(false);
    stubFor(get(urlPathEqualTo(HELP_PATH)).willReturn(ok("help")));
    stubFor(post(UPLOAD_URL).willReturn(okJson(UPLOAD_SUCCESS)));

    install();

    verify(getRequestedFor(urlEqualTo(HELP_PATH + "?cmd=help")));
    verify(postRequestedFor(urlEqualTo(UPLOAD_URL))
      .withRequestBodyPart(aMultipart("force").withBody(equalTo("true")).build()));
    verify(0, postRequestedFor(urlEqualTo(INSTALL_URL)));
  }

  @Test
  void testInstall_AlreadyExists() throws Exception {
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_NOT_FOUND)));
    stubFor(post(UPLOAD_URL).willReturn(okJson("{\"success\":false,\"msg\":\"Package already exists: " + PACKAGE_PATH + "\"}")));

    install();

    verify(0, postRequestedFor(urlEqualTo(INSTALL_URL)));
  }

  @Test
  void testInstall_UploadFailed() {
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_NOT_FOUND)));
    stubFor(post(UPLOAD_URL).willReturn(okJson("{\"success\":false,\"msg\":\"Upload error\"}")));

    PackageManagerException ex = assertThrows(PackageManagerException.class, this::install);
    assertTrue(ex.getMessage().contains("Upload error"), ex.getMessage());
  }

  @Test
  void testInstall_InstallStatusInvalidJson() {
    props.setPackageManagerInstallStatusURL(baseUrl + INSTALL_STATUS_PATH);
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_NOT_FOUND)));
    stubFor(post(UPLOAD_URL).willReturn(okJson(UPLOAD_SUCCESS)));
    stubFor(post(INSTALL_URL).willReturn(ok("<pre>Package installed in 123ms.</pre>")));
    stubFor(get(INSTALL_STATUS_PATH).willReturn(okJson("{invalid")));

    assertThrows(PackageManagerHttpActionException.class, this::install);
  }

  @Test
  void testInstall_Replicate() throws Exception {
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_NOT_FOUND)));
    stubFor(post(UPLOAD_URL).willReturn(okJson(UPLOAD_SUCCESS)));
    stubFor(post(INSTALL_URL).willReturn(ok("<pre>Package installed in 123ms.</pre>")));
    stubFor(post(REPLICATE_URL).willReturn(ok("<pre>Package replicated.</pre>")));

    install(true);

    verify(postRequestedFor(urlEqualTo(REPLICATE_URL)));
  }

}
