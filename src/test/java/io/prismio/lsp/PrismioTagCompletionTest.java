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
 * Completion of a tag through the platform's own client. The server answering {@code derive} is not enough: the IDE
 * filters the list by what it takes the typed prefix to be, and the plugin lexes {@code @de} as one token. Needs a
 * compiler with {@code dump-tags} in {@code -Dprismio.compiler}; without one the test returns.
 */
public class PrismioTagCompletionTest extends BasePlatformTestCase {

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

  public void testATypedTagPrefixCompletes() throws Exception {
    String compiler = System.getProperty("prismio.compiler");
    if (compiler == null || !hasTags(compiler)) {
      return;
    }
    PrismioProjectSettings.State settings = PrismioProjectSettings.getInstance(getProject()).getState();
    settings.compilerPath = compiler;
    settings.useLanguageServer = true;
    myFixture.configureByText(PrismioFileType.INSTANCE, "@der<caret>\nstruct P { a: Int }\n");

    long deadline = System.currentTimeMillis() + 60_000;
    // In some runs of the whole suite the platform does not act on the file being opened until the test is over (the
    // IDE log shows the server starting during teardown), so the client is asked to start, as the plugin asks after a
    // settings change, and asked again while nothing has been offered.
    long ask = System.currentTimeMillis() + 2_000;
    List<String> offered = null;
    while (System.currentTimeMillis() < deadline) {
      if (System.currentTimeMillis() > ask) {
        LookupManager.getInstance(getProject()).hideActiveLookup();
        LspClientManager.getInstance(getProject()).stopAndRestartClientsIfNeeded(PrismioLspIntegrationProvider.class);
        ask = System.currentTimeMillis() + 10_000;
      } else {
        Object[] items = myFixture.completeBasic();
        if (items == null) {
          // One candidate: the platform inserted it.
          if (myFixture.getEditor().getDocument().getText().startsWith("@derive")) {
            return;
          }
        } else {
          offered = myFixture.getLookupElementStrings();
          if (offered != null && offered.contains("derive")) {
            return;
          }
        }
      }
      PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
      Thread.sleep(250);
    }
    fail("`@der` never completed to `derive`; offered " + offered + ", text: " + myFixture.getEditor().getDocument().getText());
  }

  private static boolean hasTags(String compiler) throws Exception {
    ProcessBuilder builder = new ProcessBuilder(compiler, "dump-tags");
    builder.environment().put("PRISMIO_INTERNAL_HOSTED", "1");
    builder.redirectError(ProcessBuilder.Redirect.DISCARD);
    Process process = builder.start();
    String out = new String(process.getInputStream().readAllBytes());
    return process.waitFor() == 0 && out.startsWith("deprecated\t");
  }
}
