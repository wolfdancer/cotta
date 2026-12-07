package net.sf.cotta.io;

import net.sf.cotta.TIoException;
import net.sf.cotta.TPath;
import net.sf.cotta.test.TestCase;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ResourceManagerTest extends TestCase {
  private final List<String> closed = new ArrayList<String>();

  public void testCloseEveryResourceEvenIfOneFailsToClose() throws Exception {
    Manager manager = new Manager();
    manager.registerResource(recording("first"));
    manager.registerResource(failing("second"));
    manager.registerResource(recording("third"));
    try {
      manager.run();
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      ensure.that(e.getCause().getMessage()).eq("second");
    }
    ensure.that(closed).eq(list("third", "first"));
  }

  public void testReportTheFirstCloseFailureWithTheOthersSuppressed() throws Exception {
    Manager manager = new Manager();
    manager.registerResource(failing("first"));
    manager.registerResource(failing("second"));
    try {
      manager.run();
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      // The last registered resource closes first.
      ensure.that(e.getCause().getMessage()).eq("second");
      ensure.that(e.getCause().getSuppressed().length).eq(1);
      ensure.that(e.getCause().getSuppressed()[0].getMessage()).eq("first");
    }
  }

  public void testCloseEveryResourceWhenTheSameExceptionIsThrownTwice() throws Exception {
    final IOException failure = new IOException("same");
    Closeable failsTheSameWay = new Closeable() {
      public void close() throws IOException {
        throw failure;
      }
    };
    Manager manager = new Manager();
    manager.registerResource(recording("first"));
    manager.registerResource(failsTheSameWay);
    manager.registerResource(failsTheSameWay);
    try {
      manager.run();
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      ensure.that(e.getCause()).sameAs(failure);
      ensure.that(failure.getSuppressed().length).eq(0);
    }
    ensure.that(closed).eq(list("first"));
  }

  public void testKeepTheProcessingErrorWhenACloseThrowsAnUncheckedException() throws Exception {
    IOException processFailure = new IOException("processing");
    Manager manager = new Manager(processFailure);
    manager.registerResource(recording("first"));
    manager.registerResource(failingUnchecked("second"));
    try {
      manager.run();
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      ensure.that(e.getCause()).sameAs(processFailure);
      ensure.that(e.getSuppressed().length).eq(1);
      ensure.that(e.getSuppressed()[0].getMessage()).eq("second");
    }
    ensure.that(closed).eq(list("first"));
  }

  public void testKeepAnUncheckedProcessingErrorWhenACloseFails() throws Exception {
    IllegalStateException processFailure = new IllegalStateException("processing");
    Manager manager = new Manager(processFailure);
    manager.registerResource(failing("first"));
    try {
      manager.run();
      fail("IllegalStateException should have been thrown");
    } catch (IllegalStateException e) {
      ensure.that(e).sameAs(processFailure);
      ensure.that(e.getSuppressed().length).eq(1);
      ensure.that(e.getSuppressed()[0].getMessage()).eq("first");
    }
  }

  public void testThrowAnUncheckedCloseFailureAfterASuccessfulRun() throws Exception {
    Manager manager = new Manager();
    manager.registerResource(failingUnchecked("first"));
    try {
      manager.run();
      fail("IllegalStateException should have been thrown");
    } catch (IllegalStateException e) {
      ensure.that(e.getMessage()).eq("first");
    }
  }

  @SuppressWarnings({"deprecation"})
  public void testIoManagerKeepsTheProcessingErrorWhenACloseFails() throws Exception {
    final IOException processFailure = new IOException("processing");
    try {
      new IoManager(streamFactory()).open(new IoProcessor() {
        public void process(IoManager io) throws IOException {
          io.registerResource(failingUnchecked("first"));
          throw processFailure;
        }
      });
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      ensure.that(e.getCause()).sameAs(processFailure);
      ensure.that(e.getSuppressed().length).eq(1);
      ensure.that(e.getSuppressed()[0].getMessage()).eq("first");
    }
  }

  @SuppressWarnings({"deprecation"})
  public void testIoManagerClosesEveryResourceEvenIfOneFailsToClose() throws Exception {
    StreamFactory factory = streamFactory();
    try {
      new IoManager(factory).open(new IoProcessor() {
        public void process(IoManager io) {
          io.registerResource(recording("first"));
          io.registerResource(failing("second"));
        }
      });
      fail("TIoException should have been thrown");
    } catch (TIoException e) {
      ensure.that(e.getCause().getMessage()).eq("second");
    }
    ensure.that(closed).eq(list("first"));
  }

  @SuppressWarnings({"deprecation"})
  private static StreamFactory streamFactory() {
    return new StreamFactory() {
      public java.io.OutputStream outputStream(OutputMode mode) {
        throw new UnsupportedOperationException();
      }

      public java.io.InputStream inputStream() {
        throw new UnsupportedOperationException();
      }

      public java.nio.channels.FileChannel inputChannel() {
        throw new UnsupportedOperationException();
      }

      public TPath path() {
        return TPath.parse("/x");
      }
    };
  }

  private Closeable recording(final String name) {
    return new Closeable() {
      public void close() {
        closed.add(name);
      }
    };
  }

  private Closeable failing(final String name) {
    return new Closeable() {
      public void close() throws IOException {
        throw new IOException(name);
      }
    };
  }

  private Closeable failingUnchecked(final String name) {
    return new Closeable() {
      public void close() {
        throw new IllegalStateException(name);
      }
    };
  }

  private static List<String> list(String... names) {
    List<String> list = new ArrayList<String>();
    for (String name : names) {
      list.add(name);
    }
    return list;
  }

  private static class Manager extends ResourceManager<Object> {
    private Exception processFailure;

    Manager() {
    }

    Manager(Exception processFailure) {
      this.processFailure = processFailure;
    }

    protected void process(Object processor) throws IOException {
      if (processFailure instanceof IOException) {
        throw (IOException) processFailure;
      }
      if (processFailure != null) {
        throw (RuntimeException) processFailure;
      }
    }

    protected TPath path() {
      return TPath.parse("/x");
    }

    void run() throws TIoException {
      open(null);
    }
  }
}
