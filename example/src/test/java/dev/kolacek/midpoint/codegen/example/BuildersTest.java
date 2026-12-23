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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The generated builders give the same schema and objects as the hand-written ones.
 */
class BuildersTest {

    private final CompanyDirectory directory = new CompanyDirectory("example.com");

    @Test
    void sameSchema() {
        assertEquals(HandWrittenBuilders.userInfo().build(), UserBuilders.objectClassInfoBuilder().build());
        assertEquals(HandWrittenBuilders.groupInfo().build(), GroupBuilders.objectClassInfoBuilder().build());
    }

    @Test
    void sameObjects() {
        for (User user : directory.users()) {
            assertEquals(HandWrittenBuilders.userObject(user).build(), UserBuilders.connectorObjectBuilder(user).build());
        }
        for (Group group : directory.groups()) {
            assertEquals(HandWrittenBuilders.groupObject(group).build(), GroupBuilders.connectorObjectBuilder(group).build());
        }
    }
}
