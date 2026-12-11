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
package io.wcm.tooling.commons.packmgr.install;

import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.EXAMPLE_PACKAGE;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import io.wcm.tooling.commons.packmgr.PackageManagerException;
import io.wcm.tooling.commons.packmgr.PackageManagerProperties;
import io.wcm.tooling.commons.packmgr.PackageManagerTestUtil;

@WireMockTest
class PackageInstallerTest {

  private static final String LIST_PATH = "/crx/packmgr/list.jsp";
  private static final String BUNDLE_STATUS_PATH = "/system/console/bundles/.json";
  private static final String LIST_INSTALLED = "{\"results\":[{\"group\":\"sample\",\"name\":\"mapping-sample\",\"version\":\"1-SNAPSHOT\",\"lastUnpacked\":1000}]}";

  private String baseUrl;
  private PackageManagerProperties props;

  @BeforeEach
  void setUp(WireMockRuntimeInfo wm) {
    baseUrl = wm.getHttpBaseUrl();
    props = PackageManagerTestUtil.createProperties(baseUrl);
  }

  private static PackageFile packageFile(File file) {
    PackageFile packageFile = new PackageFile();
    packageFile.setFile(file);
    packageFile.setForce(false);
    return packageFile;
  }

  @Test
  void testInstallFile() {
    props.setBundleStatusUrl(baseUrl + BUNDLE_STATUS_PATH);
    stubFor(get(BUNDLE_STATUS_PATH).willReturn(okJson("{\"status\":\"Bundle information: 1 bundle in total\","
        + "\"data\":[{\"symbolicName\":\"bundle1\",\"state\":\"Active\"}]}")));
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_INSTALLED)));

    new PackageInstaller(props).installFile(packageFile(EXAMPLE_PACKAGE));

    // bundle status checked before install, package skipped because already installed
    verify(getRequestedFor(urlPathEqualTo(BUNDLE_STATUS_PATH)));
    verify(getRequestedFor(urlPathEqualTo(LIST_PATH)));
  }

  @Test
  void testInstallFiles() {
    stubFor(get(LIST_PATH).willReturn(okJson(LIST_INSTALLED)));

    PackageFile uploadOnly = packageFile(EXAMPLE_PACKAGE);
    uploadOnly.setInstall(false);
    PackageInstaller underTest = new PackageInstaller(props);
    underTest.setReplicate(false);
    underTest.installFiles(List.of(packageFile(EXAMPLE_PACKAGE), uploadOnly));

    verify(2, getRequestedFor(urlPathEqualTo(LIST_PATH)));
  }

  @Test
  void testInstallFile_FileNotFound() {
    PackageInstaller underTest = new PackageInstaller(props);
    PackageFile packageFile = packageFile(new File("target/non-existing.zip"));
    assertThrows(PackageManagerException.class, () -> underTest.installFile(packageFile));
    verify(0, anyRequestedFor(anyUrl()));
  }

  @Test
  void testInstallFile_UnsupportedUrl() {
    props.setPackageManagerUrl(baseUrl + "/unsupported");
    PackageInstaller underTest = new PackageInstaller(props);
    PackageFile packageFile = packageFile(EXAMPLE_PACKAGE);
    assertThrows(PackageManagerException.class, () -> underTest.installFile(packageFile));
  }

}
