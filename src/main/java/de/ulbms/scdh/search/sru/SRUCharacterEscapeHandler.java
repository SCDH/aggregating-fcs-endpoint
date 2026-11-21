package de.ulbms.scdh.search.sru;

import java.io.IOException;
import java.io.Writer;
import org.glassfish.jaxb.core.marshaller.CharacterEscapeHandler;

/**
 * This is a JAXB character escape handler, that escapes everything, but the configured highlighting tags
 * <code>pre</code> and <code>post</code> passed into the constructor.
 * the constructor.<p/>
 *
 * This is currently NOT used, because it must be considered to brittle.
 */
public class SRUCharacterEscapeHandler implements CharacterEscapeHandler {

	private final String pre;
	private final String post;

	private final int preLen;
	private final int postLen;

	/**
	 * Creates a new {@link SRUCharacterEscapeHandler}.
	 * @param pre - the opening tag (with triangles) used for highlighting, e.g. <code>&lt;hits:Hit&gt;</code>
	 * @param post - the closing tag (with triangles) used for highlighting, e.g. <code>&lt;/hits:Hit&gt;</code>
	 */
	public SRUCharacterEscapeHandler(String pre, String post) {
		this.pre = pre;
		this.post = post;
		this.preLen = pre.length();
		this.postLen = post.length();
	}

	@Override
	public void escape(char[] ch, int start, int length, boolean isAttVal, Writer out) throws IOException {
		// out.write(ch, start, length); // let everything pass through - too risky!
		int end = start + length;
		int i = start;
		while (i < end) {
			// keep well-known tags from highlighting
			if (!isAttVal) {
				if (matches(ch, i, end, pre)) {
					out.write(pre);
					i += preLen;
					continue;
				}
				if (matches(ch, i, end, post)) {
					out.write(post);
					i += postLen;
					continue;
				}
			}

			// escape everything else
			char c = ch[i];
			switch (c) {
				case '&' -> out.write("&amp;");
				case '<' -> out.write("&lt;");
				case '>' -> out.write("&gt;");
				case '"' -> {
					if (isAttVal) out.write("&quot;");
					else out.write('"');
				}
				case '\r' -> out.write("&#xD;");
				case '\n' -> {
					if (isAttVal) out.write("&#xA;");
					else out.write('\n');
				}
				case '\t' -> {
					if (isAttVal) out.write("&#x9;");
					else out.write('\t');
				}
				default -> out.write(c);
			}
			i++;
		}
	}

	private boolean matches(char[] ch, int pos, int end, String target) {
		int len = target.length();
		if (pos + len > end) {
			return false;
		}
		for (int j = 0; j < len; j++) {
			if (ch[pos + j] != target.charAt(j)) {
				return false;
			}
		}
		return true;
	}
}
