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

import org.identityconnectors.framework.common.exceptions.ConfigurationException;
import org.identityconnectors.framework.spi.AbstractConfiguration;
import org.identityconnectors.framework.spi.ConfigurationProperty;

/**
 * The address and credentials of your target system go here.
 * <p>
 * Keep at least one property: midPoint fails on a connector without any, and then registers no ConnId connector at all.
 */
public class ExampleConfiguration extends AbstractConfiguration {

    private String emailDomain = "example.com";

    @ConfigurationProperty(displayMessageKey = "emailDomain.display", helpMessageKey = "emailDomain.help", required = true)
    public String getEmailDomain() {
        return emailDomain;
    }

    public void setEmailDomain(String emailDomain) {
        this.emailDomain = emailDomain;
    }

    @Override
    public void validate() {
        if (emailDomain == null || emailDomain.isBlank()) {
            throw new ConfigurationException("The email domain is missing");
        }
    }
}
