package net.sf.cotta.utils;

import net.sf.cotta.TestCase;
import net.sf.cotta.TDirectory;
import net.sf.cotta.TFile;
import net.sf.cotta.test.assertion.CodeBlock;

public class ClassPathEntryLocatorTest extends TestCase {
  public void testLocateClassInDirectory() throws Exception {
    TDirectory directory = new ClassPathEntryLocator(ClassPathEntryLocator.class).locateEntry().openAsDirectory();
    TFile file = directory.file("net/sf/cotta/utils/ClassPathEntryLocator.class");
    ensure.that(file.exists()).eq(true);
  }

  public void testLocateClassInJarFile() throws Exception {
    // JUnit comes from a jar on every Java version; JDK classes do not on Java 9+.
    TDirectory directory = new ClassPathEntryLocator(junit.framework.TestCase.class).locateEntry().openAsDirectory();
    ensure.that(directory.file("junit/framework/TestCase.class").exists()).eq(true);
  }

  public void testLocateResourc() throws Exception {
    TDirectory directory = new ClassPathEntryLocator("/test.zip").locateEntry().openAsDirectory();
    ensure.that(directory.file("test.zip").exists()).eq(true);
  }

  public void testRequireAbsolutePath() throws Exception {
    ensure.code(new CodeBlock() {
      public void execute() throws Exception {
        new ClassPathEntryLocator("relative/path/file.zip");
      }
    }).throwsException(IllegalArgumentException.class);
  }
}
