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
import org.identityconnectors.common.security.GuardedString;

import java.util.List;

/**
 * ConnId accepts only a single GuardedString as a password, and finds the password ignoring case.
 */
@ConnectorModel
public class PasswordTypeClass {

    @UidField
    @NameField
    private String id;
    @ConnectorAttribute("__PASSWORD__")
    private String password;
    @ConnectorAttribute("__current_password__")
    private List<GuardedString> currentPasswords;

    public String getId() {
        return id;
    }

    public String getPassword() {
        return password;
    }

    public List<GuardedString> getCurrentPasswords() {
        return currentPasswords;
    }
}
