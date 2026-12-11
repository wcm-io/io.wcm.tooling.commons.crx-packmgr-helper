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
package io.wcm.tooling.commons.packmgr.download;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.CRX_SERVICE_PATH;
import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.EXAMPLE_PACKAGE;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import io.wcm.tooling.commons.packmgr.PackageManagerException;
import io.wcm.tooling.commons.packmgr.PackageManagerProperties;
import io.wcm.tooling.commons.packmgr.PackageManagerTestUtil;

@WireMockTest
class PackageDownloaderTest {

  private static final String PACKAGE_PATH = "/etc/packages/sample/mapping-sample-1-SNAPSHOT.zip";
  private static final String BUILD_URL = CRX_SERVICE_PATH + "/console.html" + PACKAGE_PATH + "?cmd=build";
  private static final byte[] PACKAGE_DATA = new byte[] {
      0x50, 0x4b, 0x03, 0x04, 0x01, 0x02
  };

  @TempDir
  Path tempDir;

  private PackageManagerProperties props;

  @BeforeEach
  void setUp(WireMockRuntimeInfo wm) {
    props = PackageManagerTestUtil.createProperties(wm.getHttpBaseUrl());
  }

  @Test
  void testUploadPackageDefinition() throws Exception {
    stubFor(post(CRX_SERVICE_PATH + "/.json?cmd=upload").willReturn(okJson("{\"success\":true,\"path\":\"" + PACKAGE_PATH + "\"}")));
    try (PackageDownloader underTest = new PackageDownloader(props)) {
      assertEquals(PACKAGE_PATH, underTest.uploadPackageDefinition(EXAMPLE_PACKAGE));
    }
  }

  @Test
  void testUploadPackageDefinition_FileNotFound() throws Exception {
    try (PackageDownloader underTest = new PackageDownloader(props)) {
      File file = new File("target/non-existing.zip");
      assertThrows(PackageManagerException.class, () -> underTest.uploadPackageDefinition(file));
    }
  }

  @Test
  void testDownloadContentPackage() throws Exception {
    stubFor(get(PACKAGE_PATH).willReturn(ok().withBody(PACKAGE_DATA)));
    File outputFile = tempDir.resolve("download.zip").toFile();
    // existing file is replaced
    Files.writeString(outputFile.toPath(), "existing");

    try (PackageDownloader underTest = new PackageDownloader(props)) {
      File result = underTest.downloadContentPackage(PACKAGE_PATH, outputFile.getPath(), false);
      assertArrayEquals(PACKAGE_DATA, Files.readAllBytes(result.toPath()));
    }
    verify(0, postRequestedFor(urlEqualTo(BUILD_URL)));
  }

  @Test
  void testDownloadContentPackage_Rebuild() throws Exception {
    stubFor(post(BUILD_URL).willReturn(ok("<pre>Package built.</pre>")));
    stubFor(get(PACKAGE_PATH).willReturn(ok().withBody(PACKAGE_DATA)));
    File outputFile = tempDir.resolve("download.zip").toFile();

    try (PackageDownloader underTest = new PackageDownloader(props)) {
      File result = underTest.downloadContentPackage(PACKAGE_PATH, outputFile.getPath(), true);
      assertArrayEquals(PACKAGE_DATA, Files.readAllBytes(result.toPath()));
    }
    verify(postRequestedFor(urlEqualTo(BUILD_URL)));
  }

  @Test
  void testDownloadContentPackage_NotFound() throws Exception {
    stubFor(get(PACKAGE_PATH).willReturn(notFound().withBody("not found")));
    String outputFile = tempDir.resolve("download.zip").toString();

    try (PackageDownloader underTest = new PackageDownloader(props)) {
      assertThrows(PackageManagerException.class, () -> underTest.downloadContentPackage(PACKAGE_PATH, outputFile, false));
    }
  }

  @Test
  void testDownloadContentPackage_ConnectionFailure() throws Exception {
    stubFor(get(PACKAGE_PATH).willReturn(WireMock.aResponse()
      .withFault(Fault.CONNECTION_RESET_BY_PEER)));
    String outputFile = tempDir.resolve("download.zip").toString();

    try (PackageDownloader underTest = new PackageDownloader(props)) {
      assertThrows(PackageManagerException.class, () -> underTest.downloadContentPackage(PACKAGE_PATH, outputFile, false));
    }
  }

}
