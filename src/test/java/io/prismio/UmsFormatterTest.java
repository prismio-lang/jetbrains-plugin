package io.prismio;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.psi.PsiFile;
import com.intellij.psi.codeStyle.CodeStyleManager;
import io.prismio.ums.UmsFileType;

/** The manifest indenter that answers when no language server does. */
public class UmsFormatterTest extends PrismioPlatformTestCase {

  private String reformat(String source) {
    PsiFile file = myFixture.configureByText(UmsFileType.INSTANCE, source);
    WriteCommandAction.runWriteCommandAction(getProject(), (Runnable) () ->
        CodeStyleManager.getInstance(getProject()).reformat(file));
    return file.getText();
  }

  /** A list or an argument list written over several lines is indented inside its brackets, not at the block's edge. */
  public void testListsAndArgumentsAreIndentedInsideTheirBrackets() {
    String expected = """
        project {
            authors = [
                "A"
            ]
        }

        commands {
            command("dist") {
                run(
                    "tools/package.py",
                    "--out"
                )
            }
        }
        """;
    assertEquals(expected, reformat(expected.replaceAll("(?m)^ +", "")));
    assertEquals(expected, reformat(expected));
  }

  /** Two brackets opened on one line are one step in. */
  public void testBracketsOpenedTogetherAreOneLevel() {
    String expected = """
        targets {
            native(source([
                "a.c"
            ]))
        }
        """;
    assertEquals(expected, reformat(expected.replaceAll("(?m)^ +", "")));
  }
}
