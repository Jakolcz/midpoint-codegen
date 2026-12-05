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

package dev.kolacek.generator.test;

import dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute;
import dev.kolacek.midpoint.codegen.annotation.ConnectorModel;
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;
import dev.kolacek.midpoint.codegen.config.ReportingPolicy;

import java.util.UUID;

/**
 * The @ConnectorAttribute asks for a regular attribute, which a UUID can't be, so it is still reported.
 */
@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR)
public class UuidAttributeClass {

    @UidField
    @NameField
    @ConnectorAttribute(value = "externalId", required = true)
    private UUID id;

    public UUID getId() {
        return id;
    }
}
