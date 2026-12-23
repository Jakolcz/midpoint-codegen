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

@ConnectorModel
public class AttributeFlagsClass {

    @UidField
    @ConnectorAttribute(value = "__UID__", creatable = false, updateable = false)
    private String id = "id-1";
    @NameField
    private String login = "login-1";
    @ConnectorAttribute(required = true)
    private String email = "a@b.c";
    @ConnectorAttribute(creatable = false)
    private String notCreatable = "c";
    @ConnectorAttribute(updateable = false)
    private String notUpdateable = "u";
    @ConnectorAttribute(returnedByDefault = false)
    private String notReturned = "r";
    @ConnectorAttribute(readable = false, returnedByDefault = false)
    private String notReadable = "p";

    public String getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getEmail() {
        return email;
    }

    public String getNotCreatable() {
        return notCreatable;
    }

    public String getNotUpdateable() {
        return notUpdateable;
    }

    public String getNotReturned() {
        return notReturned;
    }

    public String getNotReadable() {
        return notReadable;
    }
}
