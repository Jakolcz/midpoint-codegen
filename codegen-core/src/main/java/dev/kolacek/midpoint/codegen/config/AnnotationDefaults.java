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
 * Default values of the annotation attributes, shared by the annotations and the annotation processor.
 */
public final class AnnotationDefaults {

    private AnnotationDefaults() {
    }

    /**
     * Defaults of {@link dev.kolacek.midpoint.codegen.annotation.ConnectorModel}.
     */
    public static final class ConnectorModel {
        private ConnectorModel() {
        }

        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorModel#objectClassType()}, which is
         * {@link org.identityconnectors.framework.common.objects.ObjectClass#ACCOUNT_NAME}.
         */
        public static final String OBJECT_CLASS_TYPE = "__ACCOUNT__";
        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorModel#suffix()}: {@code MyClass} generates
         * {@code MyClassBuilders}.
         */
        public static final String SUFFIX = "Builders";
    }

    /**
     * Defaults of {@link dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute}.
     */
    public static final class ConnectorAttribute {
        private ConnectorAttribute() {
        }

        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute#required()}: attributes aren't required.
         */
        public static final boolean DEFAULT_REQUIRED = false;
        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute#creatable()}: attributes can be set on create.
         */
        public static final boolean DEFAULT_CREATABLE = true;
        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute#updateable()}: attributes can be changed on update.
         */
        public static final boolean DEFAULT_UPDATEABLE = true;
        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute#readable()}: attributes can be read.
         */
        public static final boolean DEFAULT_READABLE = true;
        /**
         * Default {@link dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute#returnedByDefault()}: attributes are returned by default.
         */
        public static final boolean DEFAULT_RETURNED_BY_DEFAULT = true;
    }
}
