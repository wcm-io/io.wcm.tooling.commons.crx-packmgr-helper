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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.wcm.tooling.commons.packmgr.PackageManagerException;
import io.wcm.tooling.commons.packmgr.download.composum.ComposumPackageDownloader;
import io.wcm.tooling.commons.packmgr.download.crx.CrxPackageDownloader;
import io.wcm.tooling.commons.packmgr.install.VendorInstallerFactory.Service;
import io.wcm.tooling.commons.packmgr.install.composum.ComposumPackageInstaller;
import io.wcm.tooling.commons.packmgr.install.crx.CrxPackageInstaller;

class VendorInstallerFactoryTest {

  private static final String CRX_URL = "http://localhost:4502/crx/packmgr/service";
  private static final String COMPOSUM_URL = "http://localhost:4502/bin/cpm/package.service.html";
  private static final String UNSUPPORTED_URL = "http://localhost:4502/unsupported";

  @Test
  void testIdentify() {
    assertEquals(Service.CRX, VendorInstallerFactory.identify(CRX_URL));
    assertEquals(Service.COMPOSUM, VendorInstallerFactory.identify(COMPOSUM_URL));
    assertEquals(Service.UNSUPPORTED, VendorInstallerFactory.identify(UNSUPPORTED_URL));
  }

  @Test
  void testGetBaseUrl() {
    assertEquals("http://localhost:4502", VendorInstallerFactory.getBaseUrl(CRX_URL));
    assertEquals("http://localhost:4502", VendorInstallerFactory.getBaseUrl(COMPOSUM_URL));
    assertEquals(UNSUPPORTED_URL, VendorInstallerFactory.getBaseUrl(UNSUPPORTED_URL));
  }

  @Test
  void testGetPackageInstaller() {
    assertInstanceOf(CrxPackageInstaller.class, VendorInstallerFactory.getPackageInstaller(CRX_URL));
    assertInstanceOf(ComposumPackageInstaller.class, VendorInstallerFactory.getPackageInstaller(COMPOSUM_URL));
    assertThrows(PackageManagerException.class, () -> VendorInstallerFactory.getPackageInstaller(UNSUPPORTED_URL));
  }

  @Test
  void testGetPackageDownloader() {
    assertInstanceOf(CrxPackageDownloader.class, VendorInstallerFactory.getPackageDownloader(CRX_URL));
    assertInstanceOf(ComposumPackageDownloader.class, VendorInstallerFactory.getPackageDownloader(COMPOSUM_URL));
    assertThrows(PackageManagerException.class, () -> VendorInstallerFactory.getPackageDownloader(UNSUPPORTED_URL));
  }

}
