package io.prismio.ums;

import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.Annotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.psi.PsiElement;
import org.jetbrains.annotations.NotNull;

/**
 * Semantic colours for a manifest.
 *
 * <p>The lexer emits a plain identifier for every name in a manifest, because UMS has no keywords. This colours each
 * by its position: an outer block, a block inside it, a key, a call, a declared constant, a bare value.
 *
 * <p>A value the compiler would refuse -- {@code runtime = "yes"}, a host outside {@code .prismio/} -- and a name it
 * does not recognise are not judged here: the language server publishes the compiler's own {@code UMS####} diagnostics
 * for the manifest, which cannot drift from what the build accepts.
 */
public final class UmsAnnotator implements Annotator {

  @Override
  public void annotate(@NotNull PsiElement element, @NotNull AnnotationHolder holder) {
    if (element.getNode() != null && UmsTypes.STRING.equals(element.getNode().getElementType())) {
      annotateInterpolations(element, holder);
      return;
    }
    UmsContext context = UmsContext.of(element);
    if (context == null) {
      return;
    }

    holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
        .range(element)
        .textAttributes(colourFor(context))
        .create();
  }

  /**
   * {@code ${NAME}} and {@code $$} inside a string, as {@code umsResolveConstants} reads them: a {@code $}
   * followed by anything else is plain text and is left alone. An interpolation that is never closed is
   * the compiler's to report ({@code UMS1208}).
   */
  private static void annotateInterpolations(PsiElement string, AnnotationHolder holder) {
    String text = string.getText();
    int base = string.getTextRange().getStartOffset();
    for (int i = 0; i + 1 < text.length(); i++) {
      if (text.charAt(i) != '$') {
        continue;
      }
      char next = text.charAt(i + 1);
      int end = -1;
      TextAttributesKey key = null;
      if (next == '$') {
        end = i + 2;
        key = UmsSyntaxHighlighter.ESCAPE;
      } else if (next == '{') {
        int close = text.indexOf('}', i + 2);
        if (close >= 0) {
          end = close + 1;
          key = UmsSyntaxHighlighter.INTERPOLATION;
        }
      }
      if (key != null) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .range(new com.intellij.openapi.util.TextRange(base + i, base + end))
            .textAttributes(key)
            .create();
        i = end - 1;
      }
    }
  }

  /**
   * By where the word stands, not by a list of known words: a manifest newer than the plugin keeps its colours, and
   * what the compiler refuses is the server's diagnostic to draw.
   */
  private static TextAttributesKey colourFor(UmsContext context) {
    return switch (context.role) {
      case BLOCK -> context.path.isEmpty() ? UmsSyntaxHighlighter.SECTION : UmsSyntaxHighlighter.BLOCK;
      case KEY -> UmsSyntaxHighlighter.KEY;
      case CALL -> UmsSyntaxHighlighter.CALL;
      case ARGS -> UmsSyntaxHighlighter.BOOLEAN;
      case KEYWORD -> UmsSyntaxHighlighter.KEYWORD;
      case DECLARATION, REFERENCE -> UmsSyntaxHighlighter.CONSTANT;
      case VALUE -> UmsSyntaxHighlighter.ENUM_VALUE;
    };
  }
}
