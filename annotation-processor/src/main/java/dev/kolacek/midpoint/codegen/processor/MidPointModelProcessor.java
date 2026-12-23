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

import com.google.auto.service.AutoService;
import dev.kolacek.midpoint.codegen.annotation.ConnectorModel;
import dev.kolacek.midpoint.codegen.processor.generator.ConnectorObjectBuilderGenerator;
import dev.kolacek.midpoint.codegen.processor.generator.exception.InaccessibleElementException;
import dev.kolacek.midpoint.codegen.processor.generator.exception.MissingGetterException;
import dev.kolacek.midpoint.codegen.processor.generator.exception.MissingIdentifierFieldException;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.io.IOException;
import java.util.Set;

@AutoService(Processor.class)
@SupportedAnnotationTypes({
        // All of them, or javac's -Xlint:processing warns that nobody claimed @UidField and the others
        "dev.kolacek.midpoint.codegen.annotation.*",
})
public class MidPointModelProcessor extends AbstractProcessor {

    private Types typeUtils;
    private Elements elementUtils;
    private Filer filer;
    private MessagingService messagingService;

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.typeUtils = processingEnv.getTypeUtils();
        this.elementUtils = processingEnv.getElementUtils();
        this.filer = processingEnv.getFiler();
        this.messagingService = new MessagingService(processingEnv.getMessager());
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        ConnectorObjectBuilderGenerator generator = new ConnectorObjectBuilderGenerator(elementUtils, messagingService, typeUtils, filer);
        for (Element element : roundEnv.getElementsAnnotatedWith(ConnectorModel.class)) {
            if (element.getKind() != ElementKind.CLASS) {
                messagingService.error(element, "@ConnectorModel can only be applied to classes.");
                continue;
            }

            TypeElement classElement = (TypeElement) element;
            try {
                generator.generate(classElement);
            } catch (IOException e) {
                messagingService.error(classElement, "Failed to generate code for %s: %s", classElement.getQualifiedName(), e.getMessage());
            } catch (MissingGetterException e) {
                messagingService.error(e.getElement(), "%s", e.getMessage());
            } catch (InaccessibleElementException e) {
                messagingService.error(e.getElement(), "%s", e.getMessage());
            } catch (MissingIdentifierFieldException e) {
                // Already reported by ConnectorModelPreprocessor.validateUidAndNameFields, only skip generation
            }
        }
        return true;
    }

}
