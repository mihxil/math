/*
 *  Copyright 2026 Michiel Meeuwissen
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.meeuw.javadoc.links;

import java.io.IOException;
import java.io.Writer;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.StandardLocation;

/**
 * Copies the {@code @see <a href="https://...">title</a>} links of the Javadoc of classes, fields, enum constants, constructors and methods to
 * class path resources, so that they are available at runtime. Other Javadoc is not copied, so this stays small.
 * <p>
 * For every class that has at least one such link, a resource {@code META-INF/javadoc-links/<binary class name>.links} is written
 * (it is in {@code META-INF} so that it is readable from other Java modules too). It is a UTF-8 text file with a line per link, with three
 * tab separated columns:
 * <ol>
 *   <li>the member the Javadoc belongs to: empty for the class itself, the name for a field or enum constant, and
 *   {@code name(type,type)} (with erased types, and binary names for classes) for a method or constructor ({@code <init>})</li>
 *   <li>the url (only absolute urls are supported, others are skipped with a warning)</li>
 *   <li>the text of the link (with markup removed, possibly empty)</li>
 * </ol>
 * <p>
 * <strong>Note:</strong> we may still replace this module (and the reading side, {@code org.meeuw.math.text.JavadocLinks}) by
 * therapi-runtime-javadoc. We evaluated it: it supports the same members and {@code @see} links, but it embeds all Javadoc, which
 * made the jars 17-29% larger (measured on {@code mihxil-algebra} and {@code mihxil-extra}, against about 7% for this), and its runtime
 * jar is not a Java module. If the size and module name stop mattering, it would save us maintaining this.
 *
 * @see <a href="https://github.com/dnault/therapi-runtime-javadoc">therapi-runtime-javadoc</a>
 * @since 1.1
 */
@SupportedAnnotationTypes("*")
public class JavadocLinksProcessor extends AbstractProcessor {

    /**
     * The directory (in the class path) where the resources are written.
     */
    public static final String DIRECTORY = "META-INF/javadoc-links/";

    /**
     * The extension of the resources.
     */
    public static final String EXTENSION = ".links";

    private static final Pattern SEE_LINK = Pattern.compile(
        "^\\s*@see\\s+<a\\s+[^>]*?href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>",
        Pattern.MULTILINE | Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private static final Pattern INLINE_TAG = Pattern.compile("\\{@\\w+\\s+([^}]*)}");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element root : roundEnv.getRootElements()) {
            if (root instanceof TypeElement type) {
                write(type);
            }
        }
        return false;
    }

    private void write(TypeElement type) {
        List<String> lines = new ArrayList<>();
        collect(type, "", lines);
        for (Element member : type.getEnclosedElements()) {
            switch (member.getKind()) {
                case FIELD, ENUM_CONSTANT -> collect(member, member.getSimpleName().toString(), lines);
                case METHOD, CONSTRUCTOR -> collect(member, signature((ExecutableElement) member), lines);
                case CLASS, INTERFACE, ENUM, RECORD, ANNOTATION_TYPE -> write((TypeElement) member);
                default -> {
                }
            }
        }
        if (! lines.isEmpty()) {
            String name = processingEnv.getElementUtils().getBinaryName(type).toString();
            try {
                FileObject file = processingEnv.getFiler().createResource(StandardLocation.CLASS_OUTPUT, "", DIRECTORY + name + EXTENSION, type);
                try (Writer writer = file.openWriter()) {
                    for (String line : lines) {
                        writer.write(line);
                        writer.write('\n');
                    }
                }
            } catch (IOException e) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, "Could not write links of " + name + ": " + e, type);
            }
        }
    }

    private void collect(Element element, String member, List<String> lines) {
        String doc = processingEnv.getElementUtils().getDocComment(element);
        if (doc == null) {
            return;
        }
        Matcher matcher = SEE_LINK.matcher(doc);
        while (matcher.find()) {
            String url = unescape(matcher.group(1).trim());
            if (! isAbsolute(url)) {
                processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, "Ignoring link, not an absolute url: " + url, element);
                continue;
            }
            lines.add(member + '\t' + url + '\t' + title(matcher.group(2)));
        }
    }

    private static boolean isAbsolute(String url) {
        try {
            return URI.create(url).isAbsolute();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String title(String html) {
        String text = INLINE_TAG.matcher(html).replaceAll("$1");
        text = HTML_TAG.matcher(text).replaceAll("");
        return WHITESPACE.matcher(unescape(text)).replaceAll(" ").trim();
    }

    private static String unescape(String text) {
        return text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&");
    }

    private String signature(ExecutableElement method) {
        StringJoiner parameters = new StringJoiner(",", "(", ")");
        for (VariableElement parameter : method.getParameters()) {
            parameters.add(typeName(processingEnv.getTypeUtils().erasure(parameter.asType())));
        }
        return method.getSimpleName() + parameters.toString();
    }

    /**
     * The same as {@link Class#getTypeName()} would give.
     */
    private String typeName(TypeMirror type) {
        if (type instanceof ArrayType array) {
            return typeName(array.getComponentType()) + "[]";
        }
        if (type instanceof DeclaredType declared) {
            return processingEnv.getElementUtils().getBinaryName((TypeElement) declared.asElement()).toString();
        }
        return type.toString();
    }
}
