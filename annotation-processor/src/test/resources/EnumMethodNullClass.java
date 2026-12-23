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

import dev.kolacek.midpoint.codegen.annotation.ConnectorModel;
import dev.kolacek.midpoint.codegen.annotation.EnumAttribute;
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;
import dev.kolacek.midpoint.codegen.config.ReportingPolicy;

import java.util.Optional;

/**
 * An enum value whose @EnumAttribute method returns null adds no attribute, like a null value.
 */
@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR, missingGetterPolicy = ReportingPolicy.ERROR)
public class EnumMethodNullClass {

    @UidField
    @NameField
    private String id = "id-1";
    @EnumAttribute(toStringMethod = "getCode")
    private Kind kind = Kind.UNKNOWN;
    @EnumAttribute(toStringMethod = "getCode")
    private Optional<Kind> optionalKind = Optional.of(Kind.UNKNOWN);

    public String getId() {
        return id;
    }

    public Kind getKind() {
        return kind;
    }

    public Optional<Kind> getOptionalKind() {
        return optionalKind;
    }

    public enum Kind {
        UNKNOWN;

        public String getCode() {
            return null;
        }
    }
}
