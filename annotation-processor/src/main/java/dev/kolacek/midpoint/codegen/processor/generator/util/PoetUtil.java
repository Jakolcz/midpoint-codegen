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

import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.ParameterSpec;
import com.palantir.javapoet.ParameterizedTypeName;
import com.palantir.javapoet.TypeName;
import com.palantir.javapoet.WildcardTypeName;
import dev.kolacek.midpoint.codegen.processor.generator.ConnectorObjectBuilderGenerator;
import dev.kolacek.midpoint.codegen.processor.generator.meta.FieldMeta;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.type.ArrayType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Builds the methods of the generated class, and the statements that add the attributes.
 */
public final class PoetUtil {
    private PoetUtil() {
    }

    /**
     * The getter is called once. Its enum type can be named, the preprocessor checks it is accessible.
     *
     * @param fieldMeta the field to add the attribute of
     * @param getter    the field's getter
     * @return the statements for the generated {@code connectorObjectBuilder} method
     */
    public static CodeBlock addEnumAttributeBlock(FieldMeta fieldMeta, ExecutableElement getter) {
        String value = fieldMeta.getFieldElement().getSimpleName() + "Value";
        return CodeBlock.builder()
                .addStatement("$T $L = $L.$L()", getter.getReturnType(), value, ConnectorObjectBuilderGenerator.PARAM_CONNECTOR_BUILDER, getter.getSimpleName())
                .beginControlFlow("if ($L != null)", value)
                .add(addEnumString(fieldMeta, CodeBlock.of("$L", value)))
                .endControlFlow()
                .build();
    }

    /**
     * Adds the String of a non-null enum value. The {@code @EnumAttribute} method may return null, which adds no
     * attribute, like in {@link #addAttributeBlock}.
     */
    private static CodeBlock addEnumString(FieldMeta fieldMeta, CodeBlock enumValue) {
        String string = fieldMeta.getFieldElement().getSimpleName() + "String";
        return CodeBlock.builder()
                .addStatement("$T $L = $L.$L()", String.class, string, enumValue, fieldMeta.getEnumMeta().get().getToStringMethod())
                .beginControlFlow("if ($L != null)", string)
                .addStatement("$L.addAttribute($S, $L)", ConnectorObjectBuilderGenerator.BUILDER_NAME, fieldMeta.getName(), string)
                .endControlFlow()
                .build();
    }

    /**
     * A null value adds no attribute, like an empty Optional: ConnId would store it as {@code [null]}, which it
     * rejects for attributes such as {@code __PASSWORD__}. A primitive can't be null, so it is added as it is.
     *
     * @param fieldMeta the field to add the attribute of
     * @param getter    the field's getter
     * @return the statements for the generated {@code connectorObjectBuilder} method
     */
    public static CodeBlock addAttributeBlock(FieldMeta fieldMeta, ExecutableElement getter) {
        if (getter.getReturnType().getKind().isPrimitive()) {
            return CodeBlock.builder()
                    .addStatement("$L.addAttribute($S, $L.$L())",
                            ConnectorObjectBuilderGenerator.BUILDER_NAME,
                            fieldMeta.getName(),
                            ConnectorObjectBuilderGenerator.PARAM_CONNECTOR_BUILDER,
                            getter.getSimpleName())
                    .build();
        }
        String value = fieldMeta.getFieldElement().getSimpleName() + "Value";
        // Not the getter's type, which may not be accessible from the generated package (a private collection class,
        // say). Collection<?> and Object pick the same addAttribute overloads as the getter's type did.
        TypeName localType = fieldMeta.isMultivalued()
                ? ParameterizedTypeName.get(ClassName.get(Collection.class), WildcardTypeName.subtypeOf(Object.class))
                : ClassName.get(Object.class);
        return CodeBlock.builder()
                .addStatement("$T $L = $L.$L()", localType, value, ConnectorObjectBuilderGenerator.PARAM_CONNECTOR_BUILDER, getter.getSimpleName())
                .beginControlFlow("if ($L != null)", value)
                .addStatement("$L.addAttribute($S, $L)", ConnectorObjectBuilderGenerator.BUILDER_NAME, fieldMeta.getName(), value)
                .endControlFlow()
                .build();
    }

