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

package dev.kolacek.midpoint.codegen.processor.generator.meta;

import com.palantir.javapoet.TypeName;
import dev.kolacek.midpoint.codegen.config.AnnotationDefaults;

import javax.annotation.Nullable;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import java.util.Optional;

/**
 * A field of a connector model, and the attribute generated from it.
 */
public class FieldMeta {

    private String name;
    private String getterName;
    private TypeName fieldType;
    private boolean required;
    private boolean creatable = AnnotationDefaults.ConnectorAttribute.DEFAULT_CREATABLE;
    private boolean updateable = AnnotationDefaults.ConnectorAttribute.DEFAULT_UPDATEABLE;
    private boolean readable = AnnotationDefaults.ConnectorAttribute.DEFAULT_READABLE;
    private boolean returnedByDefault = AnnotationDefaults.ConnectorAttribute.DEFAULT_RETURNED_BY_DEFAULT;
    private boolean multivalued;
    private ExecutableElement getter;
    private EnumMeta enumMeta;
    private boolean uidField;
    private boolean nameField;
    private boolean supported;
    private VariableElement fieldElement;

    /**
     * Creates a field whose other flags have the defaults of {@code @ConnectorAttribute}.
     *
     * @param name       the name of the attribute
     * @param getterName the name the field's getter should have
     * @param required   whether the schema marks the attribute as required
     */
    public FieldMeta(String name, String getterName, boolean required) {
        this.name = name;
        this.getterName = getterName;
        this.required = required;
    }

    /**
     * {@return the name of the attribute, which may differ from the field's name}
     */
    public String getName() {
        return name;
    }

    /**
     * {@return the name the field's getter should have}
     */
    public String getGetterName() {
        return getterName;
    }

    /**
     * {@return the type of the attribute, or {@code null} if the field has no getter} It is the element type for an
     * array (other than {@code byte[]} and {@code char[]}) or collection, the value type for an unwrapped
     * {@code Optional}, and {@code String} for a single enum.
     */
    public TypeName getFieldType() {
        return fieldType;
    }

    /**
     * Sets the type of the attribute.
     *
     * @param fieldType the type, as described in {@link #getFieldType()}
     */
    public void setFieldType(TypeName fieldType) {
        this.fieldType = fieldType;
    }

    /**
     * {@return whether the schema marks the attribute as required}
     */
    public boolean isRequired() {
        return required;
    }

    /**
     * {@return whether the schema marks the attribute as writable on create}
     */
    public boolean isCreatable() {
        return creatable;
    }

    /**
     * Sets whether the schema marks the attribute as writable on create.
     *
     * @param creatable {@code false} if the attribute can't be set on create
     */
    public void setCreatable(boolean creatable) {
        this.creatable = creatable;
    }

    /**
     * {@return whether the schema marks the attribute as writable on update}
     */
    public boolean isUpdateable() {
        return updateable;
    }

    /**
     * Sets whether the schema marks the attribute as writable on update.
     *
     * @param updateable {@code false} if the attribute can't be changed on update
     */
    public void setUpdateable(boolean updateable) {
        this.updateable = updateable;
    }

    /**
     * {@return whether the schema marks the attribute as readable}
     */
    public boolean isReadable() {
        return readable;
    }

    /**
     * Sets whether the schema marks the attribute as readable.
     *
     * @param readable {@code false} if the attribute can't be read
     */
    public void setReadable(boolean readable) {
        this.readable = readable;
    }

    /**
     * {@return whether the schema marks the attribute as returned by default}
     */
    public boolean isReturnedByDefault() {
        return returnedByDefault;
    }

    /**
     * Sets whether the schema marks the attribute as returned by default.
     *
     * @param returnedByDefault {@code false} if the attribute is returned only when it is asked for
     */
    public void setReturnedByDefault(boolean returnedByDefault) {
        this.returnedByDefault = returnedByDefault;
    }

    /**
     * {@return whether the attribute can have more than one value}
     */
    public boolean isMultivalued() {
        return multivalued;
    }

    /**
     * Sets whether the attribute can have more than one value.
     *
     * @param multivalued {@code true} for a collection, and for an array other than {@code byte[]} and {@code char[]}
     */
    public void setMultivalued(boolean multivalued) {
        this.multivalued = multivalued;
    }

    /**
     * {@return the field's getter, empty if the model class has none}
     */
    public Optional<ExecutableElement> getGetter() {
        return Optional.ofNullable(getter);
    }

    /**
     * Sets the field's getter.
     *
     * @param getter the getter, or {@code null} if the model class has none
     */
    public void setGetter(@Nullable ExecutableElement getter) {
        this.getter = getter;
    }

    /**
     * {@return the field in the model's source}
     */
    public VariableElement getFieldElement() {
        return fieldElement;
    }

    /**
     * Sets the field in the model's source.
     *
     * @param fieldElement the field
     */
    public void setFieldElement(VariableElement fieldElement) {
        this.fieldElement = fieldElement;
    }

    /**
     * {@return how to convert the enum value, empty if the attribute isn't a single enum}
     */
    public Optional<EnumMeta> getEnumMeta() {
        return Optional.ofNullable(enumMeta);
    }

    /**
     * Sets how to convert the enum value.
     *
     * @param enumMeta the conversion
     */
    public void setEnumMeta(EnumMeta enumMeta) {
        this.enumMeta = enumMeta;
    }

    /**
     * {@return whether the field is the {@code @UidField}}
     */
    public boolean isUidField() {
        return uidField;
    }

    /**
     * Sets whether the field is the {@code @UidField}.
     *
     * @param uidField {@code true} if the field has the annotation
     */
    public void setUidField(boolean uidField) {
        this.uidField = uidField;
    }

    /**
     * {@return whether the field is the {@code @NameField}}
     */
    public boolean isNameField() {
        return nameField;
    }

    /**
     * Sets whether the field is the {@code @NameField}.
     *
     * @param nameField {@code true} if the field has the annotation
     */
    public void setNameField(boolean nameField) {
        this.nameField = nameField;
    }

    /**
     * Sets whether ConnId supports the type of the attribute.
     *
     * @param supported {@code false} if the type is unsupported, or unknown because the field has no getter
     */
    public void setSupported(boolean supported) {
        this.supported = supported;
    }

    /**
     * Whether the generator emits this attribute: it needs a supported type and a getter to read the value from.
     *
     * @return {@code true} if the attribute is in both generated methods
     */
    public boolean isGenerated() {
        return supported && getter != null;
    }
}
