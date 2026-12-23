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

package dev.kolacek.midpoint.codegen.processor.generator;

import com.palantir.javapoet.*;
import dev.kolacek.midpoint.codegen.processor.MessagingService;
import dev.kolacek.midpoint.codegen.processor.generator.exception.MissingIdentifierFieldException;
import dev.kolacek.midpoint.codegen.processor.generator.meta.ClassMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.FieldMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.ObjectClassMeta;
import dev.kolacek.midpoint.codegen.processor.generator.util.ConnectorModelPreprocessor;
import dev.kolacek.midpoint.codegen.processor.generator.util.PoetUtil;

import javax.annotation.processing.Filer;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Writes the generated class of a connector model, with its {@code objectClassInfoBuilder} and
 * {@code connectorObjectBuilder} methods.
 */
public class ConnectorObjectBuilderGenerator {

    /**
     * Name of the generated {@code connectorObjectBuilder} method's parameter, which is the model object.
     */
    public static final String PARAM_CONNECTOR_BUILDER = "data";
    /**
     * Name of the local variable that holds the builder in both generated methods.
     */
    public static final String BUILDER_NAME = "builder";

    private final Elements elementUtils;
    private final Filer filer;
    private final MessagingService messagingService;
    private final Types typeUtils;


    /**
     * Creates a generator that can be used for any number of models.
     *
     * @param elementUtils     the element utilities of the processing environment
     * @param messagingService where to report the problems in the models
     * @param typeUtils        the type utilities of the processing environment
     * @param filer            where to write the generated classes
     */
    public ConnectorObjectBuilderGenerator(Elements elementUtils, MessagingService messagingService, Types typeUtils, Filer filer) {
        this.elementUtils = elementUtils;
        this.messagingService = messagingService;
        this.typeUtils = typeUtils;
        this.filer = filer;
    }

    /**
     * Generates the class of one connector model.
     *
     * @param classElement the class annotated with {@code @ConnectorModel}
     * @throws IOException if the generated class can't be written
     * @throws MissingIdentifierFieldException if the uid or name field or its getter is missing, which is already reported
     * @throws dev.kolacek.midpoint.codegen.processor.generator.exception.InaccessibleElementException
     *         if the generated class couldn't access something it calls, which is not reported yet
     */
    public void generate(TypeElement classElement) throws IOException {
        ConnectorModelPreprocessor preprocessor = new ConnectorModelPreprocessor(elementUtils, typeUtils, messagingService);
        ClassMeta classMeta = preprocessor.prepareClassMeta(classElement);
        ObjectClassMeta objectClassMeta = classMeta.getObjectClassMeta();

        ClassName generatedClass = ClassName.get(classMeta.getGeneratedPackageName(), classMeta.getGeneratedClassName());
        ClassName definingClass = ClassName.get(classElement);

        // Import necessary classes from MidPoint/ConnId
        ClassName objectClassInfoBuilderClass = ClassName.get("org.identityconnectors.framework.common.objects", "ObjectClassInfoBuilder");
        ClassName attributeInfoBuilderClass = ClassName.get("org.identityconnectors.framework.common.objects", "AttributeInfoBuilder");
        ClassName connectorObjectBuilderClass = ClassName.get("org.identityconnectors.framework.common.objects", "ConnectorObjectBuilder");

        // Create the builder class
        TypeSpec.Builder classBuilder = TypeSpec.classBuilder(generatedClass)
                .addModifiers(Modifier.PUBLIC);

        CodeBlock.Builder objectClassInfoBuilderMethod = CodeBlock.builder()
                .addStatement("$T $L = new $T()", objectClassInfoBuilderClass, BUILDER_NAME, objectClassInfoBuilderClass)
                .addStatement("$L.setType($L)", BUILDER_NAME, objectClassMeta.getObjectClassTypeCodeBlock());

        CodeBlock.Builder connectorObjectBuilderMethod = CodeBlock.builder()
                .addStatement("$T $L = new $T()", connectorObjectBuilderClass, BUILDER_NAME, connectorObjectBuilderClass)
                .addStatement("$L.setObjectClass($L)", BUILDER_NAME, objectClassMeta.getConnectorObjectBuilderObjectClassCodeBlock())
                .beginControlFlow("if ($L == null)", PARAM_CONNECTOR_BUILDER)
                .addStatement("return $L", BUILDER_NAME)
                .endControlFlow();

        connectorObjectBuilderMethod.addStatement("$L.setUid($L).setName($L)",
                BUILDER_NAME,
                identifierValue(findUidField(classMeta)),
                identifierValue(findNameField(classMeta)));

        for (FieldMeta fieldMeta : classMeta.getFields()) {
            Optional<ExecutableElement> getter = fieldMeta.getGetter();
            if (!fieldMeta.isGenerated()) {
                // Skip unsupported fields and fields without a getter, which would never get a value.
                // Error handling based on unsupportedTypePolicy and missingGetterPolicy is done in the preprocessor.
                continue;
            }
            objectClassInfoBuilderMethod.addStatement("builder.addAttributeInfo(new $T().setName($S).setRequired($L).setType($T.class).setMultiValued($L)$L.build())",
                    attributeInfoBuilderClass,
                    fieldMeta.getName(),
                    fieldMeta.isRequired(),
                    fieldMeta.getFieldType(),
                    fieldMeta.isMultivalued(),
                    falseFlags(fieldMeta));

            if (ConnectorModelPreprocessor.isOptional(getter.get().getReturnType())) {
                connectorObjectBuilderMethod.add(PoetUtil.addOptionalAttributeBlock(fieldMeta, getter.get()));
            } else if (fieldMeta.getEnumMeta().isPresent()) {
                connectorObjectBuilderMethod.add(PoetUtil.addEnumAttributeBlock(fieldMeta, getter.get()));
            } else if (fieldMeta.isMultivalued() && getter.get().getReturnType().getKind() == TypeKind.ARRAY) {
                connectorObjectBuilderMethod.add(PoetUtil.addArrayAttributeBlock(fieldMeta, getter.get()));
            } else {
                connectorObjectBuilderMethod.add(PoetUtil.addAttributeBlock(fieldMeta, getter.get()));
            }
        }

        objectClassInfoBuilderMethod.addStatement("return $L", BUILDER_NAME);
        connectorObjectBuilderMethod.addStatement("return $L", BUILDER_NAME);

        MethodSpec objectClassInfoMethod = PoetUtil.createMethod("objectClassInfoBuilder", objectClassInfoBuilderClass, objectClassInfoBuilderMethod.build());
        MethodSpec connectorObjectMethod = PoetUtil.createMethod("connectorObjectBuilder", connectorObjectBuilderClass, connectorObjectBuilderMethod.build(), ParameterSpec.builder(definingClass, PARAM_CONNECTOR_BUILDER).build());

        classBuilder.addMethod(objectClassInfoMethod);
        classBuilder.addMethod(connectorObjectMethod);

        TypeSpec generatedType = classBuilder.build();
        // Create a JavaFile with the package and TypeSpec
        JavaFile javaFile = JavaFile.builder(classMeta.getGeneratedPackageName(), generatedType)
                .skipJavaLangImports(true)
                .indent("    ") // 4 space indentation
                .build();

        javaFile.writeTo(filer);
    }

