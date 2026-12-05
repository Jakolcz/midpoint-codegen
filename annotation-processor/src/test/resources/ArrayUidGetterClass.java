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
public class ArrayUidGetterClass {

    // The field is a String, but the getter the uid is read from returns an array
    @UidField
    @ConnectorAttribute(getterName = "getRawId")
    private String id;
    @NameField
    private String name;

    public byte[] getRawId() {
        return id.getBytes();
    }

    public String getName() {
        return name;
    }
}
