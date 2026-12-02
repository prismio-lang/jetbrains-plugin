package io.prismio.lsp;

import com.intellij.codeInsight.lookup.LookupManager;
import com.intellij.platform.lsp.api.LspClientManager;
import com.intellij.testFramework.LightProjectDescriptor;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import io.prismio.PrismioFileType;
import io.prismio.toolchain.PrismioProjectSettings;
import java.util.List;

/**
 * Completion of a method through the platform's own client. The server withholds the opt-in methods from a bare dot and
 * marks the list incomplete, so the IDE has to ask again as the name is typed, and accepting one has to add its import.
 * Needs the 0.3.0 compiler in {@code -Dprismio.compiler}; without one the test returns.
 */
public class PrismioMemberCompletionTest extends BasePlatformTestCase {

  private static final LightProjectDescriptor OWN_PROJECT = new LightProjectDescriptor();

  @Override
  protected LightProjectDescriptor getProjectDescriptor() {
    return OWN_PROJECT;
  }

  @Override
  protected void tearDown() throws Exception {
    try {
      LspClientManager.getInstance(getProject()).stopClients(PrismioLspIntegrationProvider.class);
    } finally {
      super.tearDown();
    }
  }

  public void testTypingAfterABareDotAsksForTheWithheldMethods() throws Exception {
    String compiler = System.getProperty("prismio.compiler");
    if (compiler == null || !PrismioTagCompletionTest.hasTags(compiler)) {
      return;
    }
    PrismioProjectSettings.State settings = PrismioProjectSettings.getInstance(getProject()).getState();
    settings.compilerPath = compiler;
    settings.useLanguageServer = true;
    myFixture.configureByText(PrismioFileType.INSTANCE, "fn main() {\n  let s = \"abc\".clone()\n  s.<caret>\n}\n");

    long deadline = System.currentTimeMillis() + 60_000;
    long ask = System.currentTimeMillis() + 2_000;
    List<String> offered = null;
    while (System.currentTimeMillis() < deadline) {
      if (System.currentTimeMillis() > ask) {
        LookupManager.getInstance(getProject()).hideActiveLookup();
        LspClientManager.getInstance(getProject()).stopAndRestartClientsIfNeeded(PrismioLspIntegrationProvider.class);
        ask = System.currentTimeMillis() + 10_000;
      } else {
        myFixture.completeBasic();
        offered = myFixture.getLookupElementStrings();
        if (named(offered, "trim") != null) {
          break;
        }
      }
      PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
      Thread.sleep(250);
    }
    assertNotNull("the bare dot never offered `trim`: " + offered, named(offered, "trim"));
    assertNull("a bare dot offered a terminal colour: " + offered, named(offered, "red"));

    myFixture.type("re");
    deadline = System.currentTimeMillis() + 30_000;
    while (System.currentTimeMillis() < deadline) {
      PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
      offered = myFixture.getLookupElementStrings();
      String red = named(offered, "red");
      if (red != null) {
        for (var element : myFixture.getLookupElements()) {
          if (element.getLookupString().equals(red)) {
            myFixture.getLookup().setCurrentItem(element);
          }
        }
        myFixture.finishLookup(com.intellij.codeInsight.lookup.Lookup.NORMAL_SELECT_CHAR);
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
        String text = myFixture.getEditor().getDocument().getText();
        assertTrue("accepting `red` added no import: " + text, text.contains("import std.term"));
        assertTrue("accepting `red` did not call it: " + text, text.contains("s.red()"));
        return;
      }
      Thread.sleep(250);
    }
    fail("typing `re` never offered `red`; offered " + offered + ", text: " + myFixture.getEditor().getDocument().getText());
  }

  /** The lookup string of the method {@code name}, which carries its parentheses and placeholders, or null. */
  private static String named(List<String> offered, String name) {
    if (offered == null) {
      return null;
    }
    return offered.stream().filter(s -> s.equals(name) || s.startsWith(name + "(")).findFirst().orElse(null);
  }
}
