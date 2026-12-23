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

package dev.kolacek.midpoint.codegen.processor.generator.exception;

/**
 * The model has no {@code @UidField} or no {@code @NameField} with a getter, so its class can't be generated. The
 * preprocessor has already reported the error.
 */
public class MissingIdentifierFieldException extends RuntimeException {

    /**
     * Creates an exception for one of the two fields.
     *
     * @param identifierType the missing field, {@code Uid} or {@code Name}
     */
    public MissingIdentifierFieldException(String identifierType) {
        super("Missing required " + identifierType + " field in connector model");
    }
}
