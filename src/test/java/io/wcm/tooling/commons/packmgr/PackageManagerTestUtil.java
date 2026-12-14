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

import java.io.File;

/**
 * Helper methods for package manager tests using WireMock.
 */
public final class PackageManagerTestUtil {

  /**
   * Path of CRX package manager service.
   */
  public static final String CRX_SERVICE_PATH = "/crx/packmgr/service";

  /**
   * Example content package file (group: sample, name: mapping-sample, version: 1-SNAPSHOT).
   */
  public static final File EXAMPLE_PACKAGE = new File("src/test/resources/package/example.zip");

  private PackageManagerTestUtil() {
    // static methods only
  }

  /**
   * @param baseUrl WireMock base URL
   * @return Package manager properties pointing to CRX package manager, without retries
   */
  public static PackageManagerProperties createProperties(String baseUrl) {
    PackageManagerProperties props = new PackageManagerProperties();
    props.setPackageManagerUrl(baseUrl + CRX_SERVICE_PATH);
    props.setUserId("admin");
    props.setPassword("admin");
    props.setRetryCount(0);
    props.setRetryDelaySec(0);
    return props;
  }

}
