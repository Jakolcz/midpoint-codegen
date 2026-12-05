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
import dev.kolacek.midpoint.codegen.annotation.IgnoreAttribute;
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;

@ConnectorModel
public class DuplicateNameClass {

    // ConnId's name on the String @NameField is allowed
    @UidField
    @NameField
    @ConnectorAttribute("__NAME__")
    private String id;
    private String mail;
    @ConnectorAttribute("mail")
    private String backupMail;
    @ConnectorAttribute("MAIL")
    private String otherMail;
    @ConnectorAttribute("__uid__")
    private String legacyId;
    // Never generated, so they can't collide: no getter, and ignored
    @ConnectorAttribute("mail")
    private String oldMail;
    @IgnoreAttribute
    @ConnectorAttribute("mail")
    private String ignoredMail;

    public String getId() {
        return id;
    }

    public String getMail() {
        return mail;
    }

    public String getBackupMail() {
        return backupMail;
    }

    public String getOtherMail() {
        return otherMail;
    }

    public String getLegacyId() {
        return legacyId;
    }
}
