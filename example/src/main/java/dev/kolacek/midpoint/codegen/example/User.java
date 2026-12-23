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

import dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute;
import dev.kolacek.midpoint.codegen.annotation.ConnectorModel;
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

/**
 * A user of the target system. CodeGen generates {@code UserBuilders} from it.
 */
@ConnectorModel
public class User {

    // Assigned by the target system
    @UidField
    @ConnectorAttribute(value = "__UID__", creatable = false, updateable = false)
    private final String id;

    @NameField
    @ConnectorAttribute(value = "__NAME__", required = true)
    private final String login;

    @ConnectorAttribute(value = "mail", required = true)
    private final String email;

    // May be null
    private final String phone;

    // ConnId's name for the activation status
    @ConnectorAttribute("__ENABLE__")
    private final boolean enabled;

    private final Type type;

    private final List<String> groups;

    @ConnectorAttribute(creatable = false, updateable = false)
    private final ZonedDateTime lastLogin;

    public User(String id, String login, String email, String phone, boolean enabled, Type type, List<String> groups, ZonedDateTime lastLogin) {
        this.id = id;
        this.login = login;
        this.email = email;
        this.phone = phone;
        this.enabled = enabled;
        this.type = type;
        this.groups = groups;
        this.lastLogin = lastLogin;
    }

    public String getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Type getType() {
        return type;
    }

    public List<String> getGroups() {
        return groups;
    }

    public Optional<ZonedDateTime> getLastLogin() {
        return Optional.ofNullable(lastLogin);
    }

    public enum Type {
        EMPLOYEE,
        CONTRACTOR
    }
}
