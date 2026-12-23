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

import javax.annotation.Nullable;
import javax.annotation.processing.Messager;
import javax.lang.model.element.Element;
import javax.tools.Diagnostic;

/**
 * Reports compiler messages, whose texts are formatted by {@link String#format(String, Object...)}.
 */
public class MessagingService {

    private final Messager messager;

    /**
     * Creates a service that reports to the compiler.
     *
     * @param messager the messager of the processing environment
     */
    public MessagingService(Messager messager) {
        this.messager = messager;
    }

    /**
     * Reports an error, which fails the compilation.
     *
     * @param e    the element to report the error on, or {@code null} for none
     * @param msg  the format string
     * @param args the arguments of the format string
     */
    public void error(@Nullable Element e, String msg, Object... args) {
        this.log(Diagnostic.Kind.ERROR, e, msg, args);
    }

    /**
     * Reports a warning.
     *
     * @param e    the element to report the warning on, or {@code null} for none
     * @param msg  the format string
     * @param args the arguments of the format string
     */
    public void warn(@Nullable Element e, String msg, Object... args) {
        this.log(Diagnostic.Kind.WARNING, e, msg, args);
    }

    /**
     * Reports a message of the given kind.
     *
     * @param kind the kind of the message
     * @param e    the element to report the message on, or {@code null} for none
     * @param msg  the format string
     * @param args the arguments of the format string
     */
    public void log(Diagnostic.Kind kind, @Nullable Element e, String msg, Object... args) {
        messager.printMessage(kind, String.format(msg, args), e);
    }
}
