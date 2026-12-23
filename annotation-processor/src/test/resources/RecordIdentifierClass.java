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
import dev.kolacek.midpoint.codegen.annotation.NameField;
import dev.kolacek.midpoint.codegen.annotation.UidField;

/**
 * The uid would be "UserId[value=abc]", the text of the record's generated toString().
 */
@ConnectorModel
public class RecordIdentifierClass {

    @UidField
    private UserId id;
    // The record's value is a valid name
    @NameField
    private UserId login;

    public UserId getId() {
        return id;
    }

    public String getLogin() {
        return login.value();
    }

    public record UserId(String value) {
    }
}