    /**
     * The getter is called once, and the attribute is added only when its Optional is non-null and present. An enum
     * value is converted like in {@link #addEnumAttributeBlock}.
     *
     * @param fieldMeta the field to add the attribute of
     * @param getter    the field's getter
     * @return the statements for the generated {@code connectorObjectBuilder} method
     */
    public static CodeBlock addOptionalAttributeBlock(FieldMeta fieldMeta, ExecutableElement getter) {
        String optional = fieldMeta.getFieldElement().getSimpleName() + "Optional";
        CodeBlock value = CodeBlock.of("$L.get()", optional);
        CodeBlock addValue = fieldMeta.getEnumMeta().isPresent()
                ? addEnumString(fieldMeta, value)
                : CodeBlock.builder().addStatement("$L.addAttribute($S, $L)", ConnectorObjectBuilderGenerator.BUILDER_NAME, fieldMeta.getName(), value).build();
        return CodeBlock.builder()
                .addStatement("$T $L = $L.$L()", getter.getReturnType(), optional, ConnectorObjectBuilderGenerator.PARAM_CONNECTOR_BUILDER, getter.getSimpleName())
                .beginControlFlow("if ($L != null && $L.isPresent())", optional, optional)
                .add(addValue)
                .endControlFlow()
                .build();
    }

    /**
     * Passing an array to {@code addAttribute(String, Object...)} breaks for primitive arrays (one value of type int[])
     * and makes javac warn for object arrays, so the elements are copied into a list, which also boxes them. A null
     * array adds no attribute, like a null value in {@link #addAttributeBlock}.
     *
     * @param fieldMeta the field to add the attribute of
     * @param getter    the field's getter
     * @return the statements for the generated {@code connectorObjectBuilder} method
     */
    public static CodeBlock addArrayAttributeBlock(FieldMeta fieldMeta, ExecutableElement getter) {
        String fieldName = fieldMeta.getFieldElement().getSimpleName().toString();
        String array = fieldName + "Array";
        String values = fieldName + "Values";
        return CodeBlock.builder()
                // The getter is called once, and the loop uses its element type, which may differ from the field's
                .addStatement("$T $L = $L.$L()", getter.getReturnType(), array, ConnectorObjectBuilderGenerator.PARAM_CONNECTOR_BUILDER, getter.getSimpleName())
                .beginControlFlow("if ($L != null)", array)
                .addStatement("$T<$T> $L = new $T<>()", List.class, Object.class, values, ArrayList.class)
                .beginControlFlow("for ($T value : $L)", ((ArrayType) getter.getReturnType()).getComponentType(), array)
                .addStatement("$L.add(value)", values)
                .endControlFlow()
                .addStatement("$L.addAttribute($S, $L)", ConnectorObjectBuilderGenerator.BUILDER_NAME, fieldMeta.getName(), values)
                .endControlFlow()
                .build();
    }

    /**
     * Creates a public static method without parameters.
     *
     * @param name       the name of the method
     * @param returnType the return type
     * @param codeBlock  the body
     * @return the method
     */
    public static MethodSpec createMethod(String name, ClassName returnType, CodeBlock codeBlock) {
        return createMethod(name, returnType, codeBlock, null);
    }

    /**
     * Creates a public static method with at most one parameter.
     *
     * @param name       the name of the method
     * @param returnType the return type
     * @param codeBlock  the body
     * @param parameter  the parameter, or {@code null} for none
     * @return the method
     */
    public static MethodSpec createMethod(String name, ClassName returnType, CodeBlock codeBlock, ParameterSpec parameter) {
        MethodSpec.Builder builder = MethodSpec.methodBuilder(name)
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
                .returns(returnType)
                .addCode(codeBlock);
        if (parameter != null) {
            builder.addParameter(parameter);
        }
        return builder.build();
    }
}