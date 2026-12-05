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
import dev.kolacek.midpoint.codegen.annotation.EnumAttribute;
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;
import dev.kolacek.midpoint.codegen.config.ReportingPolicy;

import java.util.Optional;

/**
 * Optional fields, and plain fields whose getter returns an Optional. A new instance is populated, {@link #empty()} isn't.
 */
@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR, missingGetterPolicy = ReportingPolicy.ERROR)
public class OptionalClass {

    @UidField
    @NameField
    private String id = "id-1";
    @ConnectorAttribute(required = true)
    private Optional<String> nickname = Optional.of("nick");
    private Optional<Integer> age = Optional.of(42);
    @EnumAttribute(toStringMethod = "getCode")
    private Optional<Kind> kind = Optional.of(Kind.FIRST);
    private String email = "a@b.c";
    @EnumAttribute(toStringMethod = "getCode")
    private Kind plainKind = Kind.SECOND;

    public static OptionalClass empty() {
        OptionalClass empty = new OptionalClass();
        empty.nickname = Optional.empty();
        empty.age = null;
        empty.kind = Optional.empty();
        empty.email = null;
        empty.plainKind = null;
        return empty;
    }

    public String getId() {
        return id;
    }

    public Optional<String> getNickname() {
        return nickname;
    }

    public Optional<Integer> getAge() {
        return age;
    }

    public Optional<Kind> getKind() {
        return kind;
    }

    public Optional<String> getEmail() {
        return Optional.ofNullable(email);
    }

    public Optional<Kind> getPlainKind() {
        return Optional.ofNullable(plainKind);
    }

    public enum Kind {
        FIRST,
        SECOND;

        public String getCode() {
            return name().toLowerCase();
        }
    }
}
