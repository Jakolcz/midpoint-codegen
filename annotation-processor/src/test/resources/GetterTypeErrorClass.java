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

@ConnectorModel(unsupportedTypePolicy = ReportingPolicy.ERROR)
public class GetterTypeErrorClass {

    @UidField
    @NameField
    private String id;
    // A supported field read through a getter of an unsupported type: reported on the getter
    private String note;
    // A void method isn't a getter, so this is a missing getter, not a crash
    private String foo;

    public String getId() {
        return id;
    }

    public Date getNote() {
        return null;
    }

    public void getFoo() {
    }
}
