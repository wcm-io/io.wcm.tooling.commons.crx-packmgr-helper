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
package io.wcm.tooling.commons.packmgr.download.crx;

import static com.github.tomakehurst.wiremock.client.WireMock.aMultipart;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.CRX_SERVICE_PATH;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.EXAMPLE_PACKAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import io.wcm.tooling.commons.packmgr.PackageManagerException;
import io.wcm.tooling.commons.packmgr.PackageManagerHelper;
import io.wcm.tooling.commons.packmgr.PackageManagerHttpActionException;
import io.wcm.tooling.commons.packmgr.PackageManagerProperties;
import io.wcm.tooling.commons.packmgr.PackageManagerTestUtil;

@WireMockTest
class CrxPackageDownloaderTest {

  private static final String UPLOAD_URL = CRX_SERVICE_PATH + "/.json?cmd=upload";

  private final CrxPackageDownloader underTest = new CrxPackageDownloader();
  private PackageManagerProperties props;

  @BeforeEach
  void setUp(WireMockRuntimeInfo wm) {
    props = PackageManagerTestUtil.createProperties(wm.getHttpBaseUrl());
  }

  private String upload() {
    return underTest.uploadPackageDefinition(props.getPackageManagerUrl(), EXAMPLE_PACKAGE, new PackageManagerHelper(props));
  }

  @Test
  void testUploadPackageDefinition() {
    stubFor(
        post(UPLOAD_URL).willReturn(okJson("{\"success\":true,\"msg\":\"Package uploaded\",\"path\":\"/etc/packages/sample/mapping-sample-1-SNAPSHOT.zip\"}")));

    assertEquals("/etc/packages/sample/mapping-sample-1-SNAPSHOT.zip", upload());

    verify(postRequestedFor(urlEqualTo(UPLOAD_URL))
      .withRequestBodyPart(aMultipart("force").withBody(equalTo("true")).build()));
  }

  @Test
  void testUploadPackageDefinition_BooleanAsString() {
    stubFor(post(UPLOAD_URL).willReturn(okJson("{\"success\":\"true\",\"path\":\"/etc/packages/sample/p.zip\"}")));
    assertEquals("/etc/packages/sample/p.zip", upload());
  }

  @Test
  void testUploadPackageDefinition_AlreadyExists() {
    stubFor(post(UPLOAD_URL).willReturn(okJson("{\"success\":false,\"msg\":\"Package already exists: /etc/packages/sample/p.zip\"}")));
    assertEquals("/etc/packages/sample/p.zip", upload());
  }

  @Test
  void testUploadPackageDefinition_Failure() {
    stubFor(post(UPLOAD_URL).willReturn(okJson("{\"success\":false,\"msg\":\"Something went wrong\"}")));
    PackageManagerException ex = assertThrows(PackageManagerException.class, this::upload);
    assertTrue(ex.getMessage().contains("Something went wrong"), ex.getMessage());
  }

  @Test
  void testUploadPackageDefinition_MissingProperties() {
    stubFor(post(UPLOAD_URL).willReturn(okJson("{}")));
    PackageManagerException ex = assertThrows(PackageManagerException.class, this::upload);
    assertTrue(ex.getMessage().contains("Package path detection failed"), ex.getMessage());
  }

  @Test
  void testUploadPackageDefinition_InvalidJson() {
    stubFor(post(UPLOAD_URL).willReturn(aResponse().withStatus(200).withBody("<html>error</html>")));
    assertThrows(PackageManagerHttpActionException.class, this::upload);
  }

  @Test
  void testUploadPackageDefinition_HttpError() {
    stubFor(post(UPLOAD_URL).willReturn(serverError()));
    assertThrows(PackageManagerHttpActionException.class, this::upload);
  }

  @Test
  void testCreateRebuildMethod() {
    assertEquals("http://localhost:4502/crx/packmgr/service/console.html/etc/packages/sample/p.zip?cmd=build",
        underTest.createRebuildMethod("/etc/packages/sample/p.zip", "http://localhost:4502/crx/packmgr/service").getURI().toString());
  }

  @Test
  void testCreateDownloadZipBaseUrl() {
    assertEquals("http://localhost:4502", underTest.createDownloadZipBaseUrl("http://localhost:4502/crx/packmgr/service"));
  }

}
