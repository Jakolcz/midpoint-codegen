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
import com.palantir.javapoet.TypeName;
import dev.kolacek.midpoint.codegen.annotation.*;
import dev.kolacek.midpoint.codegen.config.AnnotationDefaults;
import dev.kolacek.midpoint.codegen.config.ReportingPolicy;
import dev.kolacek.midpoint.codegen.processor.MessagingService;
import dev.kolacek.midpoint.codegen.processor.generator.exception.InaccessibleElementException;
import dev.kolacek.midpoint.codegen.processor.generator.exception.MissingGetterException;
import dev.kolacek.midpoint.codegen.processor.generator.meta.ClassMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.EnumMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.FieldMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.ObjectClassMeta;
import org.identityconnectors.common.security.GuardedByteArray;
import org.identityconnectors.common.security.GuardedString;
import org.identityconnectors.framework.common.objects.ObjectClass;

import javax.annotation.Nullable;
import javax.lang.model.element.*;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ConnectorModelPreprocessor {

    /**
     * Set of supported basic classes for connector attributes.
     */
    private static final Set<Class<?>> SUPPORTED_BASIC_CLASSES = Set.of(String.class, long.class, Long.class, char.class,
            Character.class, double.class, Double.class, float.class, Float.class, int.class, Integer.class, boolean.class,
            Boolean.class, byte.class, Byte.class, byte[].class, BigDecimal.class, BigInteger.class, GuardedByteArray.class,
            GuardedString.class, /*Map.class,*/ ZonedDateTime.class, Enum.class);
    private static final Set<Class<?>> SUPPORTED_COLLECTION_CLASSES = Set.of(List.class, Set.class);

    private static final Set<String> SUPPORTED_BASIC_CLASSES_FQN = SUPPORTED_BASIC_CLASSES.stream().map(Class::getCanonicalName).collect(Collectors.toSet());
    private static final Set<String> SUPPORTED_COLLECTION_CLASSES_FQN = SUPPORTED_COLLECTION_CLASSES.stream().map(Class::getCanonicalName).collect(Collectors.toSet());

    private static final Set<String> SUPPORTED_ALL_CLASSES_FQN = Stream.concat(SUPPORTED_BASIC_CLASSES_FQN.stream(), SUPPORTED_COLLECTION_CLASSES_FQN.stream()).collect(Collectors.toSet());
    private static final Set<String> PRIMITIVE_OPTIONAL_CLASSES_FQN = Set.of(OptionalInt.class.getCanonicalName(),
            OptionalLong.class.getCanonicalName(), OptionalDouble.class.getCanonicalName());

    private static final Map<String, ObjectClassMeta> OBJECT_CLASS_MAP = Map.of(
            ObjectClass.ACCOUNT_NAME, ObjectClassMeta.ACCOUNT,
            ObjectClass.GROUP_NAME, ObjectClassMeta.GROUP,
            ObjectClass.ALL_NAME, ObjectClassMeta.ALL
    );

    private final Elements elementUtils;
    private final Types typeUtils;
    private final MessagingService messagingService;

    public ConnectorModelPreprocessor(Elements elementUtils, Types typeUtils, MessagingService messagingService) {
        this.elementUtils = elementUtils;
        this.typeUtils = typeUtils;
        this.messagingService = messagingService;
    }

    public ClassMeta prepareClassMeta(TypeElement classElement) {
        // This is the annotation we can be sure is present
        ClassMeta classMeta = fromClassElement(classElement);

        List<FieldMeta> fieldMetas = prepareFieldMetas(classElement);

        validateUidAndNameFields(fieldMetas, classElement);
        validateAccessibility(classMeta, classElement, fieldMetas);
        classMeta.setFields(fieldMetas);

        return classMeta;
    }

    public List<FieldMeta> prepareFieldMetas(TypeElement classElement) {
        ConnectorModel annotation = classElement.getAnnotation(ConnectorModel.class);
        List<FieldMeta> fieldMetas = new LinkedList<>();
        Set<String> attributeNames = new HashSet<>();

        for (Element element : classElement.getEnclosedElements()) {
            // Static fields such as serialVersionUID aren't attributes
            if (element.getKind() != ElementKind.FIELD || element.getModifiers().contains(Modifier.STATIC)) {
                continue;
            }

            if (element.getAnnotation(IgnoreAttribute.class) != null) {
                continue;
            }

            VariableElement fieldElement = (VariableElement) element;
            FieldMeta fieldMeta = prepareFieldMeta(fieldElement, annotation);
            if (!attributeNames.add(fieldMeta.getName())) {
                // ConnId rejects a schema with two attributes of the same name
                messagingService.error(fieldElement, "Attribute name '%s' is already used by another field", fieldMeta.getName());
            }
            fieldMetas.add(fieldMeta);
        }

        return fieldMetas;
    }

    public FieldMeta prepareFieldMeta(VariableElement fieldElement, ConnectorModel annotation) {
        FieldMeta fieldMeta = basicFieldMetaFromAnnotation(fieldElement);
        fieldMeta.setFieldElement(fieldElement);
        ExecutableElement getterElement = findGetter(fieldMeta.getGetterName(), fieldElement);
        ReportingPolicy missingGetterPolicy = annotation.missingGetterPolicy();

        if (getterElement == null) {
            if (missingGetterPolicy == ReportingPolicy.ERROR) {
                throw new MissingGetterException(fieldElement, fieldMeta.getGetterName());
            } else if (missingGetterPolicy == ReportingPolicy.WARNING) {
                // Log a warning
                messagingService.warn(fieldElement, "Missing getter method for field '%s'. Expected getter name: '%s'.", fieldMeta.getName(), fieldMeta.getGetterName());
            }
        } else {
            fieldMeta.setGetter(getterElement);
        }

        handleTypeInfo(fieldMeta, fieldElement, annotation.unsupportedTypePolicy());
        fieldMeta.setUidField(fieldElement.getAnnotation(UidField.class) != null);
        fieldMeta.setNameField(fieldElement.getAnnotation(NameField.class) != null);

        return fieldMeta;
    }


    private void handleTypeInfo(FieldMeta fieldMeta, VariableElement fieldElement, ReportingPolicy unsupportedTypePolicy) {
        ExecutableElement getter = fieldMeta.getGetter().orElse(null);
        // The generator adds what the getter returns, so the getter's type decides. When it differs from the field's,
        // an unsupported type is reported on the getter.
        TypeMirror sourceType = getter != null ? getter.getReturnType() : fieldElement.asType();
        Element typeSource = typeUtils.isSameType(sourceType, fieldElement.asType()) ? fieldElement : getter;
        TypeMirror fieldType = unwrapOptional(sourceType);
        TypeKind fieldTypeKind = fieldType.getKind();
        TypeName typeName;
        boolean multivalued = false;

        if (fieldTypeKind.isPrimitive()) {
            // primitive needs special handling
            typeName = TypeName.get(fieldType);
        } else if (fieldTypeKind == TypeKind.ARRAY && (((ArrayType) fieldType).getComponentType().getKind() == TypeKind.BYTE
                || ((ArrayType) fieldType).getComponentType().getKind() == TypeKind.CHAR)) {
            // ConnId treats byte[] as a single binary value. char[] isn't a ConnId type, and split into a multivalued
            // attribute it would lose order and duplicates, so it stays whole and is reported as unsupported.
            typeName = TypeName.get(fieldType);
        } else if (fieldTypeKind == TypeKind.TYPEVAR) {
            // A type variable has no TypeElement, and no supported type to map to
            typeName = TypeName.get(fieldType);
        } else if (fieldTypeKind == TypeKind.ARRAY) {
            // get the original type
            TypeMirror componentType = ((ArrayType) fieldType).getComponentType();
            multivalued = true;
            typeName = TypeName.get(componentType);
        } else {
            TypeElement typeElement = (TypeElement) typeUtils.asElement(fieldType);
            ElementKind elementKind = typeElement.getKind();
            if (elementKind == ElementKind.ENUM) {
                typeName = TypeName.get(String.class);
                fieldMeta.setEnumMeta(new EnumMeta(AnnotationUtil.getEnumToString(fieldElement.getAnnotation(EnumAttribute.class))));
            } else if (SUPPORTED_COLLECTION_CLASSES_FQN.contains(typeElement.getQualifiedName().toString())) {
                multivalued = true;

                if (fieldType instanceof DeclaredType declaredType) {
                    List<? extends TypeMirror> typeArguments = declaredType.getTypeArguments();
                    if (!typeArguments.isEmpty()) {
                        // Use the first type argument
                        TypeMirror elementType = typeArguments.get(0);
                        typeName = TypeName.get(elementType);
                    } else {
                        // TODO needs better handling, probably conversion to String?
                        typeName = TypeName.get(Object.class);
                    }
                } else {
                    // Fallback
                    typeName = TypeName.get(Object.class);
                }
            } else {
                typeName = TypeName.get(fieldType);
            }
        }

        boolean isSupported = isSupported(typeName);
        if (!isSupported) {
            reportUnsupported(typeName, typeSource, unsupportedTypePolicy);
        }

        fieldMeta.setMultivalued(multivalued);
        fieldMeta.setSupported(isSupported);
        fieldMeta.setFieldType(typeName);
    }

    public static boolean isOptional(TypeMirror type) {
        return type instanceof DeclaredType declaredType
                && ((TypeElement) declaredType.asElement()).getQualifiedName().contentEquals(Optional.class.getCanonicalName());
    }

    /**
     * {@link #isOptional}, or one of {@code OptionalInt}, {@code OptionalLong} and {@code OptionalDouble}, which aren't unwrapped.
     */
    private static boolean isAnyOptional(TypeMirror type) {
        return isOptional(type) || type instanceof DeclaredType declaredType
                && PRIMITIVE_OPTIONAL_CLASSES_FQN.contains(((TypeElement) declaredType.asElement()).getQualifiedName().toString());
    }

    /**
     * Unwraps {@code Optional<T>} to {@code T} when T is a single value of a class or enum type, or {@code byte[]}. Any
     * other type, an {@code Optional} of another array, collection, Optional or type variable included, is returned as it is.
     */
    private TypeMirror unwrapOptional(TypeMirror type) {
        if (!isOptional(type) || ((DeclaredType) type).getTypeArguments().isEmpty()) {
            return type;
        }
        TypeMirror valueType = ((DeclaredType) type).getTypeArguments().get(0);
        boolean byteArray = valueType.getKind() == TypeKind.ARRAY && ((ArrayType) valueType).getComponentType().getKind() == TypeKind.BYTE;
        boolean singleValue = byteArray || valueType.getKind() == TypeKind.DECLARED && !holdsManyValues(valueType) && !isOptional(valueType);
        return singleValue ? valueType : type;
    }

    private boolean isSupported(TypeName typeName) {
        String className = typeName.toString();
        return SUPPORTED_ALL_CLASSES_FQN.contains(className);
    }

    private void reportUnsupported(TypeName typeName, Element element, ReportingPolicy reportingPolicy) {
        if (ReportingPolicy.IGNORE == reportingPolicy) {
            // No action needed
            return;
        }

        if (reportingPolicy == ReportingPolicy.ERROR) {
            messagingService.error(element, "Unsupported type '%s' for connector attribute. Supported types are: %s", typeName, SUPPORTED_ALL_CLASSES_FQN);
        } else if (reportingPolicy == ReportingPolicy.WARNING) {
            messagingService.warn(element, "Unsupported type '%s' for connector attribute. Supported types are: %s", typeName, SUPPORTED_ALL_CLASSES_FQN);
        }
    }

    @Nullable
    private ExecutableElement findGetter(String expectedGetterName, VariableElement fieldElement) {
        // Get the enclosing class and then its elements
        for (Element enclosedElement : fieldElement.getEnclosingElement().getEnclosedElements()) {
            if (enclosedElement.getKind() != ElementKind.METHOD) {
                continue;
            }

            ExecutableElement methodElement = (ExecutableElement) enclosedElement;

            // Check if method name matches and it has no parameters
            if (methodElement.getSimpleName().toString().equals(expectedGetterName) &&
                    methodElement.getParameters().isEmpty()) {
                return methodElement;
            }
        }

        return null;
    }

    private void validateUidAndNameFields(List<FieldMeta> fieldMetas, TypeElement classElement) {
        long uidCount = fieldMetas.stream().filter(FieldMeta::isUidField).count();
        long nameCount = fieldMetas.stream().filter(FieldMeta::isNameField).count();

        if (uidCount != 1) {
            messagingService.error(classElement, "Each connector model must have exactly one field annotated with @UidField, found %d", uidCount);
        }

        if (nameCount != 1) {
            messagingService.error(classElement, "Each connector model must have exactly one field annotated with @NameField, found %d", nameCount);
        }

        for (FieldMeta fieldMeta : fieldMetas) {
            // Arrays (byte[] included) and collections can't be turned into a String uid or name. The getter is
            // checked too, because its return value is what the generator converts.
            boolean manyValues = holdsManyValues(fieldMeta.getFieldElement().asType())
                    || fieldMeta.getGetter().map(getter -> holdsManyValues(getter.getReturnType())).orElse(false);
            if ((fieldMeta.isUidField() || fieldMeta.isNameField()) && manyValues) {
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must hold a single value, not an array or collection");
            }
            boolean optional = isAnyOptional(fieldMeta.getFieldElement().asType())
                    || fieldMeta.getGetter().map(getter -> isAnyOptional(getter.getReturnType())).orElse(false);
            if ((fieldMeta.isUidField() || fieldMeta.isNameField()) && optional) {
                // ConnId needs a uid and a name on every object, so an empty value could only fail at runtime
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must not be Optional, every connector object needs a uid and a name");
            }
        }
    }

    private boolean holdsManyValues(TypeMirror type) {
        TypeMirror iterable = typeUtils.erasure(elementUtils.getTypeElement(Iterable.class.getCanonicalName()).asType());
        return type.getKind() == TypeKind.ARRAY || typeUtils.isAssignable(typeUtils.erasure(type), iterable);
    }

    /**
     * The generated class calls the model class and its getters, so they must be visible from the generated package.
     */
    private void validateAccessibility(ClassMeta classMeta, TypeElement classElement, List<FieldMeta> fieldMetas) {
        boolean samePackage = classMeta.getGeneratedPackageName().equals(classMeta.getPackageName());
        ClassName generatedClass = ClassName.get(classMeta.getGeneratedPackageName(), classMeta.getGeneratedClassName());

        for (Element type = classElement; type instanceof TypeElement; type = type.getEnclosingElement()) {
            if (!isAccessible(type, samePackage)) {
                throw new InaccessibleElementException(type, String.format("Class %s must be public to be used by generated class %s", type.getSimpleName(), generatedClass));
            }
        }

        for (FieldMeta fieldMeta : fieldMetas) {
            ExecutableElement getter = fieldMeta.getGetter().orElse(null);
            if (getter != null && !isAccessible(getter, samePackage)) {
                throw new InaccessibleElementException(getter, String.format("Getter %s must be public to be used by generated class %s", getter.getSimpleName(), generatedClass));
            }
            if (getter == null || fieldMeta.getEnumMeta().isEmpty()) {
                continue;
            }
            // The generated code calls the enum's toString method, and names the enum in the type of an Optional
            TypeElement enumType = (TypeElement) typeUtils.asElement(unwrapOptional(getter.getReturnType()));
            for (Element type = enumType; type instanceof TypeElement; type = type.getEnclosingElement()) {
                if (!isAccessible(type, samePackage)) {
                    throw new InaccessibleElementException(fieldMeta.getFieldElement(), String.format("%s must be public, generated class %s uses it for the enum of field %s", type.getSimpleName(), generatedClass, fieldMeta.getFieldElement().getSimpleName()));
                }
            }
            String toStringMethod = fieldMeta.getEnumMeta().get().getToStringMethod();
            TypeMirror string = elementUtils.getTypeElement(String.class.getCanonicalName()).asType();
            boolean callable = ElementFilter.methodsIn(elementUtils.getAllMembers(enumType)).stream()
                    .anyMatch(method -> method.getSimpleName().contentEquals(toStringMethod) && method.getParameters().isEmpty()
                            && typeUtils.isSameType(method.getReturnType(), string) && isAccessible(method, samePackage));
            if (!callable) {
                throw new InaccessibleElementException(fieldMeta.getFieldElement(), String.format("Enum %s has no accessible method %s() returning String, which generated class %s calls for field %s", enumType.getSimpleName(), toStringMethod, generatedClass, fieldMeta.getFieldElement().getSimpleName()));
            }
        }
    }

    private boolean isAccessible(Element element, boolean samePackage) {
        Set<Modifier> modifiers = element.getModifiers();
        return modifiers.contains(Modifier.PUBLIC) || (samePackage && !modifiers.contains(Modifier.PRIVATE));
    }

    /**
     * Creates a basic FieldMeta from the (possibly missing) ConnectorAttribute annotation.
     * <p>
     * The resulting FieldMeta will have the following properties:
     * <ul>
     *     <li>name: the name of the field, either from the annotation or the field name</li>
     *     <li>getterName: the name of the getter method, either from the annotation or generated from the field name</li>
     *     <li>required: true if the field is annotated with ConnectorAttribute and required is true, false otherwise</li>
     * </ul>
     * </p>
     *
     * @param element the field element to create the FieldMeta from
     * @return a FieldMeta object with the name, getterName, and required properties set
     */
    private FieldMeta basicFieldMetaFromAnnotation(VariableElement element) {
        ConnectorAttribute annotation = element.getAnnotation(ConnectorAttribute.class);

        String fieldName;
        boolean required;
        String getterName;
        if (annotation == null) {
            fieldName = element.getSimpleName().toString();
            required = AnnotationDefaults.ConnectorAttribute.DEFAULT_REQUIRED;
            getterName = getGetterName(element);
        } else {
            fieldName = annotation.value().isBlank() ? element.getSimpleName().toString() : annotation.value();
            required = annotation.required();
            getterName = annotation.getterName().isBlank() ? getGetterName(element) : annotation.getterName();
        }

        return new FieldMeta(fieldName, getterName, required);
    }

    private String getGetterName(VariableElement element) {
        String fieldName = element.getSimpleName().toString();
        String capitalizedFieldName = fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);

        // Check if the field is boolean or not, booleans use "is" prefix
        boolean isBoolean = element.asType().getKind() == TypeKind.BOOLEAN;
        String getterPrefix = isBoolean ? "is" : "get";

        return getterPrefix + capitalizedFieldName;
    }

    private ClassMeta fromClassElement(TypeElement classElement) {
        ConnectorModel annotation = classElement.getAnnotation(ConnectorModel.class);
        ClassMeta classMeta = new ClassMeta();

        classMeta.setClassName(classElement.getSimpleName().toString());
        classMeta.setPackageName(elementUtils.getPackageOf(classElement).getQualifiedName().toString());

        String generatedClassNameSuffix = annotation.suffix().isBlank() ? AnnotationDefaults.ConnectorModel.SUFFIX : annotation.suffix();
        classMeta.setGeneratedClassName(classMeta.getClassName() + generatedClassNameSuffix);

        String generatedPackageName = annotation.packageName().isBlank() ? classMeta.getPackageName() : annotation.packageName();
        classMeta.setGeneratedPackageName(generatedPackageName);
        classMeta.setObjectClassMeta(OBJECT_CLASS_MAP.getOrDefault(annotation.objectClassType(), new ObjectClassMeta(annotation.objectClassType())));

        return classMeta;
    }

}
