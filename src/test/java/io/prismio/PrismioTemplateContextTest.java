package io.prismio;

import com.intellij.codeInsight.template.TemplateActionContext;
import com.intellij.codeInsight.template.impl.TemplateImpl;
import com.intellij.codeInsight.template.impl.TemplateManagerImpl;
import com.intellij.codeInsight.template.impl.TemplateSettings;
import java.util.List;

/**
 * The live templates as the IDE sees them. {@link PrismioLiveTemplatesTest} reads the template file itself, so it
 * passed while the plugin descriptor registered neither the file nor its context and no template existed in the IDE.
 */
public class PrismioTemplateContextTest extends PrismioPlatformTestCase {

  public void testTheTemplatesAreRegistered() {
    for (String name : List.of("main", "fn", "derive", "ifsome", "matcho", "named")) {
      assertNotNull("no template " + name, TemplateSettings.getInstance().getTemplate(name, "Prismio"));
    }
  }

  public void testATemplateAppliesToAStatementButNotToAMemberATagOrAnImport() {
    assertContainsElements(applicable("fn main() {\n  mat<caret>\n}\n"), "matcho");
    assertContainsElements(applicable("// ends in a dot.\nmat<caret>\n"), "matcho");
    assertDoesntContain(applicable("fn main() {\n  s.mat<caret>\n}\n"), "matcho");
    assertDoesntContain(applicable("fn main() {\n  s\n    .mat<caret>\n}\n"), "matcho");
    assertEmpty(applicable("fn main() {\n  s.<caret>\n}\n"));
    assertEmpty(applicable("@der<caret>\nstruct P { a: Int }\n"));
    assertEmpty(applicable("import std.io\nimport ma<caret>\n"));
  }

  private List<String> applicable(String text) {
    myFixture.configureByText(PrismioFileType.INSTANCE, text);
    return TemplateManagerImpl.listApplicableTemplates(
            TemplateActionContext.expanding(myFixture.getFile(), myFixture.getEditor()))
        .stream()
        .map(TemplateImpl::getKey)
        .toList();
  }
}
