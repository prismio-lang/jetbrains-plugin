package io.prismio.template;

import com.intellij.codeInsight.template.TemplateActionContext;
import com.intellij.codeInsight.template.TemplateContextType;
import io.prismio.PrismioLanguage;
import java.util.regex.Pattern;

/**
 * Where the live templates apply: Prismio source, except in the name after a {@code .} or {@code @} and on an import
 * line. A member position is the server's to complete ({@code matcho} after {@code s.ma} is a name the value does not
 * have), the {@code derive} template writes its own {@code @}, and an import line names modules.
 */
public final class PrismioTemplateContext extends TemplateContextType {

  private static final Pattern IMPORT_LINE = Pattern.compile("\\s*(import|from)\\s.*");

  public PrismioTemplateContext() {
    super("Prismio");
  }

  @Override
  public boolean isInContext(TemplateActionContext context) {
    if (!context.getFile().getLanguage().is(PrismioLanguage.INSTANCE)) {
      return false;
    }
    return appliesAt(context.getFile().getViewProvider().getContents(), context.getStartOffset());
  }

  /** Whether a template belongs where the word ending at {@code offset} starts. Only that line is read. */
  private static boolean appliesAt(CharSequence text, int offset) {
    int end = Math.min(offset, text.length());
    int start = end;
    while (start > 0 && text.charAt(start - 1) != '\n') {
      start--;
    }
    String line = text.subSequence(start, end).toString();
    if (line.endsWith("@") || IMPORT_LINE.matcher(line).matches()) {
      return false;
    }
    int at = line.length();
    while (at > 0 && Character.isUnicodeIdentifierPart(line.charAt(at - 1))) {
      at--;
    }
    String before = line.substring(0, at).stripTrailing();
    return !before.endsWith(".") && !before.endsWith("@");
  }
}
