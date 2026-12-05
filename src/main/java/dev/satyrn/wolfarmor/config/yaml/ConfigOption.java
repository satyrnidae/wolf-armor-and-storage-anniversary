// Marks a field as an option in a config file. The field must be public, static and not final. Its type must be
// boolean, int, long, double, String or an enum.
package dev.satyrn.wolfarmor.config.yaml;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigOption {
	/** The key in the file. An empty value means the snake case form of the field name. */
	String key() default "";
}
