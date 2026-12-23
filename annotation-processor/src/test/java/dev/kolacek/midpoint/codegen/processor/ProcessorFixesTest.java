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

package dev.kolacek.midpoint.codegen.processor;

import com.google.testing.compile.Compilation;
import com.google.testing.compile.CompilationSubject;
import com.google.testing.compile.Compiler;
import com.google.common.truth.StringSubject;
import com.google.testing.compile.JavaFileObjects;
import dev.kolacek.midpoint.codegen.annotation.ConnectorModel;
import org.identityconnectors.framework.common.objects.*;
import org.identityconnectors.framework.common.objects.AttributeInfo.Flags;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class ProcessorFixesTest {

    @Test
    public void customPackageName() {
        Compilation compilation = compileAndRecompile("CustomPackageClass.java");

        CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.generated.CustomPackageClassBuilders");
    }

    @Test
    public void nonStringUidAndName() {
        Compilation compilation = compileAndRecompile("NonStringIdentifierClass.java");

        CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.NonStringIdentifierClassBuilders")
                .contentsAsUtf8String()
                .contains("builder.setUid(Objects.toString(data.getId(), null)).setName(String.valueOf(data.getNumber()))");
    }

    @Test
    public void missingGetterWithErrorPolicy() {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(JavaFileObjects.forResource("MissingGetterErrorClass.java"));

        // Every missing getter is reported, not only the first
        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        CompilationSubject.assertThat(compilation).hadErrorContaining("getDescription");
        CompilationSubject.assertThat(compilation).hadErrorContaining("getPhone");
    }

    @Test
    public void missingUidField() {
        Compilation compilation = compileFailing("MissingUidClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("exactly one field annotated with @UidField");
    }

    @Test
    public void identifierFieldsWithoutGetters() {
        // Both are errors, reported once, under the default WARNING policy and under ERROR
        for (String resource : List.of("UidWithoutGetterClass.java", "IdentifiersWithoutGettersClass.java")) {
            Compilation compilation = Compiler.javac()
                    .withProcessors(new MidPointModelProcessor())
                    .compile(JavaFileObjects.forResource(resource));

            CompilationSubject.assertThat(compilation).failed();
            CompilationSubject.assertThat(compilation).hadErrorCount(2);
            CompilationSubject.assertThat(compilation).hadWarningCount(0);
            CompilationSubject.assertThat(compilation).hadErrorContaining("Expected getter name: 'getId'");
            CompilationSubject.assertThat(compilation).hadErrorContaining("Expected getter name: 'getName'");
        }
    }

    @Test
    public void nonPublicClassWithCustomPackage() {
        Compilation compilation = compileFailing("NonPublicClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Class NonPublicClass must be public");
    }

    @Test
    public void nonPublicGetterWithCustomPackage() {
        Compilation compilation = compileFailing("NonPublicGetterClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Getter getId must be public");
    }

    @Test
    public void arrayUidField() {
        Compilation compilation = compileFailing("ArrayUidClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("must hold a single value");
    }

    @Test
    public void enumUidAndName() {
        Compilation compilation = compileAndRecompile("EnumIdentifierClass.java");

        CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.EnumIdentifierClassBuilders")
                .contentsAsUtf8String()
                .contains("builder.setUid(data.getKind() == null ? null : data.getKind().getCode())");
    }

    @Test
    public void staticFieldsAreSkipped() {
        Compilation compilation = compileAndRecompile("StaticFieldClass.java");

        CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.StaticFieldClassBuilders")
                .contentsAsUtf8String()
                .doesNotContain("serialVersionUID");
    }

    @Test
    public void ignorePolicies() {
        Compilation compilation = compileAndRecompile("IgnorePolicyClass.java");

        CompilationSubject.assertThat(compilation).hadWarningCount(0);
        StringSubject generated = CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.IgnorePolicyClassBuilders")
                .contentsAsUtf8String();
        // Unsupported field is skipped entirely
        generated.doesNotContain("\"created\"");
        // Field without getter is skipped too, it would never get a value
        generated.doesNotContain("\"description\"");
        generated.doesNotContain("\"alias\"");
    }

    @Test
    public void warningPolicies() {
        Compilation compilation = compileAndRecompile("WarningPolicyClass.java");

        CompilationSubject.assertThat(compilation).hadWarningCount(4);
        CompilationSubject.assertThat(compilation).hadWarningContaining("Unsupported type 'java.util.Date'");
        CompilationSubject.assertThat(compilation).hadWarningContaining("Unsupported type 'char[]'");
        CompilationSubject.assertThat(compilation).hadWarningContaining("Unsupported type 'T'");
        CompilationSubject.assertThat(compilation).hadWarningContaining("Expected getter name: 'getDescription'");
        StringSubject generated = CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.WarningPolicyClassBuilders")
                .contentsAsUtf8String();
        generated.doesNotContain("\"created\"");
        generated.doesNotContain("\"nickname\"");
        generated.doesNotContain("\"payload\"");
        generated.doesNotContain("\"description\"");
    }

    @Test
    public void uidGetterReturningArray() {
        Compilation compilation = compileFailing("ArrayUidGetterClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("must hold a single value");
    }

    @Test
    public void unsupportedTypeWithErrorPolicy() {
        Compilation compilation = compileFailing("UnsupportedTypeErrorClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.Date'");
    }

    @Test
    public void allSupportedTypes() {
        Compilation compilation = compileAndRecompile("AllTypesClass.java");

        CompilationSubject.assertThat(compilation).hadWarningCount(0);
    }

    @Test
    public void generatedBuildersAtRuntime() throws Exception {
        ClassLoader loader = classLoader(compileAndRecompile("AllTypesClass.java"));
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.AllTypesClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.AllTypesClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();

        Assertions.assertEquals(ObjectClass.ACCOUNT, object.getObjectClass());
        Assertions.assertEquals("id-1", object.getUid().getUidValue());
        Assertions.assertEquals("id-1", object.getName().getNameValue());
        // Every attribute in the schema got a non-null value, except the guarded ones the fixture leaves null, which
        // are left out
        for (AttributeInfo attributeInfo : info.getAttributeInfo()) {
            String name = attributeInfo.getName();
            Attribute attribute = object.getAttributeByName(name);
            if (name.startsWith("guarded")) {
                Assertions.assertNull(attribute, name);
            } else {
                Assertions.assertNotNull(attribute, name);
                Assertions.assertTrue(attribute.getValue() != null && attribute.getValue().stream().anyMatch(Objects::nonNull), name);
            }
        }
        Assertions.assertEquals(List.of(3), object.getAttributeByName("primitiveInt").getValue());
        Assertions.assertEquals(List.of("SECOND"), object.getAttributeByName("kind").getValue());
        Assertions.assertEquals(List.of("a", "b"), object.getAttributeByName("stringArray").getValue());
        Assertions.assertEquals(List.of("x", "y"), object.getAttributeByName("stringList").getValue());
        Assertions.assertEquals(List.of(7L), object.getAttributeByName("longSet").getValue());

        // Primitive arrays other than byte[] are multivalued, with boxed values
        assertAttributeInfo(info, "intArray", int.class, true);
        Assertions.assertEquals(List.of(1, 2), object.getAttributeByName("intArray").getValue());
        Assertions.assertEquals(List.of(true, false), object.getAttributeByName("booleanArray").getValue());
        Assertions.assertEquals(List.of((byte) 7, (byte) 8), object.getAttributeByName("boxedByteArray").getValue());
        // A getter whose element type differs from the field's keeps its null elements
        Assertions.assertEquals(Arrays.asList(5, null), object.getAttributeByName("codes").getValue());

        // byte[][] is a multivalued binary attribute
        assertAttributeInfo(info, "byteArrays", byte[].class, true);
        List<Object> byteArrays = object.getAttributeByName("byteArrays").getValue();
        Assertions.assertEquals(2, byteArrays.size());
        Assertions.assertArrayEquals(new byte[]{1}, (byte[]) byteArrays.get(0));
        Assertions.assertArrayEquals(new byte[]{2, 3}, (byte[]) byteArrays.get(1));

        // byte[] is a single binary value
        assertAttributeInfo(info, "bytes", byte[].class, false);
        List<Object> bytes = object.getAttributeByName("bytes").getValue();
        Assertions.assertEquals(1, bytes.size());
        Assertions.assertArrayEquals(new byte[]{1, 2, 3}, (byte[]) bytes.get(0));
    }

    @Test
    public void optionalValues() {
        Compilation compilation = compileAndRecompile("OptionalClass.java");

        CompilationSubject.assertThat(compilation).hadWarningCount(0);
        CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.OptionalClassBuilders")
                .contentsAsUtf8String()
                .contains("Optional<String> emailOptional = data.getEmail();\n"
                        + "        if (emailOptional != null && emailOptional.isPresent()) {\n"
                        + "            builder.addAttribute(\"email\", emailOptional.get());");
    }

    @Test
    public void optionalValuesAtRuntime() throws Exception {
        ClassLoader loader = classLoader(compileAndRecompile("OptionalClass.java"));
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.OptionalClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.OptionalClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        assertAttributeInfo(info, "nickname", String.class, false);
        Assertions.assertTrue(attributeInfo(info, "nickname").isRequired());
        assertAttributeInfo(info, "age", Integer.class, false);
        assertAttributeInfo(info, "kind", String.class, false);
        assertAttributeInfo(info, "email", String.class, false);
        assertAttributeInfo(info, "plainKind", String.class, false);
        assertAttributeInfo(info, "title", String.class, false);
        assertAttributeInfo(info, "status", String.class, false);
        assertAttributeInfo(info, "level", String.class, false);
        assertAttributeInfo(info, "photo", byte[].class, false);

        ConnectorObject populated = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();
        Assertions.assertEquals(List.of("nick"), populated.getAttributeByName("nickname").getValue());
        Assertions.assertEquals(List.of(42), populated.getAttributeByName("age").getValue());
        Assertions.assertEquals(List.of("first"), populated.getAttributeByName("kind").getValue());
        Assertions.assertEquals(List.of("a@b.c"), populated.getAttributeByName("email").getValue());
        Assertions.assertEquals(List.of("second"), populated.getAttributeByName("plainKind").getValue());
        Assertions.assertEquals(List.of("t"), populated.getAttributeByName("title").getValue());
        Assertions.assertEquals(List.of("first"), populated.getAttributeByName("status").getValue());
        Assertions.assertEquals(List.of("second"), populated.getAttributeByName("level").getValue());
        Assertions.assertArrayEquals(new byte[]{1, 2}, (byte[]) populated.getAttributeByName("photo").getValue().get(0));

        // Empty and null Optionals give no attribute at all
        ConnectorObject empty = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getMethod("empty").invoke(null))).build();
        for (String name : List.of("nickname", "age", "kind", "email", "plainKind", "status", "level", "photo")) {
            Assertions.assertNull(empty.getAttributeByName(name), name);
        }
    }

    @Test
    public void unsupportedOptionalsWithErrorPolicy() {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(JavaFileObjects.forResource("OptionalUnsupportedClass.java"));

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(4);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.Optional<java.util.List<java.lang.String>>'");
        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.Optional<java.util.Optional<java.lang.String>>'");
        // The getter's type is reported on the getter, not on the String[] field
        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.Optional<java.lang.String[]>'")
                .inFile(JavaFileObjects.forResource("OptionalUnsupportedClass.java"))
                .onLine(53);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.OptionalInt'")
                .inFile(JavaFileObjects.forResource("OptionalUnsupportedClass.java"))
                .onLine(57);
    }

    @Test
    public void optionalUidField() {
        Compilation compilation = compileFailing("OptionalUidClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("must not be Optional");
    }

    @Test
    public void optionalIdentifierFields() {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(JavaFileObjects.forResource("OptionalIdentifierClass.java"));

        // An OptionalInt uid getter and an Optional name field
        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        CompilationSubject.assertThat(compilation).hadErrorContaining("must not be Optional")
                .inFile(JavaFileObjects.forResource("OptionalIdentifierClass.java"))
                .onLine(30);
        CompilationSubject.assertThat(compilation).hadErrorContaining("must not be Optional")
                .inFile(JavaFileObjects.forResource("OptionalIdentifierClass.java"))
                .onLine(32);
    }

    @Test
    public void privateEnumInOptional() {
        Compilation compilation = compileFailing("PrivateEnumClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Kind must be public");
    }

    @Test
    public void getterTypeDecides() throws Exception {
        Compilation compilation = compileAndRecompile("GetterTypeClass.java");
        CompilationSubject.assertThat(compilation).hadWarningCount(1);
        CompilationSubject.assertThat(compilation).hadWarningContaining("@EnumAttribute is ignored, getter getStatus() doesn't return an enum");
        ClassLoader loader = classLoader(compilation);
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.GetterTypeClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.GetterTypeClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        assertAttributeInfo(info, "status", String.class, false);
        assertAttributeInfo(info, "level", String.class, false);
        assertAttributeInfo(info, "roles", String.class, true);

        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();
        Assertions.assertEquals("id-1", object.getUid().getUidValue());
        // An enum field read through a String getter, and a String field read through an enum getter
        Assertions.assertEquals(List.of("active"), object.getAttributeByName("status").getValue());
        Assertions.assertEquals(List.of("HIGH"), object.getAttributeByName("level").getValue());
        Assertions.assertEquals(List.of("admin", "user"), object.getAttributeByName("roles").getValue());
    }

    @Test
    public void unsupportedGetterTypeIsReportedOnTheGetter() {
        Compilation compilation = compileFailing("GetterTypeErrorClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.Date'")
                .inFile(JavaFileObjects.forResource("GetterTypeErrorClass.java"))
                .onLine(41);
        CompilationSubject.assertThat(compilation).hadWarningContaining("Expected getter name: 'getFoo'");
    }

    @Test
    public void duplicateAttributeName() {
        JavaFileObject source = JavaFileObjects.forResource("DuplicateNameClass.java");
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(source);

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(3);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute name 'mail' is already used by field mail")
                .inFile(source).onLine(35);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute name 'MAIL' is already used by field mail")
                .inFile(source).onLine(37);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute name '__uid__' is ConnId's uid or name")
                .inFile(source).onLine(39);
    }

    @Test
    public void missingEnumMethod() {
        Compilation compilation = compileFailing("EnumMethodMissingClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Enum Kind has no accessible method getCod() returning String");
    }

    @Test
    public void enumMethodNotReturningString() {
        Compilation compilation = compileFailing("EnumMethodNotStringClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Enum Kind has no accessible method getCode() returning String");
    }

    @Test
    public void rawListAndEnumAreUnsupported() {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(JavaFileObjects.forResource("RawTypesClass.java"));

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.List'");
        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.lang.Enum'");
        // The message lists only what ConnId accepts
        CompilationSubject.assertThat(compilation).hadErrorContaining("Supported types are [boolean, byte, byte[], char, double, float, int, "
                + "java.lang.Boolean, java.lang.Byte, java.lang.Character, java.lang.Double, java.lang.Float, java.lang.Integer, "
                + "java.lang.Long, java.lang.String, java.math.BigDecimal, java.math.BigInteger, java.time.ZonedDateTime, long, "
                + "org.identityconnectors.common.security.GuardedByteArray, org.identityconnectors.common.security.GuardedString], "
                + "single enums (as String), and arrays (except char[]) or collections of the listed types");
    }

    @Test
    public void enumMethodFromGenericInterface() {
        compileAndRecompile("EnumMethodGenericClass.java");
    }

    @Test
    public void enumMethodNotAccessibleFromAnotherPackage() {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(JavaFileObjects.forResource("EnumOtherPackageClass.java"), JavaFileObjects.forResource("OtherPackageKind.java"));

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(1);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Enum OtherPackageKind has no accessible method code() returning String");
    }

    @Test
    public void allObjectClassIsRejected() {
        Compilation compilation = compileFailing("AllObjectClassClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("objectClassType '__all__' is not a concrete object class");
    }

    @Test
    public void groupObjectClass() throws Exception {
        ClassLoader loader = classLoader(compileAndRecompile("GroupObjectClassClass.java"));
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.GroupObjectClassClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.GroupObjectClassClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();

        Assertions.assertEquals(ObjectClass.GROUP_NAME, info.getType());
        Assertions.assertEquals(ObjectClass.GROUP, object.getObjectClass());
    }

    @Test
    public void blankObjectClassIsRejected() {
        Compilation compilation = compileFailing("BlankObjectClassClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("objectClassType ' ' is not a concrete object class");
    }

    @Test
    public void privateCollectionClass() throws Exception {
        ClassLoader loader = classLoader(compileAndRecompile("PrivateCollectionClass.java"));
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.PrivateCollectionClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.PrivateCollectionClassBuilders");

        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();
        Assertions.assertEquals(List.of("a", "b"), object.getAttributeByName("names").getValue());
    }

    @Test
    public void nullValuesAddNoAttribute() throws Exception {
        ClassLoader loader = classLoader(compileAndRecompile("NullValuesClass.java"));
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.NullValuesClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.NullValuesClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        // Building it must not throw, a null __PASSWORD__ included
        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();

        Assertions.assertEquals(List.of(0), object.getAttributeByName("count").getValue());
        Assertions.assertEquals(List.of("id-1"), object.getAttributeByName("id").getValue());
        for (AttributeInfo attributeInfo : info.getAttributeInfo()) {
            String name = attributeInfo.getName();
            if (!List.of("count", "id", Name.NAME).contains(name)) {
                Assertions.assertNull(object.getAttributeByName(name), name);
            }
        }
    }

    @Test
    public void uidGetterReturningConnIdUid() {
        Compilation compilation = compileFailing("UidTypeClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("must return the value, not a ConnId Attribute such as Uid or Name");
    }

    @Test
    public void identifierGettersReturningConnIdAttributes() {
        JavaFileObject source = JavaFileObjects.forResource("NameTypeClass.java");
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(source);

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        // The type variable bounded by Uid, and the Name
        CompilationSubject.assertThat(compilation).hadErrorContaining("not a ConnId Attribute such as Uid or Name").inFile(source).onLine(32);
        CompilationSubject.assertThat(compilation).hadErrorContaining("not a ConnId Attribute such as Uid or Name").inFile(source).onLine(34);
    }

    @Test
    public void identifiersWithoutOwnToString() {
        JavaFileObject source = JavaFileObjects.forResource("NoToStringIdentifierClass.java");
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(source);

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        CompilationSubject.assertThat(compilation).hadErrorContaining("dev.kolacek.generator.test.NoToStringIdentifierClass.Id has none");
        CompilationSubject.assertThat(compilation).hadErrorContaining("org.identityconnectors.common.security.GuardedString has none");
    }

    @Test
    public void uuidIdentifierWithConnectorAttribute() {
        Compilation compilation = compileFailing("UuidAttributeClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Unsupported type 'java.util.UUID'");
    }

    @Test
    public void processorWithoutConnIdOnTheClasspath() throws Exception {
        // Only codegen-core: the generated code can't compile, but the processor must not crash
        File codegenCore = new File(ConnectorModel.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .withClasspath(List.of(codegenCore))
                .compile(JavaFileObjects.forResource("CustomPackageClass.java"));

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorContaining("package org.identityconnectors.framework.common.objects does not exist");
        Assertions.assertTrue(compilation.errors().stream().noneMatch(error -> error.getMessage(null).contains("threw an uncaught exception")));
    }

    @Test
    public void uuidIdentifier() throws Exception {
        Compilation compilation = compileAndRecompile("UuidIdentifierClass.java");
        CompilationSubject.assertThat(compilation).hadWarningCount(0);
        ClassLoader loader = classLoader(compilation);
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.UuidIdentifierClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.UuidIdentifierClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();

        Assertions.assertEquals("00000000-0000-0000-0000-000000000001", object.getUid().getUidValue());
        Assertions.assertEquals("00000000-0000-0000-0000-000000000001", object.getName().getNameValue());
        // Only the uid and name, not a regular "id" attribute of an unsupported type
        Assertions.assertNull(object.getAttributeByName("id"));
        Assertions.assertTrue(info.getAttributeInfo().stream().noneMatch(attributeInfo -> attributeInfo.getName().equals("id")));
    }

    @Test
    public void recordIdentifier() {
        JavaFileObject source = JavaFileObjects.forResource("RecordIdentifierClass.java");
        Compilation compilation = compileFailing("RecordIdentifierClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("must not be a record").inFile(source).onLine(30);
    }

    @Test
    public void connIdNamesInAnotherCase() {
        JavaFileObject source = JavaFileObjects.forResource("ConnIdNameCaseClass.java");
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(source);

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute name '__uid__' is ConnId's uid or name").inFile(source).onLine(32);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute name '__name__' is ConnId's uid or name").inFile(source).onLine(35);
    }

    @Test
    public void passwordNotASingleGuardedString() {
        JavaFileObject source = JavaFileObjects.forResource("PasswordTypeClass.java");
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(source);

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(2);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute '__PASSWORD__' must be a single GuardedString").inFile(source).onLine(37);
        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute '__current_password__' must be a single GuardedString").inFile(source).onLine(39);
    }

    @Test
    public void getterNameInTurkishLocale() {
        Locale defaultLocale = Locale.getDefault();
        // Turkish upper-cases i to a dotted capital I
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            compileAndRecompile("CustomPackageClass.java");
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }

    @Test
    public void inheritedFieldsAreReported() {
        Compilation compilation = compileAndRecompile("InheritedFieldsClass.java");

        CompilationSubject.assertThat(compilation).hadWarningCount(1);
        CompilationSubject.assertThat(compilation).hadWarningContaining("Fields inherited from InheritedFieldsGrandparent are left out: email, phone");
    }

    @Test
    public void enumMethodReturningNullAddsNoAttribute() throws Exception {
        ClassLoader loader = classLoader(compileAndRecompile("EnumMethodNullClass.java"));
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.EnumMethodNullClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.EnumMethodNullClassBuilders");

        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();

        Assertions.assertNull(object.getAttributeByName("kind"));
        Assertions.assertNull(object.getAttributeByName("optionalKind"));
    }

    @Test
    public void allAnnotationsAreClaimed() {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .withOptions("-Xlint:processing", "-Werror")
                .compile(JavaFileObjects.forResource("CustomPackageClass.java"));

        CompilationSubject.assertThat(compilation).succeededWithoutWarnings();
    }

    @Test
    public void invalidSuffix() {
        Compilation compilation = compileFailing("InvalidSuffixClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("suffix '-Builders' doesn't give a valid class name");
    }

    @Test
    public void suffixGivingAKeyword() {
        Compilation compilation = compileFailing("KeywordNameClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("suffix 't' doesn't give a valid class name");
    }

    @Test
    public void nonPublicGetterOfALeftOutField() {
        compileAndRecompile("UnusedGetterClass.java");
    }

    @Test
    public void attributeFlags() throws Exception {
        Compilation compilation = compileAndRecompile("AttributeFlagsClass.java");
        CompilationSubject.assertThat(compilation).hadWarningCount(0);
        StringSubject generated = CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.AttributeFlagsClassBuilders")
                .contentsAsUtf8String();
        // Flags left at their default give no setter, with and without @ConnectorAttribute
        generated.contains("new AttributeInfoBuilder().setName(\"login\").setRequired(false).setType(String.class).setMultiValued(false).build()");
        generated.contains("new AttributeInfoBuilder().setName(\"email\").setRequired(true).setType(String.class).setMultiValued(false).build()");
        ClassLoader loader = classLoader(compilation);
        Class<?> model = loader.loadClass("dev.kolacek.generator.test.AttributeFlagsClass");
        Class<?> builders = loader.loadClass("dev.kolacek.generator.test.AttributeFlagsClassBuilders");

        ObjectClassInfo info = ((ObjectClassInfoBuilder) builders.getMethod("objectClassInfoBuilder").invoke(null)).build();
        Assertions.assertEquals(Set.of(Flags.NOT_CREATABLE, Flags.NOT_UPDATEABLE), attributeInfo(info, Uid.NAME).getFlags());
        Assertions.assertEquals(Set.of(), attributeInfo(info, "login").getFlags());
        Assertions.assertEquals(Set.of(Flags.REQUIRED), attributeInfo(info, "email").getFlags());
        Assertions.assertEquals(Set.of(Flags.NOT_CREATABLE), attributeInfo(info, "notCreatable").getFlags());
        Assertions.assertEquals(Set.of(Flags.NOT_UPDATEABLE), attributeInfo(info, "notUpdateable").getFlags());
        Assertions.assertEquals(Set.of(Flags.NOT_RETURNED_BY_DEFAULT), attributeInfo(info, "notReturned").getFlags());
        Assertions.assertEquals(Set.of(Flags.NOT_READABLE, Flags.NOT_RETURNED_BY_DEFAULT), attributeInfo(info, "notReadable").getFlags());

        // The flags don't filter the values
        ConnectorObject object = ((ConnectorObjectBuilder) builders.getMethod("connectorObjectBuilder", model)
                .invoke(null, model.getConstructor().newInstance())).build();
        for (AttributeInfo attributeInfo : info.getAttributeInfo()) {
            Assertions.assertNotNull(object.getAttributeByName(attributeInfo.getName()), attributeInfo.getName());
        }
    }

    @Test
    public void notReadableButReturnedByDefault() {
        JavaFileObject source = JavaFileObjects.forResource("NotReadableClass.java");
        Compilation compilation = compileFailing("NotReadableClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("Attribute 'pin' has readable = false, so it must also have returnedByDefault = false")
                .inFile(source).onLine(34);
    }

    @Test
    public void codegenCoreWithoutTheFlags() {
        // @ConnectorAttribute of codegen-core 1.0.0, which users can upgrade separately from the processor
        JavaFileObject oldAnnotation = JavaFileObjects.forSourceLines("dev.kolacek.midpoint.codegen.annotation.ConnectorAttribute",
                "package dev.kolacek.midpoint.codegen.annotation;",
                "public @interface ConnectorAttribute {",
                "    String value() default \"\";",
                "    boolean required() default false;",
                "    String getterName() default \"\";",
                "}");
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(oldAnnotation, JavaFileObjects.forResource("OptionalClass.java"));

        CompilationSubject.assertThat(compilation).succeeded();
        CompilationSubject.assertThat(compilation)
                .generatedSourceFile("dev.kolacek.generator.test.OptionalClassBuilders")
                .contentsAsUtf8String()
                .contains("setName(\"nickname\").setRequired(true).setType(String.class).setMultiValued(false).build()");
    }

    private static void assertAttributeInfo(ObjectClassInfo info, String name, Class<?> type, boolean multivalued) {
        AttributeInfo attributeInfo = attributeInfo(info, name);
        Assertions.assertEquals(type, attributeInfo.getType(), name);
        Assertions.assertEquals(multivalued, attributeInfo.isMultiValued(), name);
    }

    private static AttributeInfo attributeInfo(ObjectClassInfo info, String name) {
        return info.getAttributeInfo().stream()
                .filter(a -> a.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Loads the classes the compilation wrote, so the generated builders can be called.
     */
    private ClassLoader classLoader(Compilation compilation) {
        return new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                JavaFileObject file = compilation.generatedFile(StandardLocation.CLASS_OUTPUT, name.replace('.', '/') + ".class")
                        .orElseThrow(() -> new ClassNotFoundException(name));
                try (InputStream in = file.openInputStream()) {
                    byte[] bytes = in.readAllBytes();
                    return defineClass(name, bytes, 0, bytes.length);
                } catch (IOException e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
        };
    }

    /**
     * Compiles the fixture with the processor, then again together with the generated sources and without it, to prove
     * the generated code itself compiles.
     */
    static Compilation compileAndRecompile(String resource) {
        JavaFileObject source = JavaFileObjects.forResource(resource);

        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(source);

        CompilationSubject.assertThat(compilation).succeeded();

        List<JavaFileObject> generatedFiles = compilation.generatedSourceFiles();
        Assertions.assertFalse(generatedFiles.isEmpty());

        List<JavaFileObject> sourceFiles = new ArrayList<>(generatedFiles.size() + 1);
        sourceFiles.add(source);
        sourceFiles.addAll(generatedFiles);

        Compilation generatedCompilation = Compiler.javac().compile(sourceFiles);
        CompilationSubject.assertThat(generatedCompilation).succeeded();
        return compilation;
    }

    /**
     * Fails with exactly one reported error, not an uncaught processor exception.
     */
    private static Compilation compileFailing(String resource) {
        Compilation compilation = Compiler.javac()
                .withProcessors(new MidPointModelProcessor())
                .compile(JavaFileObjects.forResource(resource));

        CompilationSubject.assertThat(compilation).failed();
        CompilationSubject.assertThat(compilation).hadErrorCount(1);
        return compilation;
    }
}