    /**
     * The setters of the flags that are false. ConnId's default is true, so the others don't need one.
     */
    private CodeBlock falseFlags(FieldMeta fieldMeta) {
        CodeBlock.Builder setters = CodeBlock.builder();
        if (!fieldMeta.isCreatable()) {
            setters.add(".setCreateable(false)");
        }
        if (!fieldMeta.isUpdateable()) {
            setters.add(".setUpdateable(false)");
        }
        if (!fieldMeta.isReadable()) {
            setters.add(".setReadable(false)");
        }
        if (!fieldMeta.isReturnedByDefault()) {
            setters.add(".setReturnedByDefault(false)");
        }
        return setters.build();
    }

    private FieldMeta findUidField(ClassMeta classMeta) {
        return findIdentifierField(classMeta, FieldMeta::isUidField, "Uid");
    }

    private FieldMeta findNameField(ClassMeta classMeta) {
        return findIdentifierField(classMeta, FieldMeta::isNameField, "Name");
    }

    private FieldMeta findIdentifierField(ClassMeta classMeta, Predicate<FieldMeta> filter, String fieldName) {
        return classMeta.getFields().stream()
                .filter(filter.and(field -> field.getGetter().isPresent()))
                .findFirst()
                .orElseThrow(() -> new MissingIdentifierFieldException(fieldName));
    }

    /**
     * The generated code passes a String to setUid/setName, converting other getter types: an enum with its
     * {@code @EnumAttribute} method, anything else with {@code String.valueOf} or {@code toString}. A getter returning a
     * ConnId Uid or Name is a compile error reported by the preprocessor; to set a Uid with a revision, the connector
     * calls setUid on the returned builder.
     */
    private CodeBlock identifierValue(FieldMeta field) {
        ExecutableElement getter = field.getGetter().orElseThrow();
        CodeBlock call = CodeBlock.of("$L.$L()", PARAM_CONNECTOR_BUILDER, getter.getSimpleName());
        if (field.getEnumMeta().isPresent()) {
            // Same conversion as the enum attribute value in PoetUtil.addEnumAttributeBlock
            return CodeBlock.of("$L == null ? null : $L.$L()", call, call, field.getEnumMeta().get().getToStringMethod());
        }
        TypeName type = TypeName.get(getter.getReturnType());
        if (type.equals(ClassName.get(String.class))) {
            return call;
        }
        if (type.isPrimitive()) {
            return CodeBlock.of("$T.valueOf($L)", String.class, call);
        }
        // Objects.toString keeps null as null, String.valueOf would turn it into "null"
        return CodeBlock.of("$T.toString($L, null)", Objects.class, call);
    }
}