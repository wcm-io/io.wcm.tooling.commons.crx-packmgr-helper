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
package io.wcm.tooling.commons.packmgr.install.composum;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.EXAMPLE_PACKAGE;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.apache.http.impl.client.CloseableHttpClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import io.wcm.tooling.commons.packmgr.PackageManagerException;
import io.wcm.tooling.commons.packmgr.PackageManagerHelper;
import io.wcm.tooling.commons.packmgr.PackageManagerProperties;
import io.wcm.tooling.commons.packmgr.PackageManagerTestUtil;
import io.wcm.tooling.commons.packmgr.install.PackageFile;

@WireMockTest
class ComposumPackageInstallerTest {

  private static final String UPLOAD_PATH = "/bin/cpm/package.upload.json";
  private static final String PACKAGE_PATH = "/etc/packages/sample/mapping-sample-1-SNAPSHOT.zip";
  private static final String INSTALL_PATH = "/bin/cpm/package.install.json" + PACKAGE_PATH;

  private PackageManagerProperties props;
  private PackageFile packageFile;

  @BeforeEach
  void setUp(WireMockRuntimeInfo wm) {
    props = PackageManagerTestUtil.createProperties(wm.getHttpBaseUrl());
    props.setPackageManagerUrl(wm.getHttpBaseUrl() + "/bin/cpm/package.service.html");
    packageFile = new PackageFile();
    packageFile.setFile(EXAMPLE_PACKAGE);
  }

  private void install(boolean replicate) throws Exception {
    PackageManagerHelper pkgmgr = new PackageManagerHelper(props);
    ComposumPackageInstaller underTest = new ComposumPackageInstaller(props.getPackageManagerUrl());
    try (CloseableHttpClient httpClient = pkgmgr.getHttpClient()) {
      underTest.installPackage(packageFile, replicate, pkgmgr, httpClient,
          pkgmgr.getPackageManagerHttpClientContext(), pkgmgr.getConsoleHttpClientContext(), props);
    }
  }

  private void install() throws Exception {
    install(false);
  }

  @Test
  void testInstall() throws Exception {
    stubFor(post(UPLOAD_PATH).willReturn(okJson("{\"status\":\"successful\",\"path\":\"" + PACKAGE_PATH + "\"}")));
    stubFor(post(INSTALL_PATH).willReturn(okJson("{\"status\":\"done\"}")));

    install();

    verify(postRequestedFor(urlEqualTo(INSTALL_PATH)));
  }

  @Test
  void testInstall_UploadOnly() throws Exception {
    packageFile.setInstall(false);
    stubFor(post(UPLOAD_PATH).willReturn(okJson("{\"status\":\"successful\",\"path\":\"" + PACKAGE_PATH + "\"}")));

    install();

    verify(0, postRequestedFor(urlEqualTo(INSTALL_PATH)));
  }

  @Test
  void testInstall_UploadFailed() {
    stubFor(post(UPLOAD_PATH).willReturn(okJson("{\"status\":\"failed\"}")));
    assertThrows(PackageManagerException.class, this::install);
  }

  @Test
  void testInstall_InstallFailed() {
    stubFor(post(UPLOAD_PATH).willReturn(okJson("{\"status\":\"successful\",\"path\":\"" + PACKAGE_PATH + "\"}")));
    stubFor(post(INSTALL_PATH).willReturn(okJson("{\"status\":\"error\"}")));
    assertThrows(PackageManagerException.class, this::install);
  }

  @Test
  void testInstall_ReplicateNotSupported() {
    assertThrows(IllegalArgumentException.class, () -> install(true));
  }

}
