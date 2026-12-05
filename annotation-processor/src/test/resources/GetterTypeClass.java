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

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Plain fields whose getter returns another type: the getter's type decides.
 */
@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR, missingGetterPolicy = ReportingPolicy.ERROR)
public class GetterTypeClass {

    // An Optional field is a valid uid and name when its getter returns a single String
    @UidField
    @NameField
    private Optional<String> id = Optional.of("id-1");
    // An enum field read as a String, so its @EnumAttribute has no effect
    @EnumAttribute(toStringMethod = "label")
    private Status status = Status.ACTIVE;
    // A String field read as an enum
    private String level = "HIGH";
    // A List field read as a Collection
    private List<String> roles = List.of("admin", "user");

    public String getId() {
        return id.orElseThrow();
    }

    public String getStatus() {
        return status.name().toLowerCase();
    }

    public Level getLevel() {
        return Level.valueOf(level);
    }

    public Collection<String> getRoles() {
        return roles;
    }

    public enum Status {
        ACTIVE;

        public String label() {
            return "Active";
        }
    }

    public enum Level {
        LOW,
        HIGH
    }
}
