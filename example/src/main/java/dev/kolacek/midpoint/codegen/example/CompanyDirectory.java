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

import java.time.ZonedDateTime;
import java.util.List;

/**
 * Stands in for the client of your target system, such as a SOAP or database client. The data is fixed.
 */
class CompanyDirectory {

    private final String emailDomain;

    CompanyDirectory(String emailDomain) {
        this.emailDomain = emailDomain;
    }

    List<User> users() {
        return List.of(
                new User("1", "jdoe", "jdoe@" + emailDomain, "+420 555 0100", true, User.Type.EMPLOYEE,
                        List.of("staff", "admins"), ZonedDateTime.parse("2026-01-15T08:30:00Z")),
                new User("2", "asmith", "asmith@" + emailDomain, null, false, User.Type.CONTRACTOR, List.of(), null));
    }

    List<Group> groups() {
        return List.of(
                new Group("10", "staff", "All employees"),
                new Group("11", "admins", null));
    }
}
