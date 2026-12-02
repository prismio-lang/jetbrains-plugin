package io.prismio.ums;

import com.intellij.formatting.Alignment;
import com.intellij.formatting.Block;
import com.intellij.formatting.ChildAttributes;
import com.intellij.formatting.Indent;
import com.intellij.formatting.Spacing;
import com.intellij.formatting.SpacingBuilder;
import com.intellij.formatting.Wrap;
import com.intellij.formatting.WrapType;
import com.intellij.lang.ASTNode;
import com.intellij.psi.TokenType;
import com.intellij.psi.codeStyle.CodeStyleSettings;
import com.intellij.psi.formatter.common.AbstractBlock;
import com.intellij.psi.tree.IElementType;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Manifest formatting without a language server: four spaces per open bracket
 * level, and the spacing a manifest is conventionally written with. With a server
 * Reformat Code is {@code prismio fmt}'s.
 *
 * <p>A level is a line that opens a {@code {}}, {@code (} or {@code [} and does not
 * close it: {@code run([} opens one, not two. A closer that begins its line sits
 * where the line that opened it does. Counted from the tokens, because the PSI here
 * is a flat list.
 */
final class UmsBlock extends AbstractBlock {

  private static final int INDENT_SIZE = 4;

  private final CodeStyleSettings settings;
  private final SpacingBuilder spacingBuilder;
  private final int indentLevel;

  UmsBlock(@NotNull ASTNode node, @Nullable Wrap wrap, @Nullable Alignment alignment,
      CodeStyleSettings settings) {
    this(node, wrap, alignment, settings, 0);
  }

  private UmsBlock(@NotNull ASTNode node, @Nullable Wrap wrap, @Nullable Alignment alignment,
      CodeStyleSettings settings, int indentLevel) {
    super(node, wrap, alignment);
    this.settings = settings;
    this.spacingBuilder = createSpacingBuilder(settings);
    this.indentLevel = indentLevel;
  }

  private static SpacingBuilder createSpacingBuilder(CodeStyleSettings settings) {
    return new SpacingBuilder(settings, UmsLanguage.INSTANCE)
        // `name = value`, never `name=value`.
        .around(UmsTypes.EQUAL).spaces(1)
        // `executable("app")`, never `executable ("app")` or `( "app" )`.
        .before(UmsTypes.LEFT_PAREN).spaceIf(false)
        .after(UmsTypes.LEFT_PAREN).spaceIf(false)
        .before(UmsTypes.RIGHT_PAREN).spaceIf(false)
        .before(UmsTypes.COMMA).spaceIf(false)
        .after(UmsTypes.COMMA).spaces(1)
        .before(UmsTypes.SEMICOLON).spaceIf(false)
        // `targets {`, with the brace on the same line as the name that opens it.
        .before(UmsTypes.LEFT_BRACE).spaces(1)
        .after(UmsTypes.LEFT_BRACKET).spaceIf(false)
        .before(UmsTypes.RIGHT_BRACKET).spaceIf(false);
  }

  @Override
  protected List<Block> buildChildren() {
    List<Block> blocks = new ArrayList<>();
    Levels levels = new Levels();
    for (ASTNode child = myNode.getFirstChildNode(); child != null; child = child.getTreeNext()) {
      if (child.getElementType() == TokenType.WHITE_SPACE) {
        levels.skip(child.getText());
      } else if (child.getTextLength() > 0) {
        blocks.add(new UmsBlock(child, Wrap.createWrap(WrapType.NONE, false), null,
            settings, levels.read(child.getElementType())));
      }
    }
    return blocks;
  }

  /** The brackets open at a point of the file, each with the line it was opened on. */
  private static final class Levels {
    private final List<Integer> open = new ArrayList<>();
    private int line;

    void skip(CharSequence space) {
      for (int i = 0; i < space.length(); i++) {
        if (space.charAt(i) == '\n') {
          line++;
        }
      }
    }

    /** The level a line beginning with this token is indented to; the token is then taken into account. */
    int read(IElementType type) {
      boolean closes = UmsTypes.RIGHT_BRACE.equals(type) || UmsTypes.RIGHT_PAREN.equals(type)
          || UmsTypes.RIGHT_BRACKET.equals(type);
      int level = current();
      if (closes && !open.isEmpty()) {
        // A closer sits where the line of its opener does, whatever else that line opened.
        int openedOn = open.remove(open.size() - 1);
        level = (int) open.stream().filter(at -> at != openedOn).distinct().count();
      }
      if (UmsTypes.LEFT_BRACE.equals(type) || UmsTypes.LEFT_PAREN.equals(type) || UmsTypes.LEFT_BRACKET.equals(type)) {
        open.add(line);
      }
      return level;
    }

    int current() {
      return (int) open.stream().distinct().count();
    }
  }

  @Override
  public Indent getIndent() {
    return indentLevel > 0 ? Indent.getSpaceIndent(indentLevel * INDENT_SIZE)
                           : Indent.getNoneIndent();
  }

  @Override
  public @Nullable Spacing getSpacing(@Nullable Block child1, @NotNull Block child2) {
    return spacingBuilder.getSpacing(this, child1, child2);
  }

  @Override
  public boolean isLeaf() {
    return myNode.getFirstChildNode() == null;
  }

  @Override
  public @NotNull ChildAttributes getChildAttributes(int newChildIndex) {
    List<Block> children = getSubBlocks();
    Levels levels = new Levels();
    ASTNode child = myNode.getFirstChildNode();
    for (int i = 0; child != null && i < newChildIndex && i < children.size(); child = child.getTreeNext()) {
      if (child.getElementType() == TokenType.WHITE_SPACE) {
        levels.skip(child.getText());
      } else if (child.getTextLength() > 0) {
        levels.read(child.getElementType());
        i++;
      }
    }
    int depth = levels.current();
    return new ChildAttributes(
        depth > 0 ? Indent.getSpaceIndent(depth * INDENT_SIZE) : Indent.getNoneIndent(), null);
  }
}
