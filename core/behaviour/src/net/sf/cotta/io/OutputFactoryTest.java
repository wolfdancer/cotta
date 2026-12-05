package net.sf.cotta.io;

import net.sf.cotta.TIoException;
import net.sf.cotta.test.assertion.CodeBlock;
import net.sf.cotta.TPath;
import net.sf.cotta.TestCase;
import org.jmock.Expectations;
import org.jmock.Mockery;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.Writer;

public class OutputFactoryTest extends TestCase {
  private Mockery context;

  public void beforeMethod() {
    context = new Mockery();
  }

  public void afterMethod() {
    context.assertIsSatisfied();
  }

  public void testCreateOutputStream() throws Exception {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final OutputStreamFactory factory = mockFactoryForOutput(output);
    ensure.that(new OutputFactory(factory, null).outputStream()).sameAs(output);
  }

  private OutputStreamFactory mockFactoryForOutput(final ByteArrayOutputStream output) throws TIoException {
    final OutputStreamFactory factory = context.mock(OutputStreamFactory.class);
    context.checking(new Expectations() {
      {
        oneOf(factory).outputStream();
        will(returnValue(output));
      }
    });
    return factory;
  }

  public void testCreateWriter() throws Exception {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final OutputStreamFactory OutputStreamFactory = mockFactoryForOutput(output);
    OutputFactory factory = new OutputFactory(OutputStreamFactory, null);
    Writer writer = factory.writer();
    writer.write("content".toCharArray());
    writer.close();
    ensure.that(output.toString()).eq("content");
  }

  public void testCreateWriterWithEncoding() throws Exception {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final OutputStreamFactory OutputStreamFactory = mockFactoryForOutput(output);
    OutputFactory factory = new OutputFactory(OutputStreamFactory, null);
    Writer writer = factory.writer("utf-8");
    writer.write("\u00c7\u00c9".toCharArray());
    writer.close();
    ensure.that(output.toString("utf-8")).eq("\u00c7\u00c9");
  }

  public void testCreateWriterUsingDefaultEncoding() throws Exception {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final OutputStreamFactory OutputStreamFactory = mockFactoryForOutput(output);
    OutputFactory factory = new OutputFactory(OutputStreamFactory, "utf-8");
    Writer writer = factory.writer();
    writer.write("\u00c7\u00c9".toCharArray());
    writer.close();
    ensure.that(output.toString("utf-8")).eq("\u00c7\u00c9");
  }

  public void testCreatePrintWriter() throws Exception {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final OutputStreamFactory OutputStreamFactory = mockFactoryForOutput(output);
    OutputFactory factory = new OutputFactory(OutputStreamFactory, null);
    PrintWriter printer = factory.printWriter();
    printer.print("number");
    printer.close();
    ensure.that(output.toString()).eq("number");
    context.assertIsSatisfied();
  }

  public void testPrintWriterUsesDefaultEncoding() throws Exception {
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    final OutputStreamFactory outputStreamFactory = mockFactoryForOutput(output);
    OutputFactory factory = new OutputFactory(outputStreamFactory, "UTF-16");
    PrintWriter printer = factory.printWriter();
    printer.print("\u00c7\u00c9");
    printer.close();
    ensure.that(output.toByteArray()).eq("\u00c7\u00c9".getBytes("UTF-16"));
    context.assertIsSatisfied();
  }


  public void testUnsupportedEncodingFailsBeforeOpeningTheStream() throws Exception {
    final OutputStreamFactory streamFactory = context.mock(OutputStreamFactory.class);
    context.checking(new Expectations() {
      {
        never(streamFactory).outputStream();
        allowing(streamFactory).path();
        will(returnValue(TPath.parse("/tmp/file.txt")));
      }
    });
    final OutputFactory factory = new OutputFactory(streamFactory, "no-such-encoding");
    ensure.code(new CodeBlock() {
      public void execute() throws Exception {
        factory.writer();
      }
    }).throwsException(TIoException.class).message().contains("no-such-encoding");
    ensure.code(new CodeBlock() {
      public void execute() throws Exception {
        factory.writer("not a name!");
      }
    }).throwsException(TIoException.class).message().contains("not a name!");
  }
}
