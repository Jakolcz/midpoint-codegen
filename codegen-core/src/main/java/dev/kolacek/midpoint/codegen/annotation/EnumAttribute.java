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

package dev.kolacek.midpoint.codegen.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation for configuring enum attributes.
 * <p>
 * This annotation is used to specify how to handle enum attributes in the code generation process.
 * </p>
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.FIELD)
public @interface EnumAttribute {

    /**
     * Default {@link #toStringMethod()}, which is {@link Enum#name()}.
     */
    String DEFAULT_TO_STRING_METHOD = "name";

    /**
     * Sets method name that is used to stringify given enum.
     *
     * @return Name of the method that is used to stringify the enum field, default is {@code name}.
     */
    String toStringMethod() default DEFAULT_TO_STRING_METHOD;
}
