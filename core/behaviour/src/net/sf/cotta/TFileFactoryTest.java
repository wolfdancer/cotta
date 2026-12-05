package net.sf.cotta;

import net.sf.cotta.memory.InMemoryFileSystem;
import net.sf.cotta.physical.PhysicalFileSystemTestCase;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;

public class TFileFactoryTest extends PhysicalFileSystemTestCase {

  public void testEncodingForConstructor() {
    TFileFactory factory = new TFileFactory(new InMemoryFileSystem());
    ensure.that(factory.defaultEncoding()).isNotEmpty();

    TFileFactory factoryWithEncoding = new TFileFactory(new InMemoryFileSystem(), "encoding");
    ensure.that(factoryWithEncoding.defaultEncoding()).eq("encoding");
  }

  public void testNotLoadFromAnHttpUrl() throws Exception {
    final URL url = new URL("http://cotta.sourceforge.net");
    ensure.that(TFileFactory.canConvertUrl(url)).eq(false);
  }

  public void testFailConvertingFromHttpUrl() throws Exception {
    final URL url = new URL("http://cotta.sourceforge.net");
    ensure.code(() -> TFileFactory.fileFromUrl(url)).throwsException(IllegalArgumentException.class);
  }

  public void testSupportFileUrl() throws Exception {
    File file = new File("/tmp/directory/file.txt");
    URL url = file.toURI().toURL();
    ensure.that(TFileFactory.canConvertUrl(url)).eq(true);
  }

  public void testConvertFromFileUrl() throws Exception {
    File file = new File("/tmp/directory/file.txt");
    URL url = file.toURI().toURL();
    TFile tfile = TFileFactory.fileFromUrl(url);
    ensure.that("file.txt").eq(tfile.name());
  }

  // JUnit's classes come from a jar on every Java version. JDK classes such as
  // String do so only up to Java 8; from Java 9 on they load from jrt:/ URLs.
  private static final Class<?> CLASS_IN_JAR = junit.framework.TestCase.class;

  private URL classInJarUrl() {
    return getClass().getResource("/" + CLASS_IN_JAR.getName().replace('.', '/') + ".class");
  }

  public void testSupportJarUrl() {
    final URL url = classInJarUrl();
    ensure.that(TFileFactory.canConvertUrl(url)).eq(true);
  }

  public void testLoadTFileFromResourceUrl() {
    //Given
    URL url = classInJarUrl();
    //When
    TFile file = TFileFactory.fileFromUrl(url);
    //Ensure
    ensure.that(file.extname()).eq("jar");
    ensure.that(file.basename().startsWith("junit")).eq(true);
    ensure.that(file.exists()).eq(true);
  }

  public void testHandleResourceUrlWithSpaceInIt() throws MalformedURLException {
    //Given
    URL url = classInJarUrl();
    int index = url.getFile().indexOf('!');
    ensure.that(url.getFile()).contains("!");
    URL urlWithSpaceInJarFilePath = new URL(url.getProtocol(), url.getHost(), url.getPort(),
        "file://C:/Documents and Settings/user/.m2/repository/selenium/selenium.jar" + url.getFile().substring(index));
    //When
    TFile file = TFileFactory.fileFromUrl(urlWithSpaceInJarFilePath);
    //Ensure
    ensure.that(file.name()).eq("selenium.jar");
  }

  public void testDecodeEveryEscapedCharacterInAFileUrl() throws Exception {
    File file = File.createTempFile("cotta 100%#", ".txt");
    try {
      URL url = file.toURI().toURL();
      ensure.that(url.toExternalForm()).contains("%25");
      ensure.that(TFileFactory.fileFromUrl(url).exists()).eq(true);
    } finally {
      file.delete();
    }
  }

  public void testDecodeEveryEscapedCharacterInAJarUrl() throws Exception {
    File jar = File.createTempFile("cotta 100%#", ".jar");
    try {
      URL url = new URL("jar:" + jar.toURI().toURL().toExternalForm() + "!/entry.txt");
      TFile file = TFileFactory.fileFromUrl(url);
      ensure.that(file.name()).eq(jar.getName());
      ensure.that(file.exists()).eq(true);
    } finally {
      jar.delete();
    }
  }

  public void testCreateTFileDirectlyFromJavaFile() throws Exception {
    //Given
    TFile file = new TFileFactory(fileSystem()).dir("tmp").file("content.txt");
    file.save("content");
    //When
    TFile actual = TFileFactory.physicalFile(new File("tmp", "content.txt"));
    //Ensure
    ensure.that(actual.load()).eq("content");
  }

  public void testCreateTDirectoryDirectlyFromJavaFile() throws TIoException {
    //Given
    TDirectory directory = new TFileFactory(fileSystem()).dir("tmp").dir("child");
    directory.ensureExists();
    //When
    TDirectory actual = TFileFactory.physicalDir(new File("tmp", "child"));
    //Ensure
    ensure.that(actual.exists()).eq(true);
  }

  public void testStaticPhysicalFactoryMethod() {
    TFileFactory physical = TFileFactory.physical();
    ensure.that(physical).sameAs(TFileFactory.physical());
  }

  public void testInMemoryFactoryMethod() {
    TFileFactory inMemory = TFileFactory.inMemory();
    ensure.that(inMemory.getFileSystem()).isA(InMemoryFileSystem.class);
  }
}
