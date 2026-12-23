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

package dev.kolacek.midpoint.codegen.processor.generator.util;

import dev.kolacek.midpoint.codegen.annotation.EnumAttribute;

import javax.annotation.Nullable;

/**
 * Reads values of annotations that may be missing.
 */
public final class AnnotationUtil {
    private AnnotationUtil() {
    }

    /**
     * Returns the name of the method that converts an enum to a {@code String}.
     *
     * @param enumAttribute the annotation of the enum field, or {@code null} if it has none
     * @return the method name, {@link EnumAttribute#DEFAULT_TO_STRING_METHOD} without the annotation
     */
    public static String getEnumToString(@Nullable EnumAttribute enumAttribute) {
        if (enumAttribute == null) {
            return EnumAttribute.DEFAULT_TO_STRING_METHOD;
        }
        return enumAttribute.toStringMethod();
    }
}
