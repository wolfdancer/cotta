package net.sf.cotta.io;

import net.sf.cotta.TIoException;
import net.sf.cotta.TPath;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * resource manager that handles the resource management.  This class is to
 * be used through its sub-classes
 *
 * @param <P> The processor to be used for call back
 */
abstract public class ResourceManager<P> {
  private List<Closeable> resourceList;

  public ResourceManager() {
    this(new ArrayList<Closeable>());
  }

  public ResourceManager(List<Closeable> resourceList) {
    this.resourceList = resourceList;
  }

  public void registerResource(Closeable resource) {
    resourceList.add(resource);
  }

  protected void open(P processor) throws TIoException {
    Throwable failure = null;
    try {
      process(processor);
    } catch (TIoException e) {
      failure = e;
      throw e;
    } catch (IOException e) {
      TIoException wrapped = new TIoException(path(), "IO Error", e);
      failure = wrapped;
      throw wrapped;
    } catch (RuntimeException | Error e) {
      failure = e;
      throw e;
    } finally {
      IOException closeFailure = closeAfter(resourceList, failure);
      if (closeFailure != null) {
        throw new TIoException(path(), "closing resource", closeFailure);
      }
    }
  }

  abstract protected void process(P processor) throws IOException;

  abstract protected TPath path();

  /**
   * Closes every resource after the processing ended with the given failure, or with none.
   * After a failure, a close failure is added to it as suppressed, so the failure stays the
   * error the caller sees. Without one, a close failure is thrown if it is unchecked and
   * returned if it is an IOException, for the caller to wrap.
   */
  static IOException closeAfter(List<Closeable> resources, Throwable failure) {
    try {
      closeAll(resources);
      return null;
    } catch (IOException | RuntimeException e) {
      if (failure == null) {
        if (e instanceof RuntimeException) {
          throw (RuntimeException) e;
        }
        return (IOException) e;
      }
      if (failure != e) {
        failure.addSuppressed(e);
      }
      return null;
    }
  }

  /**
   * Closes every resource, the last registered first. A close that fails does not stop the
   * others. After all are tried, the first failure is thrown, with the later ones suppressed.
   */
  static void closeAll(List<Closeable> resources) throws IOException {
    Throwable failure = null;
    for (int i = resources.size() - 1; i >= 0; i--) {
      try {
        resources.get(i).close();
      } catch (IOException | RuntimeException e) {
        if (failure == null) {
          failure = e;
        } else if (failure != e) {
          // A resource can throw the same exception again; an exception cannot suppress itself.
          failure.addSuppressed(e);
        }
      }
    }
    if (failure instanceof IOException) {
      throw (IOException) failure;
    }
    if (failure != null) {
      throw (RuntimeException) failure;
    }
  }

}
