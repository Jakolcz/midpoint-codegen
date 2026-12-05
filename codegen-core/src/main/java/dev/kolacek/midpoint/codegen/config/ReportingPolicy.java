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

package dev.kolacek.midpoint.codegen.config;

/**
 * How the annotation processor reports a field it can't generate code for, because the field has no getter or its type
 * isn't supported. The field is left out of the generated code.
 *
 * @see dev.kolacek.midpoint.codegen.annotation.ConnectorModel#missingGetterPolicy()
 * @see dev.kolacek.midpoint.codegen.annotation.ConnectorModel#unsupportedTypePolicy()
 */
public enum ReportingPolicy {

    /**
     * Leave the field out without a message.
     */
    IGNORE,
    /**
     * Leave the field out and report a compiler warning.
     */
    WARNING,
    /**
     * Report a compiler error, which fails the compilation.
     */
    ERROR
}
