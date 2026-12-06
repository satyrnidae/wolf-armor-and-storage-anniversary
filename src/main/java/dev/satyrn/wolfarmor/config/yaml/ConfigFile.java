// Marks a class that holds the options of one config file or of one section of a config file. Classes with the same
// name write to the same file. Each class of a file has its own section.
package dev.satyrn.wolfarmor.config.yaml;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ConfigFile {
	/** The file name without the extension. The serializer adds {@code .yaml}. */
	String name();

	/** The key of the section in the file. An empty text puts the options at the top level of the file. */
	String section() default "";

	/** The comment above the section key. */
	String comment() default "";
}
