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

import org.junit.jupiter.api.Test;

class ProxyTest {

  @Test
  void testWithoutAuthentication() {
    Proxy underTest = new Proxy("p1", "http", "proxy.example.com", 3128, null, null, null);
    assertFalse(underTest.useAuthentication());
    assertFalse(underTest.isNonProxyHost("localhost"));
    assertEquals("p1{protocol='http', host='proxy.example.com', port=3128}", underTest.toString());
  }

  @Test
  void testWithAuthentication() {
    Proxy underTest = new Proxy("p1", "http", "proxy.example.com", 3128, "user", "pwd", null);
    assertTrue(underTest.useAuthentication());
    assertEquals("p1{protocol='http', host='proxy.example.com', port=3128, with username/passport authentication}", underTest.toString());
  }

  @Test
  void testNonProxyHosts() {
    Proxy underTest = new Proxy("p1", "http", "proxy.example.com", 3128, "", null, "localhost|*.internal.example.com");
    assertFalse(underTest.useAuthentication());
    assertTrue(underTest.isNonProxyHost("localhost"));
    assertTrue(underTest.isNonProxyHost("host1.internal.example.com"));
    assertFalse(underTest.isNonProxyHost("www.example.com"));
    assertFalse(underTest.isNonProxyHost(null));
  }

}
