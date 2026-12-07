package dev.satyrn.wolfarmor.config.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ConfigCommentProcessorTest {
	/** The sample sources declare their own annotations, so the compile needs no class path. */
	private static final String ANNOTATIONS = """
			package dev.satyrn.wolfarmor.config.yaml;
			import java.lang.annotation.*;
			@Retention(RetentionPolicy.RUNTIME) public @interface ConfigOption { String key() default ""; }
			""";
	private static final String FALLBACK = """
			package dev.satyrn.wolfarmor.config.yaml;
			import java.lang.annotation.*;
			@Retention(RetentionPolicy.RUNTIME) public @interface YamlComment { String value(); }
			""";

	@TempDir
	Path out;

	private record Source(String name, String text) {
	}

	private static final class Text extends SimpleJavaFileObject {
		private final String text;

		Text(Source source) {
			super(URI.create("string:///" + source.name().replace('.', '/') + ".java"), Kind.SOURCE);
			this.text = source.text();
		}

		@Override
		public CharSequence getCharContent(boolean ignoreEncodingErrors) {
			return text;
		}
	}

	private DiagnosticCollector<JavaFileObject> compile(String sample) throws IOException {
		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
		try (StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
			files.setLocation(StandardLocation.CLASS_OUTPUT, List.of(out.toFile()));
			JavaCompiler.CompilationTask task = compiler.getTask(null, files, diagnostics, List.of("-proc:only"), null,
				List.of(new Text(new Source("dev.satyrn.wolfarmor.config.yaml.ConfigOption", ANNOTATIONS)),
					new Text(new Source("dev.satyrn.wolfarmor.config.yaml.YamlComment", FALLBACK)),
					new Text(new Source("sample.Sample", sample))));
			task.setProcessors(List.of(new ConfigCommentProcessor()));
			task.call();
		}
		return diagnostics;
	}

	private Properties resource(String binaryName) throws IOException {
		Path file = out.resolve("META-INF/wolfarmor/comments/" + binaryName + ".properties");
		assertTrue(Files.exists(file), "no resource " + file);
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			properties.load(reader);
		}
		return properties;
	}

	private static boolean hasError(DiagnosticCollector<JavaFileObject> diagnostics) {
		return diagnostics.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR);
	}

	@Test
	void javadocBecomesResource() throws IOException {
		DiagnosticCollector<JavaFileObject> diagnostics = compile("""
				package sample;
				import dev.satyrn.wolfarmor.config.yaml.*;
				public class Sample {
					/** Tamed wolves have hunger. A name shows the {@code hunger} value. */
					@ConfigOption public static boolean hunger = true;

					/**
					 * The first paragraph.
					 * It has two lines.
					 * <p>
					 * The second paragraph, see {@link Sample#hunger}.
					 *
					 * @since 1.0
					 */
					@ConfigOption public static int limit = 3;
				}
				""");
		assertFalse(hasError(diagnostics), diagnostics.getDiagnostics().toString());
		Properties properties = resource("sample.Sample");
		assertEquals("Tamed wolves have hunger. A name shows the hunger value.", properties.getProperty("hunger"));
		assertEquals("The first paragraph. It has two lines.\n\nThe second paragraph, see hunger.",
			properties.getProperty("limit"));
	}

	@Test
	void fieldWithOnlyTheAnnotationHasNoEntry() throws IOException {
		DiagnosticCollector<JavaFileObject> diagnostics = compile("""
				package sample;
				import dev.satyrn.wolfarmor.config.yaml.*;
				public class Sample {
					/** Has Javadoc. */
					@ConfigOption public static boolean a = true;
					@ConfigOption @YamlComment("Fallback text.") public static boolean b = true;
				}
				""");
		assertFalse(hasError(diagnostics), diagnostics.getDiagnostics().toString());
		Properties properties = resource("sample.Sample");
		assertEquals("Has Javadoc.", properties.getProperty("a"));
		assertNull(properties.getProperty("b"));
	}

	@Test
	void optionWithoutCommentIsACompileError() throws IOException {
		DiagnosticCollector<JavaFileObject> diagnostics = compile("""
				package sample;
				import dev.satyrn.wolfarmor.config.yaml.*;
				public class Sample {
					@ConfigOption public static boolean bare = true;
				}
				""");
		assertTrue(hasError(diagnostics));
	}

	@Test
	void nestedClassUsesTheBinaryName() throws IOException {
		DiagnosticCollector<JavaFileObject> diagnostics = compile("""
				package sample;
				import dev.satyrn.wolfarmor.config.yaml.*;
				public class Sample {
					public static class Inner {
						/** Inner text. */
						@ConfigOption public static boolean flag = true;
					}
				}
				""");
		assertFalse(hasError(diagnostics), diagnostics.getDiagnostics().toString());
		assertEquals("Inner text.", resource("sample.Sample$Inner").getProperty("flag"));
	}

	@Test
	void valueEscapingSurvivesTheRoundTrip() throws IOException {
		DiagnosticCollector<JavaFileObject> diagnostics = compile("""
				package sample;
				import dev.satyrn.wolfarmor.config.yaml.*;
				public class Sample {
					/** Uses a back\\slash, an = sign, and é letters. <p> Second. */
					@ConfigOption public static boolean flag = true;
				}
				""");
		assertFalse(hasError(diagnostics), diagnostics.getDiagnostics().toString());
		assertEquals("Uses a back\\slash, an = sign, and é letters.\n\nSecond.",
			resource("sample.Sample").getProperty("flag"));
	}

	@Test
	void cleanRules() {
		assertEquals("a b", JavadocText.clean(" a\n  b "));
		assertEquals("List<String> and x", JavadocText.clean("{@code List<String>} and {@literal x}"));
		assertEquals("b", JavadocText.clean("{@link A#b}"));
		assertEquals("label", JavadocText.clean("{@link A#b label}"));
		assertEquals("Foo", JavadocText.clean("{@link Foo}"));
		assertEquals("One.\n\nTwo.", JavadocText.clean("One.<p>Two."));
		assertEquals("Bold text", JavadocText.clean("<b>Bold</b> text"));
		assertEquals("1 < 2 & 3", JavadocText.clean("1 &lt; 2 &amp; 3"));
		assertEquals("Text.", JavadocText.clean("Text.\n@param x the x\n@see Foo"));
		assertEquals("", JavadocText.clean("@since 1.0"));
	}
}
