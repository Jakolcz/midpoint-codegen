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

import java.util.List;

/**
 * A connector model: the names of the model class and the generated class, the object class and the fields.
 */
public class ClassMeta {

    private String className;
    private String packageName;
    private String generatedClassName;
    private String generatedPackageName;
    private ObjectClassMeta objectClassMeta;
    private List<FieldMeta> fields;

    /**
     * {@return the simple name of the model class}
     */
    public String getClassName() {
        return className;
    }

    /**
     * Sets the simple name of the model class.
     *
     * @param className the simple name
     */
    public void setClassName(String className) {
        this.className = className;
    }

    /**
     * {@return the package of the model class}
     */
    public String getPackageName() {
        return packageName;
    }

    /**
     * Sets the package of the model class.
     *
     * @param packageName the package name
     */
    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    /**
     * {@return the simple name of the generated class}
     */
    public String getGeneratedClassName() {
        return generatedClassName;
    }

    /**
     * Sets the simple name of the generated class.
     *
     * @param generatedClassName the simple name
     */
    public void setGeneratedClassName(String generatedClassName) {
        this.generatedClassName = generatedClassName;
    }

    /**
     * {@return the package of the generated class}
     */
    public String getGeneratedPackageName() {
        return generatedPackageName;
    }

    /**
     * Sets the package of the generated class.
     *
     * @param generatedPackageName the package name
     */
    public void setGeneratedPackageName(String generatedPackageName) {
        this.generatedPackageName = generatedPackageName;
    }

    /**
     * {@return the ConnId object class of the model}
     */
    public ObjectClassMeta getObjectClassMeta() {
        return objectClassMeta;
    }

    /**
     * Sets the ConnId object class of the model.
     *
     * @param objectClassMeta the object class
     */
    public void setObjectClassMeta(ObjectClassMeta objectClassMeta) {
        this.objectClassMeta = objectClassMeta;
    }

    /**
     * {@return the fields declared in the model, including those that {@linkplain FieldMeta#isGenerated() give no attribute},
     * but not the static and {@code @IgnoreAttribute} ones}
     */
    public List<FieldMeta> getFields() {
        return fields;
    }

    /**
     * Sets the fields of the model.
     *
     * @param fields the fields
     */
    public void setFields(List<FieldMeta> fields) {
        this.fields = fields;
    }
}
