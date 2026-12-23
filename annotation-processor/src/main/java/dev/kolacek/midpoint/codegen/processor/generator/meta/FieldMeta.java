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

    public FieldMeta(String name, String getterName, boolean required) {
        this.name = name;
        this.getterName = getterName;
        this.required = required;
    }

    public String getName() {
        return name;
    }

    public String getGetterName() {
        return getterName;
    }

    public TypeName getFieldType() {
        return fieldType;
    }

    public void setFieldType(TypeName fieldType) {
        this.fieldType = fieldType;
    }

    public boolean isRequired() {
        return required;
    }

    public boolean isCreatable() {
        return creatable;
    }

    public void setCreatable(boolean creatable) {
        this.creatable = creatable;
    }

    public boolean isUpdateable() {
        return updateable;
    }

    public void setUpdateable(boolean updateable) {
        this.updateable = updateable;
    }

    public boolean isReadable() {
        return readable;
    }

    public void setReadable(boolean readable) {
        this.readable = readable;
    }

    public boolean isReturnedByDefault() {
        return returnedByDefault;
    }

    public void setReturnedByDefault(boolean returnedByDefault) {
        this.returnedByDefault = returnedByDefault;
    }

    public boolean isMultivalued() {
        return multivalued;
    }

    public void setMultivalued(boolean multivalued) {
        this.multivalued = multivalued;
    }

    public Optional<ExecutableElement> getGetter() {
        return Optional.ofNullable(getter);
    }

    public void setGetter(@Nullable ExecutableElement getter) {
        this.getter = getter;
    }

    public VariableElement getFieldElement() {
        return fieldElement;
    }

    public void setFieldElement(VariableElement fieldElement) {
        this.fieldElement = fieldElement;
    }

    public Optional<EnumMeta> getEnumMeta() {
        return Optional.ofNullable(enumMeta);
    }

    public void setEnumMeta(EnumMeta enumMeta) {
        this.enumMeta = enumMeta;
    }

    public boolean isUidField() {
        return uidField;
    }

    public void setUidField(boolean uidField) {
        this.uidField = uidField;
    }

    public boolean isNameField() {
        return nameField;
    }

    public void setNameField(boolean nameField) {
        this.nameField = nameField;
    }

    public void setSupported(boolean supported) {
        this.supported = supported;
    }

    /**
     * Whether the generator emits this attribute: it needs a supported type and a getter to read the value from.
     */
    public boolean isGenerated() {
        return supported && getter != null;
    }
}
