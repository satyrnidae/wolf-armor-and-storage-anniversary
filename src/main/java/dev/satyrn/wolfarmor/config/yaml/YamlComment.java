// The fallback comment of an option. The serializer uses it only if the field has no Javadoc.
package dev.satyrn.wolfarmor.config.yaml;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface YamlComment {
	/** The comment text. A blank line separates paragraphs. */
	String value();
}
