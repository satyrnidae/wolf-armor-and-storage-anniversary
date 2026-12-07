// Turns the raw text of a Javadoc comment into the plain text of a YAML comment.
package dev.satyrn.wolfarmor.config.processor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class JavadocText {
	private static final Pattern INLINE = Pattern.compile("\\{@(code|literal|link|linkplain|value)\\s*([^}]*)}");
	private static final Pattern PARAGRAPH = Pattern.compile("(?i)<p\\s*/?>");
	private static final Pattern TAG = Pattern.compile("</?[a-zA-Z!][^>]*>");
	private static final Pattern PARAGRAPH_BREAK = Pattern.compile("(\\s*\u0001\\s*)+");
	private static final char PROTECT = '\u0000';

	private JavadocText() {
	}

	/**
	 * Cleans a Javadoc text. Inline tags become their text. A paragraph tag becomes a blank line. Other HTML and the
	 * block tags are removed. Runs of white space become 1 space.
	 */
	static String clean(String doc) {
		StringBuilder body = new StringBuilder();
		for (String line : doc.split("\n", -1)) {
			if (line.strip().startsWith("@")) {
				break;
			}
			body.append(line).append('\n');
		}
		// The text of an inline tag is protected, so the HTML rules do not change it.
		List<String> protectedText = new ArrayList<>();
		Matcher matcher = INLINE.matcher(body);
		StringBuilder text = new StringBuilder();
		while (matcher.find()) {
			protectedText.add(inline(matcher.group(1), matcher.group(2)));
			String token = PROTECT + String.valueOf(protectedText.size() - 1) + PROTECT;
			matcher.appendReplacement(text, Matcher.quoteReplacement(token));
		}
		matcher.appendTail(text);
		String result = PARAGRAPH.matcher(text).replaceAll("\u0001");
		result = TAG.matcher(result).replaceAll("");
		result = result.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
			.replace("&nbsp;", " ").replace("&amp;", "&");
		result = result.replaceAll("\\s+", " ");
		result = PARAGRAPH_BREAK.matcher(result).replaceAll("\n\n");
		for (int i = 0; i < protectedText.size(); i++) {
			result = result.replace(PROTECT + String.valueOf(i) + PROTECT, protectedText.get(i));
		}
		return result.strip();
	}

	private static String inline(String tag, String argument) {
		String text = argument.strip();
		if (!tag.startsWith("link")) {
			return text;
		}
		String[] parts = text.split("\\s+", 2);
		if (parts.length == 2) {
			return parts[1];
		}
		int hash = parts[0].lastIndexOf('#');
		return hash >= 0 ? parts[0].substring(hash + 1) : parts[0];
	}
}
