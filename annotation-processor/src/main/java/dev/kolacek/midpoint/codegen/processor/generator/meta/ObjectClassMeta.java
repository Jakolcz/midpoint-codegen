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

import com.palantir.javapoet.CodeBlock;
import org.identityconnectors.framework.common.objects.ObjectClass;

/**
 * The ConnId object class of a connector model, as the generated code refers to it.
 */
public class ObjectClassMeta {

    /**
     * The object class {@link ObjectClass#ACCOUNT}.
     */
    public static ObjectClassMeta ACCOUNT = new ObjectClassMeta(true, "ACCOUNT");
    /**
     * The object class {@link ObjectClass#GROUP}.
     */
    public static ObjectClassMeta GROUP = new ObjectClassMeta(true, "GROUP");

    private final boolean fromConnId;
    private final String objectClassName;

    /**
     * Constructs an ObjectClassMeta object with the specified object class name and the fromConnId flag set to false.
     *
     * @param objectClassName the name of the object class
     * @see ObjectClassMeta#ACCOUNT
     * @see ObjectClassMeta#GROUP
     */
    public ObjectClassMeta(String objectClassName) {
        this(false, objectClassName);
    }

    /**
     * Constructs an ObjectClassMeta object.
     *
     * @param fromConnId      whether the object class is a constant of {@link ObjectClass}
     * @param objectClassName the name of the constant, such as {@code ACCOUNT}, or of the custom object class
     */
    protected ObjectClassMeta(boolean fromConnId, String objectClassName) {
        this.fromConnId = fromConnId;
        this.objectClassName = objectClassName;
    }

    /**
     * Returns a CodeBlock to be used in the {@link org.identityconnectors.framework.common.objects.ObjectClassInfoBuilder#setType(String)} method.
     *
     * @return a CodeBlock with the name of the object class
     */
    public CodeBlock getObjectClassTypeCodeBlock() {
        CodeBlock.Builder builder = CodeBlock.builder();

        if (fromConnId) {
            builder.add("$T.$L_NAME", ObjectClass.class, objectClassName);
        } else {
            builder.add("$S", objectClassName);
        }

        return builder.build();
    }

    /**
     * Returns a CodeBlock to be used in the {@link org.identityconnectors.framework.common.objects.ConnectorObjectBuilder#setObjectClass(ObjectClass)} method.
     *
     * @return a CodeBlock to set the ObjectClass in the ConnectorObjectBuilder
     */
    public CodeBlock getConnectorObjectBuilderObjectClassCodeBlock() {
        CodeBlock.Builder builder = CodeBlock.builder();

        if (fromConnId) {
            builder.add("$T.$L", ObjectClass.class, objectClassName);
        } else {
            builder.add("new $T($S)", ObjectClass.class, objectClassName);
        }

        return builder.build();
    }
}
