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
import dev.kolacek.midpoint.codegen.processor.generator.meta.ClassMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.EnumMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.FieldMeta;
import dev.kolacek.midpoint.codegen.processor.generator.meta.ObjectClassMeta;
import org.identityconnectors.common.security.GuardedByteArray;
import org.identityconnectors.common.security.GuardedString;
import org.identityconnectors.framework.common.objects.Attribute;
import org.identityconnectors.framework.common.objects.Name;
import org.identityconnectors.framework.common.objects.ObjectClass;
import org.identityconnectors.framework.common.objects.OperationalAttributes;
import org.identityconnectors.framework.common.objects.Uid;

import javax.annotation.Nullable;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.lang.annotation.IncompleteAnnotationException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Validates a class annotated with {@link ConnectorModel}, reports its problems and turns it into the {@link ClassMeta}
 * that the generator works with.
 */
public class ConnectorModelPreprocessor {

    /**
     * Set of supported basic classes for connector attributes.
     */
    private static final Set<Class<?>> SUPPORTED_BASIC_CLASSES = Set.of(String.class, long.class, Long.class, char.class,
            Character.class, double.class, Double.class, float.class, Float.class, int.class, Integer.class, boolean.class,
            Boolean.class, byte.class, Byte.class, byte[].class, BigDecimal.class, BigInteger.class, GuardedByteArray.class,
            GuardedString.class, /*Map.class,*/ ZonedDateTime.class);

    // Sorted, so the unsupported-type message lists them in a stable order
    private static final Set<String> SUPPORTED_BASIC_CLASSES_FQN = SUPPORTED_BASIC_CLASSES.stream().map(Class::getCanonicalName).collect(Collectors.toCollection(TreeSet::new));

    private static final Set<String> PRIMITIVE_OPTIONAL_CLASSES_FQN = Set.of(OptionalInt.class.getCanonicalName(),
            OptionalLong.class.getCanonicalName(), OptionalDouble.class.getCanonicalName());

    private static final Map<String, ObjectClassMeta> OBJECT_CLASS_MAP = Map.of(
            ObjectClass.ACCOUNT_NAME, ObjectClassMeta.ACCOUNT,
            ObjectClass.GROUP_NAME, ObjectClassMeta.GROUP
    );

    private final Elements elementUtils;
    private final Types typeUtils;
    private final MessagingService messagingService;

    /**
     * Creates a preprocessor that can be used for any number of models.
     *
     * @param elementUtils     the element utilities of the processing environment
     * @param typeUtils        the type utilities of the processing environment
     * @param messagingService where to report the problems in the models
     */
    public ConnectorModelPreprocessor(Elements elementUtils, Types typeUtils, MessagingService messagingService) {
        this.elementUtils = elementUtils;
        this.typeUtils = typeUtils;
        this.messagingService = messagingService;
    }

    /**
     * Validates a connector model and prepares its names, object class and fields.
     *
     * @param classElement the class annotated with {@link ConnectorModel}
     * @return the model, even if errors were reported
     * @throws InaccessibleElementException if the generated class couldn't access something it calls, which is not reported yet
     */
    public ClassMeta prepareClassMeta(TypeElement classElement) {
        // This is the annotation we can be sure is present
        ClassMeta classMeta = fromClassElement(classElement);
        warnAboutInheritedFields(classElement);

        List<FieldMeta> fieldMetas = prepareFieldMetas(classElement);

        validateUidAndNameFields(fieldMetas, classElement);
        validateAccessibility(classMeta, classElement, fieldMetas);
        classMeta.setFields(fieldMetas);

        return classMeta;
    }

