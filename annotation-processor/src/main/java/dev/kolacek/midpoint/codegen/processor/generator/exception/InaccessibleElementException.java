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

package dev.kolacek.midpoint.codegen.processor.generator.exception;

import javax.lang.model.element.Element;

/**
 * Something the generated class calls can't be accessed from it: the model class, a getter, an enum, or an enum's
 * {@code @EnumAttribute} method, which may also be missing.
 */
public class InaccessibleElementException extends RuntimeException {

    private final Element element;

    public InaccessibleElementException(Element element, String message) {
        super(message);
        this.element = element;
    }

    public Element getElement() {
        return element;
    }
}
