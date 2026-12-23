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
 * Marks the field whose value becomes the {@link org.identityconnectors.framework.common.objects.Name} of the connector object.
 * <p>
 * A class annotated with {@link ConnectorModel} must have exactly one {@code @NameField}, which may be the same field as
 * the {@link UidField}. The field needs a getter, whatever the {@link ConnectorModel#missingGetterPolicy()}, and the
 * getter may not return an array, an {@link Iterable}, an {@link java.util.Optional}, one of
 * {@link java.util.OptionalInt}, {@link java.util.OptionalLong} and {@link java.util.OptionalDouble}, a ConnId
 * {@link org.identityconnectors.framework.common.objects.Attribute}, a record, or a type without its own {@code toString()}.
 * A value that isn't a {@code String} is converted to one, an enum by its {@link EnumAttribute#toStringMethod()}.
 * </p>
 * <p>
 * Like any other field, the field is also added as an ordinary attribute, if its type is supported.
 * </p>
 *
 * @see UidField
 * @see org.identityconnectors.framework.common.objects.ConnectorObjectBuilder#setName(String)
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.FIELD)
public @interface NameField {
}
