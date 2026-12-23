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

import dev.kolacek.midpoint.codegen.config.AnnotationDefaults;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to specify details about a connector attribute.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.FIELD)
public @interface ConnectorAttribute {

    /**
     * The name of the attribute, if empty, name of the field is used.
     *
     * @return Name of the attribute.
     */
    String value() default "";

    /**
     * Whether the schema marks the attribute as required. The generated code doesn't enforce it: an empty or null
     * {@code Optional} adds no attribute, even to a required one.
     *
     * @return {@code true} if the attribute is required.
     */
    boolean required() default AnnotationDefaults.ConnectorAttribute.DEFAULT_REQUIRED;

    /**
     * Whether the schema marks the attribute as writable when an object is created. The generated code doesn't enforce it.
     *
     * @return {@code false} if the attribute can't be set on create.
     */
    boolean creatable() default AnnotationDefaults.ConnectorAttribute.DEFAULT_CREATABLE;

    /**
     * Whether the schema marks the attribute as writable when an object is updated. The generated code doesn't enforce it.
     *
     * @return {@code false} if the attribute can't be changed on update.
     */
    boolean updateable() default AnnotationDefaults.ConnectorAttribute.DEFAULT_UPDATEABLE;

    /**
     * Whether the schema marks the attribute as readable. ConnId rejects an attribute that isn't readable but is returned
     * by default, so {@code readable = false} without {@code returnedByDefault = false} is a compile error. The generated
     * code doesn't enforce it: {@code connectorObjectBuilder} adds the value of an attribute that isn't readable too.
     *
     * @return {@code false} if the attribute can't be read.
     */
    boolean readable() default AnnotationDefaults.ConnectorAttribute.DEFAULT_READABLE;

    /**
     * Whether the schema marks the attribute as returned by default, without being asked for. The generated code doesn't
     * enforce it: {@code connectorObjectBuilder} adds the value of an attribute that isn't returned by default too.
     *
     * @return {@code false} if the attribute is returned only when it is asked for.
     */
    boolean returnedByDefault() default AnnotationDefaults.ConnectorAttribute.DEFAULT_RETURNED_BY_DEFAULT;

    /**
     * The name of the getter method for this attribute. If not specified, the default getter name will be used, following the JavaBean naming conventions.
     * <p>
     * For example, if the field is named {@code myField}, the default getter name will be {@code getMyField}.
     * Primitive {@code boolean} fields will use {@code isMyField} as the getter name, boxed {@code Boolean} fields will use {@code getMyField}.
     * </p>
     *
     * @return Name of the getter method.
     */
    String getterName() default "";
}