    /**
     * Only the fields declared in the model class become attributes, so without a warning the inherited ones would be
     * missing unnoticed. {@code @IgnoreAttribute} on an inherited field silences it.
     */
    private void warnAboutInheritedFields(TypeElement classElement) {
        TypeMirror superclass = classElement.getSuperclass();
        while (typeUtils.asElement(superclass) instanceof TypeElement superclassElement) {
            String fields = ElementFilter.fieldsIn(superclassElement.getEnclosedElements()).stream()
                    .filter(field -> !field.getModifiers().contains(Modifier.STATIC) && field.getAnnotation(IgnoreAttribute.class) == null)
                    .map(field -> field.getSimpleName().toString())
                    .collect(Collectors.joining(", "));
            if (!fields.isEmpty()) {
                messagingService.warn(classElement, "Fields inherited from %s are left out: %s", superclassElement.getSimpleName(), fields);
            }
            superclass = superclassElement.getSuperclass();
        }
    }

    /**
     * Prepares the fields declared in the class, except the static and {@link IgnoreAttribute} ones, and reports attributes
     * that ConnId would reject because of their name or flags.
     *
     * @param classElement the class annotated with {@link ConnectorModel}
     * @return the fields, including those that {@linkplain FieldMeta#isGenerated() give no attribute}
     */
    public List<FieldMeta> prepareFieldMetas(TypeElement classElement) {
        ConnectorModel annotation = classElement.getAnnotation(ConnectorModel.class);
        List<FieldMeta> fieldMetas = new LinkedList<>();
        // A ConnectorObject keeps only one of two attribute names that differ in case, so they collide too
        Map<String, VariableElement> attributeFields = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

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
            if (fieldMeta.isGenerated()) {
                VariableElement other = attributeFields.putIfAbsent(fieldMeta.getName(), fieldElement);
                if (other != null) {
                    // ConnId rejects a schema with two attributes of the same name
                    messagingService.error(fieldElement, "Attribute name '%s' is already used by field %s", fieldMeta.getName(), other.getSimpleName());
                }
                if (misusesConnIdName(fieldMeta)) {
                    messagingService.error(fieldElement, "Attribute name '%s' is ConnId's uid or name, only a String @UidField may be named exactly %s and a String @NameField exactly %s",
                            fieldMeta.getName(), Uid.NAME, Name.NAME);
                }
                if (misusesPasswordName(fieldMeta)) {
                    messagingService.error(fieldElement, "Attribute '%s' must be a single GuardedString", fieldMeta.getName());
                }
                if (!fieldMeta.isReadable() && fieldMeta.isReturnedByDefault()) {
                    // AttributeInfo's constructor throws for this combination
                    messagingService.error(fieldElement, "Attribute '%s' has readable = false, so it must also have returnedByDefault = false", fieldMeta.getName());
                }
            }
            fieldMetas.add(fieldMeta);
        }

