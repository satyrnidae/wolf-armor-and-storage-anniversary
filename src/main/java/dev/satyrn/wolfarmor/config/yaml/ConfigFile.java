// Marks a class that holds the options of one config file. The value is the file name without the extension.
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
}
