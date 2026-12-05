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
import dev.kolacek.midpoint.codegen.config.ReportingPolicy;

import java.util.Date;

@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.WARNING, missingGetterPolicy = ReportingPolicy.WARNING)
public class WarningPolicyClass<T> {

    @UidField
    @NameField
    private String id;
    private Date created;
    private String description;
    private char[] nickname;
    private T payload;

    public String getId() {
        return id;
    }

    public Date getCreated() {
        return created;
    }

    public char[] getNickname() {
        return nickname;
    }

    public T getPayload() {
        return payload;
    }
}