        return fieldMetas;
    }

    /**
     * ConnId reads an attribute named {@code __UID__} or {@code __NAME__}, in any case, as the object's uid or name,
     * and accepts only a String value for it. It builds a Uid or Name only from the exact name, so reading the uid of an
     * object with a {@code __uid__} attribute throws.
     */
    private boolean misusesConnIdName(FieldMeta fieldMeta) {
        boolean uid = Uid.NAME.equalsIgnoreCase(fieldMeta.getName());
        if (!uid && !Name.NAME.equalsIgnoreCase(fieldMeta.getName())) {
            return false;
        }
        boolean identifierField = uid ? fieldMeta.isUidField() : fieldMeta.isNameField();
        return !identifierField || !(uid ? Uid.NAME : Name.NAME).equals(fieldMeta.getName())
                || !TypeName.get(String.class).equals(fieldMeta.getFieldType());
    }

    /**
     * ConnId accepts only a single GuardedString as a password. It checks that only for the exact names, but looks the
     * password up ignoring case, so reading a String {@code __password__} throws.
     */
    private boolean misusesPasswordName(FieldMeta fieldMeta) {
        return (OperationalAttributes.PASSWORD_NAME.equalsIgnoreCase(fieldMeta.getName()) || OperationalAttributes.CURRENT_PASSWORD_NAME.equalsIgnoreCase(fieldMeta.getName()))
                && (fieldMeta.isMultivalued() || !TypeName.get(GuardedString.class).equals(fieldMeta.getFieldType()));
    }

    /**
     * Prepares one field: finds its getter, whose return type gives the type of the attribute. A missing getter and an
     * unsupported type are reported according to the policies of the model, except for {@link UidField} and
     * {@link NameField}, whose missing getter is always an error and whose unsupported type isn't reported unless
     * {@link ConnectorAttribute} is present.
     *
     * @param fieldElement the field
     * @param annotation   the annotation of the model class
     * @return the field, even if it {@linkplain FieldMeta#isGenerated() gives no attribute}
     */
    public FieldMeta prepareFieldMeta(VariableElement fieldElement, ConnectorModel annotation) {
        FieldMeta fieldMeta = basicFieldMetaFromAnnotation(fieldElement);
        fieldMeta.setFieldElement(fieldElement);
        fieldMeta.setUidField(fieldElement.getAnnotation(UidField.class) != null);
        fieldMeta.setNameField(fieldElement.getAnnotation(NameField.class) != null);
        ExecutableElement getterElement = findGetter(fieldMeta.getGetterName(), fieldElement);
        ReportingPolicy missingGetterPolicy = annotation.missingGetterPolicy();

        if (getterElement == null) {
            String message = "Missing getter method for field '%s'. Expected getter name: '%s'.";
            // Every object needs a uid and a name, so their getters are required whatever the policy
            if (missingGetterPolicy == ReportingPolicy.ERROR || fieldMeta.isUidField() || fieldMeta.isNameField()) {
                messagingService.error(fieldElement, message, fieldElement.getSimpleName(), fieldMeta.getGetterName());
            } else if (missingGetterPolicy == ReportingPolicy.WARNING) {
                messagingService.warn(fieldElement, message, fieldElement.getSimpleName(), fieldMeta.getGetterName());
            }
        } else {
            fieldMeta.setGetter(getterElement);
        }

        handleTypeInfo(fieldMeta, fieldElement, annotation.unsupportedTypePolicy());

        return fieldMeta;
    }


    private void handleTypeInfo(FieldMeta fieldMeta, VariableElement fieldElement, ReportingPolicy unsupportedTypePolicy) {
        ExecutableElement getter = fieldMeta.getGetter().orElse(null);
        if (getter == null) {
            // The generator leaves out a field without a getter, so its type doesn't matter
            fieldMeta.setSupported(false);
            return;
        }
        // The generator adds what the getter returns, so the getter's type decides. When it differs from the field's,
        // an unsupported type is reported on the getter.
        TypeMirror sourceType = getter.getReturnType();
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
            } else if (fieldTypeKind == TypeKind.DECLARED && typeUtils.isAssignable(typeUtils.erasure(fieldType), erasureOf(Collection.class))) {
                // Any Collection, which the generator passes to ConnId's addAttribute(String, Collection<?>)
                multivalued = true;
                typeName = TypeName.get(collectionElementType((DeclaredType) fieldType));
            } else {
                typeName = TypeName.get(fieldType);
            }
        }

        if (fieldElement.getAnnotation(EnumAttribute.class) != null && fieldMeta.getEnumMeta().isEmpty()) {
            messagingService.warn(fieldElement, "@EnumAttribute is ignored, getter %s() doesn't return an enum", getter.getSimpleName());
        }

        boolean isSupported = isSupported(typeName);
        // A @UidField or @NameField of another type, such as UUID, still is the uid or name through its String form,
        // it is only left out as a regular attribute, unless @ConnectorAttribute asks for one
        boolean identifierOnly = (fieldMeta.isUidField() || fieldMeta.isNameField()) && fieldElement.getAnnotation(ConnectorAttribute.class) == null;
        if (!isSupported && !identifierOnly) {
            reportUnsupported(typeName, typeSource, unsupportedTypePolicy);
        }

        fieldMeta.setMultivalued(multivalued);
        fieldMeta.setSupported(isSupported);
        fieldMeta.setFieldType(typeName);
    }

    /**
     * Returns whether a type is {@link Optional}. {@code OptionalInt}, {@code OptionalLong} and {@code OptionalDouble} are not.
     *
     * @param type the type to check
     * @return {@code true} for an {@code Optional} of anything, or a raw one
     */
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
        return SUPPORTED_BASIC_CLASSES_FQN.contains(className);
    }

    private void reportUnsupported(TypeName typeName, Element element, ReportingPolicy reportingPolicy) {
        if (ReportingPolicy.IGNORE == reportingPolicy) {
            // No action needed
            return;
        }

        String message = "Unsupported type '%s' for connector attribute. Supported types are %s, single enums (as String), "
                + "and arrays (except char[]) or collections of the listed types";
        if (reportingPolicy == ReportingPolicy.ERROR) {
            messagingService.error(element, message, typeName, SUPPORTED_BASIC_CLASSES_FQN);
        } else if (reportingPolicy == ReportingPolicy.WARNING) {
            messagingService.warn(element, message, typeName, SUPPORTED_BASIC_CLASSES_FQN);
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

            // A getter has the expected name, takes no parameters and returns a value
            if (methodElement.getSimpleName().toString().equals(expectedGetterName) &&
                    methodElement.getParameters().isEmpty() && methodElement.getReturnType().getKind() != TypeKind.VOID) {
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
            if (!fieldMeta.isUidField() && !fieldMeta.isNameField()) {
                continue;
            }
            // The generator converts what the getter returns, so its type decides, like for any attribute
            TypeMirror type = fieldMeta.getGetter().map(ExecutableElement::getReturnType).orElse(fieldMeta.getFieldElement().asType());
            // Arrays (byte[] included) and collections can't be turned into a String uid or name
            if (holdsManyValues(type)) {
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must hold a single value, not an array or collection");
            } else if (isAnyOptional(type)) {
                // ConnId needs a uid and a name on every object, so an empty value could only fail at runtime
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must not be Optional, every connector object needs a uid and a name");
            } else if (isConnIdAttribute(type)) {
                // The generator passes a String to setUid/setName; a Uid or Name would be printed by its toString
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must return the value, not a ConnId Attribute such as Uid or Name, for example its String value");
            } else if (typeUtils.asElement(typeUtils.erasure(type)) instanceof TypeElement typeElement && typeElement.getKind() == ElementKind.RECORD) {
                // The generated toString gives "UserId[value=abc]". The compiler doesn't tell it from a hand-written one,
                // so every record is rejected.
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must not be a record, whose toString() includes its name, return the record's value from getter %s() instead", fieldMeta.getGetterName());
            } else if (!hasOwnToString(type)) {
                // Object.toString would give a different uid or name for each instance
                messagingService.error(fieldMeta.getFieldElement(), "@UidField and @NameField must return a value with its own toString(), %s has none", typeUtils.erasure(type));
            }
        }
    }

    private boolean holdsManyValues(TypeMirror type) {
        return type.getKind() == TypeKind.ARRAY || typeUtils.isAssignable(typeUtils.erasure(type), erasureOf(Iterable.class));
    }

    private boolean isConnIdAttribute(TypeMirror type) {
        // Null when ConnId isn't on the compile classpath, where the generated code can't compile anyway
        TypeElement attribute = elementUtils.getTypeElement(Attribute.class.getCanonicalName());
        return attribute != null && typeUtils.isAssignable(typeUtils.erasure(type), typeUtils.erasure(attribute.asType()));
    }

    /**
     * Whether the type's {@code toString()} is its own rather than Object's identity hash, so that it can stand for a
     * uid or name. A type variable counts as its bound.
     */
    private boolean hasOwnToString(TypeMirror type) {
        if (type.getKind().isPrimitive()) {
            return true;
        }
        return typeUtils.asElement(typeUtils.erasure(type)) instanceof TypeElement typeElement
                && ElementFilter.methodsIn(elementUtils.getAllMembers(typeElement)).stream()
                .anyMatch(method -> method.getSimpleName().contentEquals("toString") && method.getParameters().isEmpty()
                        && !((TypeElement) method.getEnclosingElement()).getQualifiedName().contentEquals(Object.class.getCanonicalName()));
    }

    private TypeMirror erasureOf(Class<?> type) {
        return typeUtils.erasure(elementUtils.getTypeElement(type.getCanonicalName()).asType());
    }

    /**
     * The element type of a collection, read from its {@code iterator()}, so that a subtype such as
     * {@code ArrayList<String>} resolves too. A raw collection gives {@code Object}, which is unsupported.
     */
    private TypeMirror collectionElementType(DeclaredType collection) {
        ExecutableElement iterator = ElementFilter.methodsIn(elementUtils.getTypeElement(Iterable.class.getCanonicalName()).getEnclosedElements()).stream()
                .filter(method -> method.getSimpleName().contentEquals("iterator"))
                .findFirst()
                .orElseThrow();
        DeclaredType iteratorType = (DeclaredType) ((ExecutableType) typeUtils.asMemberOf(collection, iterator)).getReturnType();
        return iteratorType.getTypeArguments().isEmpty()
                ? elementUtils.getTypeElement(Object.class.getCanonicalName()).asType()
                : iteratorType.getTypeArguments().get(0);
    }

    /**
     * The generated class calls the model class and its getters, so they must be visible from the generated package.
     */
    private void validateAccessibility(ClassMeta classMeta, TypeElement classElement, List<FieldMeta> fieldMetas) {
        String generatedPackage = classMeta.getGeneratedPackageName();
        ClassName generatedClass = ClassName.get(generatedPackage, classMeta.getGeneratedClassName());

        for (Element type = classElement; type instanceof TypeElement; type = type.getEnclosingElement()) {
            if (!isAccessible(type, generatedPackage)) {
                throw new InaccessibleElementException(type, String.format("Class %s must be public to be used by generated class %s", type.getSimpleName(), generatedClass));
            }
        }

        for (FieldMeta fieldMeta : fieldMetas) {
            ExecutableElement getter = fieldMeta.getGetter().orElse(null);
            if (getter == null || !fieldMeta.isGenerated() && !fieldMeta.isUidField() && !fieldMeta.isNameField()) {
                // The generated class doesn't call the getter of a field that is left out
                continue;
            }
            if (!isAccessible(getter, generatedPackage)) {
                throw new InaccessibleElementException(getter, String.format("Getter %s must be public to be used by generated class %s", getter.getSimpleName(), generatedClass));
            }
            if (fieldMeta.getEnumMeta().isEmpty()) {
                continue;
            }
            // The generated code calls the enum's toString method, and names the enum in the type of an Optional
            TypeElement enumType = (TypeElement) typeUtils.asElement(unwrapOptional(getter.getReturnType()));
            for (Element type = enumType; type instanceof TypeElement; type = type.getEnclosingElement()) {
                if (!isAccessible(type, generatedPackage)) {
                    throw new InaccessibleElementException(fieldMeta.getFieldElement(), String.format("%s must be public, generated class %s uses it for the enum of field %s", type.getSimpleName(), generatedClass, fieldMeta.getFieldElement().getSimpleName()));
                }
            }
            String toStringMethod = fieldMeta.getEnumMeta().get().getToStringMethod();
            TypeMirror string = elementUtils.getTypeElement(String.class.getCanonicalName()).asType();
            // The return type as seen from the enum, so a method of a generic interface such as HasCode<String> matches
            boolean callable = ElementFilter.methodsIn(elementUtils.getAllMembers(enumType)).stream()
                    .anyMatch(method -> method.getSimpleName().contentEquals(toStringMethod) && method.getParameters().isEmpty()
                            && !method.getModifiers().contains(Modifier.STATIC)
                            && typeUtils.isSameType(((ExecutableType) typeUtils.asMemberOf((DeclaredType) enumType.asType(), method)).getReturnType(), string)
                            && isAccessible(method, generatedPackage));
            if (!callable) {
                throw new InaccessibleElementException(fieldMeta.getFieldElement(), String.format("Enum %s has no accessible method %s() returning String, which generated class %s calls for field %s", enumType.getSimpleName(), toStringMethod, generatedClass, fieldMeta.getFieldElement().getSimpleName()));
            }
        }
    }

    /**
     * Public, or not private and declared in the generated package. Protected doesn't help from another package,
     * because the generated class is no subclass.
     */
    private boolean isAccessible(Element element, String generatedPackage) {
        Set<Modifier> modifiers = element.getModifiers();
        return modifiers.contains(Modifier.PUBLIC) || (!modifiers.contains(Modifier.PRIVATE)
                && elementUtils.getPackageOf(element).getQualifiedName().contentEquals(generatedPackage));
    }

    /**
     * Creates a basic FieldMeta from the (possibly missing) ConnectorAttribute annotation.
     * <p>
     * The resulting FieldMeta will have the following properties:
     * <ul>
     *     <li>name: the name of the field, either from the annotation or the field name</li>
     *     <li>getterName: the name of the getter method, either from the annotation or generated from the field name</li>
     *     <li>required: true if the field is annotated with ConnectorAttribute and required is true, false otherwise</li>
     *     <li>creatable, updateable, readable, returnedByDefault: false if the field is annotated with ConnectorAttribute and the flag is false, true otherwise</li>
     * </ul>
     * </p>
     *
     * @param element the field element to create the FieldMeta from
     * @return a FieldMeta object with the name, getterName, required and the other flag properties set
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

        FieldMeta fieldMeta = new FieldMeta(fieldName, getterName, required);
        if (annotation != null) {
            setFlag(annotation::creatable, fieldMeta::setCreatable);
            setFlag(annotation::updateable, fieldMeta::setUpdateable);
            setFlag(annotation::readable, fieldMeta::setReadable);
            setFlag(annotation::returnedByDefault, fieldMeta::setReturnedByDefault);
        }
        return fieldMeta;
    }

    /**
     * Keeps the default of a flag that the model's codegen-core doesn't have yet: 1.0.0 has none of them, and users can
     * upgrade the processor without it.
     */
    private static void setFlag(BooleanSupplier flag, Consumer<Boolean> setter) {
        try {
            setter.accept(flag.getAsBoolean());
        } catch (IncompleteAnnotationException e) {
            // Not in the codegen-core on the compile classpath, so the model can't have set it
        }
    }

    private String getGetterName(VariableElement element) {
        String fieldName = element.getSimpleName().toString();
        String capitalizedFieldName = fieldName.substring(0, 1).toUpperCase(Locale.ROOT) + fieldName.substring(1);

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
        String generatedClassName = classMeta.getClassName() + generatedClassNameSuffix;
        if (!SourceVersion.isIdentifier(generatedClassName) || SourceVersion.isKeyword(generatedClassName)) {
            messagingService.error(classElement, "suffix '%s' doesn't give a valid class name", generatedClassNameSuffix);
            // JavaPoet throws for an invalid name, and with the default the other problems are still reported
            generatedClassName = classMeta.getClassName() + AnnotationDefaults.ConnectorModel.SUFFIX;
        }
        classMeta.setGeneratedClassName(generatedClassName);

        String generatedPackageName = annotation.packageName().isBlank() ? classMeta.getPackageName() : annotation.packageName();
        classMeta.setGeneratedPackageName(generatedPackageName);
        String objectClassType = annotation.objectClassType();
        // ConnectorObjectBuilder.setObjectClass rejects __ALL__ in any case, it is only a search wildcard
        if (objectClassType.isBlank() || ObjectClass.ALL_NAME.equalsIgnoreCase(objectClassType)) {
            messagingService.error(classElement, "objectClassType '%s' is not a concrete object class, use %s, %s or a custom name",
                    objectClassType, ObjectClass.ACCOUNT_NAME, ObjectClass.GROUP_NAME);
        }
        // ConnId compares object class names ignoring case, so __group__ is ObjectClass.GROUP too
        classMeta.setObjectClassMeta(OBJECT_CLASS_MAP.getOrDefault(objectClassType.toUpperCase(Locale.ROOT), new ObjectClassMeta(objectClassType)));

        return classMeta;
    }

}
