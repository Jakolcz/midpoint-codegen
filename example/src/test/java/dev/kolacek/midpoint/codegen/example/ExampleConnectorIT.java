/*
 * Copyright 2025 Jakub Koláček
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.kolacek.midpoint.codegen.example;

import org.identityconnectors.framework.api.APIConfiguration;
import org.identityconnectors.framework.api.ConnectorFacade;
import org.identityconnectors.framework.api.ConnectorFacadeFactory;
import org.identityconnectors.framework.api.ConnectorInfo;
import org.identityconnectors.framework.api.ConnectorInfoManagerFactory;
import org.identityconnectors.framework.common.objects.ConnectorObject;
import org.identityconnectors.framework.common.objects.Name;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.identityconnectors.framework.common.objects.filter.Filter;
import org.identityconnectors.framework.common.objects.filter.FilterBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Loads the packaged JAR as a connector bundle through ConnId and calls the connector.
 */
class ExampleConnectorIT {

    private static ConnectorFacade connector;

    @BeforeAll
    static void loadBundle() throws Exception {
        String bundlePath = System.getProperty("bundle");
        assertNotNull(bundlePath, "System property 'bundle' is not set; run 'mvn verify' or pass -Dbundle=<path to the JAR>");
        URL bundle = Path.of(bundlePath).toUri().toURL();
        List<ConnectorInfo> connectors = ConnectorInfoManagerFactory.getInstance().getLocalManager(bundle).getConnectorInfos();
        assertEquals(1, connectors.size());
        assertEquals("CodeGen Example Connector", connectors.get(0).getConnectorDisplayName());
        APIConfiguration configuration = connectors.get(0).createDefaultAPIConfiguration();
        // midPoint registers no ConnId connector at all when one has no properties
        assertEquals(List.of("emailDomain"), configuration.getConfigurationProperties().getPropertyNames());
        configuration.getConfigurationProperties().setPropertyValue("emailDomain", "example.org");
        // By default ConnId drops the objects that don't match the filter, which would hide a connector that ignores it
        configuration.getResultsHandlerConfiguration().setFilteredResultsHandlerInValidationMode(true);
        connector = ConnectorFacadeFactory.getInstance().newInstance(configuration);
    }

    @Test
    void schema() {
        assertNotNull(connector.schema().findObjectClassInfo(ObjectClass.ACCOUNT_NAME));
        assertNotNull(connector.schema().findObjectClassInfo(ObjectClass.GROUP_NAME));
    }

    @Test
    void searchAll() {
        assertEquals(List.of("jdoe", "asmith"), names(search(ObjectClass.ACCOUNT, null)));
        assertEquals(List.of("staff", "admins"), names(search(ObjectClass.GROUP, null)));
    }

    @Test
    void searchByName() {
        List<ConnectorObject> found = search(ObjectClass.ACCOUNT, FilterBuilder.equalTo(new Name("asmith")));

        assertEquals(List.of("asmith"), names(found));
        assertEquals("2", found.get(0).getUid().getUidValue());
        assertEquals(List.of("asmith@example.org"), found.get(0).getAttributeByName("mail").getValue());
        assertEquals(List.of("CONTRACTOR"), found.get(0).getAttributeByName("type").getValue());
        assertNull(found.get(0).getAttributeByName("phone"));
    }

    private static List<ConnectorObject> search(ObjectClass objectClass, Filter filter) {
        List<ConnectorObject> found = new ArrayList<>();
        connector.search(objectClass, filter, found::add, null);
        return found;
    }

    private static List<String> names(List<ConnectorObject> objects) {
        return objects.stream().map(object -> object.getName().getNameValue()).toList();
    }
}
