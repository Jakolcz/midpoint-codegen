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
import org.identityconnectors.common.security.GuardedString;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Every attribute left null, of every kind of type. ConnId rejects null for __PASSWORD__.
 */
@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR, missingGetterPolicy = ReportingPolicy.ERROR)
public class NullValuesClass {

    @UidField
    @NameField
    private String id = "id-1";
    private int count;
    private String text;
    private Integer number;
    private byte[] bytes;
    private Kind kind;
    private Optional<String> nickname;
    private String[] array;
    private List<String> list;
    private Set<Long> set;
    @ConnectorAttribute("__PASSWORD__")
    private GuardedString password;
    @ConnectorAttribute("__ENABLE__")
    private Boolean enabled;

    public String getId() {
        return id;
    }

    public int getCount() {
        return count;
    }

    public String getText() {
        return text;
    }

    public Integer getNumber() {
        return number;
    }

    public byte[] getBytes() {
        return bytes;
    }

    public Kind getKind() {
        return kind;
    }

    public Optional<String> getNickname() {
        return nickname;
    }

    public String[] getArray() {
        return array;
    }

    public List<String> getList() {
        return list;
    }

    public Set<Long> getSet() {
        return set;
    }

    public GuardedString getPassword() {
        return password;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public enum Kind {
        FIRST
    }
}
