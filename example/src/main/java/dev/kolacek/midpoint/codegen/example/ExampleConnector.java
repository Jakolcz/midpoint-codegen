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

import org.identityconnectors.framework.common.exceptions.ConnectorException;
import org.identityconnectors.framework.common.objects.ConnectorObject;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.identityconnectors.framework.common.objects.OperationOptions;
import org.identityconnectors.framework.common.objects.ResultsHandler;
import org.identityconnectors.framework.common.objects.Schema;
import org.identityconnectors.framework.common.objects.SchemaBuilder;
import org.identityconnectors.framework.common.objects.filter.Filter;
import org.identityconnectors.framework.common.objects.filter.FilterTranslator;
import org.identityconnectors.framework.spi.Configuration;
import org.identityconnectors.framework.spi.Connector;
import org.identityconnectors.framework.spi.ConnectorClass;
import org.identityconnectors.framework.spi.operations.SchemaOp;
import org.identityconnectors.framework.spi.operations.SearchOp;

import java.util.Collections;
import java.util.List;

/**
 * A read-only connector whose schema and objects come from the generated {@code UserBuilders} and {@code GroupBuilders}.
 */
@ConnectorClass(configurationClass = ExampleConfiguration.class, displayNameKey = "example.connector.display")
public class ExampleConnector implements Connector, SchemaOp, SearchOp<Filter> {

    private ExampleConfiguration configuration;
    private CompanyDirectory directory;

    @Override
    public void init(Configuration configuration) {
        this.configuration = (ExampleConfiguration) configuration;
        directory = new CompanyDirectory(this.configuration.getEmailDomain());
    }

    @Override
    public Configuration getConfiguration() {
        return configuration;
    }

    @Override
    public void dispose() {
        // Nothing to close
    }

    @Override
    public Schema schema() {
        SchemaBuilder schemaBuilder = new SchemaBuilder(ExampleConnector.class);
        schemaBuilder.defineObjectClass(UserBuilders.objectClassInfoBuilder().build());
        schemaBuilder.defineObjectClass(GroupBuilders.objectClassInfoBuilder().build());
        return schemaBuilder.build();
    }

    @Override
    public FilterTranslator<Filter> createFilterTranslator(ObjectClass objectClass, OperationOptions options) {
        // A null filter asks for all objects, and List.of does not take null
        return Collections::singletonList;
    }

    @Override
    public void executeQuery(ObjectClass objectClass, Filter query, ResultsHandler handler, OperationOptions options) {
        for (ConnectorObject object : load(objectClass)) {
            // Filters in memory. With many objects, translate the filter into a query of the target system instead.
            if ((query == null || query.accept(object)) && !handler.handle(object)) {
                return;
            }
        }
    }

    private List<ConnectorObject> load(ObjectClass objectClass) {
        if (objectClass.is(ObjectClass.ACCOUNT_NAME)) {
            return directory.users().stream().map(user -> UserBuilders.connectorObjectBuilder(user).build()).toList();
        }
        if (objectClass.is(ObjectClass.GROUP_NAME)) {
            return directory.groups().stream().map(group -> GroupBuilders.connectorObjectBuilder(group).build()).toList();
        }
        throw new ConnectorException("Unsupported object class " + objectClass.getObjectClassValue());
    }
}
