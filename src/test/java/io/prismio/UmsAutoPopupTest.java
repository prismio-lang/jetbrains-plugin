package io.prismio;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import io.prismio.handler.PrismioTypedHandler;
import org.junit.Test;

/** Where typing a space in a manifest opens completion by itself. */
public class UmsAutoPopupTest {

  private static boolean opensAfter(String text) {
    return PrismioTypedHandler.followsEquals(text, text.length());
  }

  @Test
  public void opensWhereAValueIsAboutToBeWritten() {
    assertTrue(opensAfter("    optimization ="));
    assertTrue(opensAfter("    defaultProfile = "));
  }

  @Test
  public void staysClosedElsewhere() {
    assertFalse(opensAfter(""));
    assertFalse(opensAfter("profiles"));
    assertFalse(opensAfter("optimization = none"));
  }
}
