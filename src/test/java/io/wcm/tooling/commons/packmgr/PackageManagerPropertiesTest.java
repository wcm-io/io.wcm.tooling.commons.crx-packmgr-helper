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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PackageManagerPropertiesTest {

  @Test
  void testDefaults() {
    PackageManagerProperties underTest = new PackageManagerProperties();
    assertEquals(24, underTest.getRetryCount());
    assertEquals(5, underTest.getRetryDelaySec());
    assertEquals(360, underTest.getBundleStatusWaitLimitSec());
    assertEquals(30, underTest.getSystemReadyWaitLimitSec());
    assertEquals(360, underTest.getPackageManagerInstallStatusWaitLimitSec());
    assertEquals(10, underTest.getHttpConnectTimeoutSec());
    assertEquals(60, underTest.getHttpSocketTimeoutSec());
    assertEquals("INFO", underTest.getPackageManagerOutputLogLevel());
    assertFalse(underTest.isRelaxedSSLCheck());
    assertTrue(underTest.getBundleStatusBlacklistBundleNames().isEmpty());
    assertTrue(underTest.getBundleStatusWhitelistBundleNames().isEmpty());
  }

  @Test
  void testSetters() {
    PackageManagerProperties underTest = new PackageManagerProperties();
    underTest.setPackageManagerUrl("http://localhost:4502/crx/packmgr/service");
    underTest.setUserId("user");
    underTest.setPassword("pwd");
    underTest.setOAuth2AccessToken("token");
    underTest.setConsoleUserId("consoleUser");
    underTest.setConsolePassword("consolePwd");
    underTest.setConsoleOAuth2AccessToken("consoleToken");
    underTest.setRetryCount(3);
    underTest.setRetryDelaySec(1);
    underTest.setBundleStatusUrl("http://localhost:4502/system/console/bundles/.json");
    underTest.setBundleStatusWaitLimitSec(10);
    underTest.setBundleStatusBlacklistBundleNames(List.of("^bundle1$", "^bundle2$"));
    underTest.setBundleStatusWhitelistBundleNames(List.of("^bundle3$"));
    underTest.setSystemReadyUrl("http://localhost:4502/systemready");
    underTest.setSystemReadyWaitLimitSec(20);
    underTest.setPackageManagerInstallStatusURL("http://localhost:4502/crx/packmgr/installstatus.jsp");
    underTest.setPackageManagerInstallStatusWaitLimitSec(30);
    underTest.setRelaxedSSLCheck(true);
    underTest.setHttpConnectTimeoutSec(40);
    underTest.setHttpSocketTimeoutSec(50);
    underTest.setProxies(List.of(new Proxy("p1", "http", "proxy", 3128, null, null, null)));
    underTest.setPackageManagerOutputLogLevel("DEBUG");

    assertEquals("http://localhost:4502/crx/packmgr/service", underTest.getPackageManagerUrl());
    assertEquals("user", underTest.getUserId());
    assertEquals("pwd", underTest.getPassword());
    assertEquals("token", underTest.getOAuth2AccessToken());
    assertEquals("consoleUser", underTest.getConsoleUserId());
    assertEquals("consolePwd", underTest.getConsolePassword());
    assertEquals("consoleToken", underTest.getConsoleOAuth2AccessToken());
    assertEquals(3, underTest.getRetryCount());
    assertEquals(1, underTest.getRetryDelaySec());
    assertEquals("http://localhost:4502/system/console/bundles/.json", underTest.getBundleStatusUrl());
    assertEquals(10, underTest.getBundleStatusWaitLimitSec());
    assertEquals(2, underTest.getBundleStatusBlacklistBundleNames().size());
    assertTrue(underTest.getBundleStatusBlacklistBundleNames().get(0).matcher("bundle1").matches());
    assertEquals(1, underTest.getBundleStatusWhitelistBundleNames().size());
    assertTrue(underTest.getBundleStatusWhitelistBundleNames().get(0).matcher("bundle3").matches());
    assertEquals("http://localhost:4502/systemready", underTest.getSystemReadyUrl());
    assertEquals(20, underTest.getSystemReadyWaitLimitSec());
    assertEquals("http://localhost:4502/crx/packmgr/installstatus.jsp", underTest.getPackageManagerInstallStatusURL());
    assertEquals(30, underTest.getPackageManagerInstallStatusWaitLimitSec());
    assertTrue(underTest.isRelaxedSSLCheck());
    assertEquals(40, underTest.getHttpConnectTimeoutSec());
    assertEquals(50, underTest.getHttpSocketTimeoutSec());
    assertEquals(1, underTest.getProxies().size());
    assertEquals("DEBUG", underTest.getPackageManagerOutputLogLevel());
  }

}
