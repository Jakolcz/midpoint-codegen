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
import com.google.testing.compile.JavaFileObjects;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.tools.JavaFileObject;
import java.util.ArrayList;
import java.util.List;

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
        Compilation compilation = compileFailing("MissingGetterErrorClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("getDescription");
    }

    @Test
    public void missingUidField() {
        Compilation compilation = compileFailing("MissingUidClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("exactly one field annotated with @UidField");
    }

    @Test
    public void uidFieldWithoutGetter() {
        Compilation compilation = compileFailing("UidWithoutGetterClass.java");

        CompilationSubject.assertThat(compilation).hadErrorContaining("getId")
                .inFile(JavaFileObjects.forResource("UidWithoutGetterClass.java"))
                .onLine(27);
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

    private static Compilation compileAndRecompile(String resource) {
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
