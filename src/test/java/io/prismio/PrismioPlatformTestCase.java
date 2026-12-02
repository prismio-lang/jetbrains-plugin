package io.prismio;

import com.intellij.platform.lsp.api.LspClientManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import io.prismio.lsp.PrismioLspIntegrationProvider;
import io.prismio.toolchain.PrismioProjectSettings;

/**
 * The base of every platform test that is not about a running server: the language server is off.
 *
 * <p>The setting is on by default and a project with no configured compiler finds the installed one, so a test that
 * merely opened a {@code .psm} file started whatever {@code prismio} this machine has. Reformat Code then went to that
 * server (`prismio fmt`, asynchronously), not to the formatter under test, and an answer could land in a later test:
 * the suite's results depended on what was installed and on timing. The setting is deliberately not put back: file-open
 * events are still queued during teardown, and one that read the restored value started the server in the shared light
 * project, where it stayed for the tests after it. A test that wants a server turns it on in a project of its own.
 */
public abstract class PrismioPlatformTestCase extends BasePlatformTestCase {

  @Override
  protected void setUp() throws Exception {
    super.setUp();
    PrismioProjectSettings.getInstance(getProject()).getState().useLanguageServer = false;
    LspClientManager.getInstance(getProject()).stopClients(PrismioLspIntegrationProvider.class);
  }
}
