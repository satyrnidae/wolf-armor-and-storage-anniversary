// Reads the Javadoc of each option field at compile time and writes it to a properties resource for each config class.
// The serializer reads the resource at run time, because Javadoc is not in the class files. A field with no Javadoc
// needs a YamlComment annotation. If it has neither, the compile fails.
package dev.satyrn.wolfarmor.config.processor;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.StandardLocation;

@SupportedAnnotationTypes(ConfigCommentProcessor.OPTION)
public final class ConfigCommentProcessor extends AbstractProcessor {
	static final String OPTION = "dev.satyrn.wolfarmor.config.yaml.ConfigOption";
	static final String FALLBACK = "dev.satyrn.wolfarmor.config.yaml.YamlComment";
	static final String COMMENT_DIR = "META-INF/wolfarmor/comments/";

	@Override
	public SourceVersion getSupportedSourceVersion() {
		return SourceVersion.latestSupported();
	}

	@Override
	public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
		Map<TypeElement, Map<String, String>> comments = new TreeMap<>((a, b) ->
			processingEnv.getElementUtils().getBinaryName(a).toString()
				.compareTo(processingEnv.getElementUtils().getBinaryName(b).toString()));
		for (TypeElement annotation : annotations) {
			for (Element field : round.getElementsAnnotatedWith(annotation)) {
				if (field.getKind() != ElementKind.FIELD) {
					continue;
				}
				String doc = processingEnv.getElementUtils().getDocComment(field);
				String text = doc == null ? "" : JavadocText.clean(doc);
				if (!text.isEmpty()) {
					comments.computeIfAbsent((TypeElement) field.getEnclosingElement(), type -> new TreeMap<>())
						.put(field.getSimpleName().toString(), text);
				} else if (!hasFallback(field)) {
					processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
						"The option " + field.getSimpleName() + " has no Javadoc and no YamlComment annotation.", field);
				}
			}
		}
		comments.forEach(this::write);
		return false;
	}

	private static boolean hasFallback(Element field) {
		for (AnnotationMirror mirror : field.getAnnotationMirrors()) {
			if (((TypeElement) mirror.getAnnotationType().asElement()).getQualifiedName().contentEquals(FALLBACK)) {
				return true;
			}
		}
		return false;
	}

	private void write(TypeElement type, Map<String, String> comments) {
		String name = COMMENT_DIR + processingEnv.getElementUtils().getBinaryName(type) + ".properties";
		StringBuilder out = new StringBuilder("# Written by ConfigCommentProcessor from the Javadoc of the options.\n");
		comments.forEach((field, text) -> out.append(field).append('=').append(escape(text)).append('\n'));
		try {
			FileObject file = processingEnv.getFiler().createResource(StandardLocation.CLASS_OUTPUT, "", name, type);
			try (OutputStream stream = file.openOutputStream()) {
				stream.write(out.toString().getBytes(StandardCharsets.UTF_8));
			}
		} catch (IOException e) {
			processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR,
				"The comment resource " + name + " was not written: " + e.getMessage(), type);
		}
	}

	/** Escapes a value for a properties file. The file is read as UTF-8, so other characters stay as they are. */
	static String escape(String text) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
				case '\\' -> out.append("\\\\");
				case '\n' -> out.append("\\n");
				case '\r' -> out.append("\\r");
				case '\t' -> out.append("\\t");
				case ' ' -> out.append(i == 0 ? "\\ " : " ");
				default -> out.append(c);
			}
		}
		return out.toString();
	}
}
