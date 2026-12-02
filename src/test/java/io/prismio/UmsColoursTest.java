package io.prismio;

import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import io.prismio.ums.UmsFileType;
import io.prismio.ums.UmsSyntaxHighlighter;
import java.util.ArrayList;
import java.util.List;

/** The colour of each kind of word in a manifest, as the editor's own highlighting gives it. */
public class UmsColoursTest extends PrismioPlatformTestCase {

  private static final String MANIFEST = """
      const VERSION = "1.0.0"

      profiles {
          debug {
              optimization = performance
              debugInfo = false
          }
      }

      targets {
          executable("app") {
              native {
                  source("a.c")
              }
              somethingNewer = VERSION
          }
      }
      """;

  public void testEveryKindOfWordHasItsOwnColour() {
    myFixture.configureByText(UmsFileType.INSTANCE, MANIFEST);
    List<HighlightInfo> infos = myFixture.doHighlighting();
    assertColour(infos, "const", UmsSyntaxHighlighter.KEYWORD);
    assertColour(infos, "profiles", UmsSyntaxHighlighter.SECTION);
    assertColour(infos, "targets", UmsSyntaxHighlighter.SECTION);
    assertColour(infos, "debug {", UmsSyntaxHighlighter.BLOCK);
    assertColour(infos, "executable", UmsSyntaxHighlighter.BLOCK);
    assertColour(infos, "native", UmsSyntaxHighlighter.BLOCK);
    assertColour(infos, "optimization", UmsSyntaxHighlighter.KEY);
    assertColour(infos, "performance", UmsSyntaxHighlighter.ENUM_VALUE);
    assertColour(infos, "source", UmsSyntaxHighlighter.CALL);
    // A key the plugin has never heard of is a key all the same; the server judges whether it exists.
    assertColour(infos, "somethingNewer", UmsSyntaxHighlighter.KEY);
    assertColour(infos, "VERSION\n", UmsSyntaxHighlighter.CONSTANT);
  }

  private static void assertColour(List<HighlightInfo> infos, String at, TextAttributesKey expected) {
    int start = at.equals("VERSION\n") ? MANIFEST.lastIndexOf(at) : MANIFEST.indexOf(at);
    List<TextAttributesKey> found = new ArrayList<>();
    for (HighlightInfo info : infos) {
      if (info.getStartOffset() == start && info.forcedTextAttributesKey != null) {
        found.add(info.forcedTextAttributesKey);
      }
    }
    assertEquals(at.trim(), List.of(expected), found);
  }
}
