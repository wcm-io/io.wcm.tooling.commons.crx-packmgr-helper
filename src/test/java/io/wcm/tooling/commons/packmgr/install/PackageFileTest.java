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

import static io.wcm.tooling.commons.packmgr.PackageManagerTestUtil.EXAMPLE_PACKAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.apache.jackrabbit.vault.packaging.DependencyHandling;
import org.junit.jupiter.api.Test;

class PackageFileTest {

  @Test
  void testDefaults() {
    PackageFile underTest = new PackageFile();
    underTest.setFile(EXAMPLE_PACKAGE);
    assertEquals(EXAMPLE_PACKAGE, underTest.getFile());
    assertTrue(underTest.isInstall());
    assertTrue(underTest.isRecursive());
    assertEquals(0, underTest.getDelayAfterInstallSec());
    assertNull(underTest.getDependencyHandling());
    assertNull(underTest.getHttpSocketTimeoutSec());
  }

  @Test
  void testSetters() {
    PackageFile underTest = new PackageFile();
    underTest.setInstall(false);
    underTest.setRecursive(false);
    underTest.setDelayAfterInstallSec(5);
    underTest.setDependencyHandling(DependencyHandling.STRICT);
    underTest.setHttpSocketTimeoutSec(30);
    assertFalse(underTest.isInstall());
    assertFalse(underTest.isRecursive());
    assertEquals(5, underTest.getDelayAfterInstallSec());
    assertEquals(DependencyHandling.STRICT, underTest.getDependencyHandling());
    assertEquals(30, underTest.getHttpSocketTimeoutSec());
  }

  @Test
  void testForce_AutoDetect() {
    PackageFile underTest = new PackageFile();
    underTest.setFile(new File("my-package-1.0.0-SNAPSHOT.zip"));
    assertTrue(underTest.isForce());
    underTest.setFile(new File("my-package-1.0.0.zip"));
    assertFalse(underTest.isForce());
  }

  @Test
  void testForce_Explicit() {
    PackageFile underTest = new PackageFile();
    underTest.setFile(new File("my-package-1.0.0-SNAPSHOT.zip"));
    underTest.setForce(false);
    assertFalse(underTest.isForce());
    underTest.setForce(Boolean.TRUE);
    assertTrue(underTest.isForce());
  }

  @Test
  void testDelayAfterInstallSecAutoDetect_ContentPackage() {
    PackageFile underTest = new PackageFile();
    underTest.setFile(EXAMPLE_PACKAGE);
    underTest.setDelayAfterInstallSecAutoDetect();
    assertEquals(0, underTest.getDelayAfterInstallSec());
  }

  @Test
  void testDelayAfterInstallSecAutoDetect_InvalidFile() {
    PackageFile underTest = new PackageFile();
    underTest.setFile(new File("target/non-existing.zip"));
    underTest.setDelayAfterInstallSecAutoDetect();
    assertEquals(0, underTest.getDelayAfterInstallSec());
  }

}
